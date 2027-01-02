package com.igorsusq.galacticlightsabers.combat;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.WeakHashMap;
import java.util.UUID;

@Mod.EventBusSubscriber(modid=GalacticLightsabers.MOD_ID)
public final class SaberStrikes {
    private static final class State {
        final StrikeClock clock = new StrikeClock();
        int slot, target, cut;
        CombatForm form;
        boolean aerial;
        ItemStack offhand;
        UUID uuid;
        ItemStack weapon;
        LivingEntity resolving;
    }
    private static final WeakHashMap<ServerPlayer,State> states = new WeakHashMap<>();
    private static final AttributeModifier CONTACT_CHARGE = new AttributeModifier(
            UUID.fromString("6d332a90-f1cd-4184-9f62-169bc6d93696"), "GalacticLightsabers contact charge",
            1000.0, AttributeModifier.Operation.ADDITION);

    public static boolean bladeContact(ServerPlayer p){
        if (EpicSaberCombat.controls(p)) return EpicSaberCombat.bladeContact(p);
        var s=states.get(p);return s!=null&&s.clock.bladeContact(p.level().getGameTime())&&p.getInventory().selected==s.slot&&LightsaberItem.heldActive(p.getMainHandItem())&&(s.form!=CombatForm.JAR_KAI||LightsaberItem.dual(p));}
    static boolean busy(ServerPlayer p){var s=states.get(p);return s!=null && s.clock.busy(p.level().getGameTime());}
    private static boolean armed(ServerPlayer p) {
        return !SaberGuard.broken(p) && !ForceEffects.restrained(p) && !ForcePower.casting(p) && p.isAlive() && !p.isSpectator() && !p.isUsingItem()
                && (LightsaberItem.heldActive(p.getMainHandItem())||TerasKasi.selected(p))
                && !TerasKasi.guarding(p)&&!SaberThrow.active(p);
    }

    private static boolean eligible(ServerPlayer p, LivingEntity target) {
        if (target==p || !target.isAlive() || target.isSpectator() || !target.isPickable()
                || !p.hasLineOfSight(target) || !p.level().getWorldBorder().isWithinBounds(target.blockPosition()))
            return false;
        if (target instanceof Player other && (!p.serverLevel().getServer().isPvpAllowed() || !p.canHarmPlayer(other)))
            return false;
        return true;
    }

    private static boolean valid(ServerPlayer p, LivingEntity target) {
        return eligible(p,target) && CombatTargeting.pick(p,TerasKasi.selected(p)&&!LightsaberItem.heldActive(p.getMainHandItem())?2.45:p.isCreative()?5:3.5,.42,t->t==target)!=null;
    }

    static void primeFeint(ServerPlayer p){states.computeIfAbsent(p,ignored->new State()).clock.parry(p.level().getGameTime());}
    static void parry(ServerPlayer player) {
        states.computeIfAbsent(player, ignored -> new State()).clock.parry(player.level().getGameTime());
    }

    public static void interrupt(ServerPlayer p) {
        State s = states.get(p);
        if(s==null)return;
        boolean was=s.clock.busy(p.level().getGameTime());
        s.clock.cancel();s.weapon=null;
        if(was&&s.form!=null)ModNetwork.strike(p,s.form,-1);
    }

    public static void begin(ServerPlayer p, int id) {
        if(BladeBind.active(p)){BladeBind.press(p);return;}
        if (EpicSaberCombat.controls(p) || !armed(p)) return;
        State s=states.computeIfAbsent(p, ignored->new State());
        long now=p.level().getGameTime();
        if (s.clock.busy(now)) return;
        CombatForm form=LightsaberItem.effective(p,CombatForm.fromName(p.getPersistentData().getString(CombatForm.TAG)));
        boolean airborne=CombatTechnique.active(p);
        if(airborne&&(form!=CombatForm.ATARU||!CombatTechnique.claimAerialStrike(p)))return;
        boolean landing=!airborne&&form==CombatForm.ATARU&&CombatTechnique.claimLanding(p);
        int cut=airborne?s.clock.beginAerial(now):landing?s.clock.beginLanding(now):s.clock.begin(now,form);
        s.aerial=airborne;
        s.weapon=p.getMainHandItem();
        s.form=form;s.cut=cut;s.offhand=form==CombatForm.JAR_KAI?p.getOffhandItem():ItemStack.EMPTY;
        s.slot=p.getInventory().selected;
        var aimed = CombatTargeting.pick(p,TerasKasi.selected(p)&&!LightsaberItem.heldActive(p.getMainHandItem())?2.45:p.isCreative()?5:3.5,.42,t->eligible(p,t));
        LivingEntity victim = aimed != null && aimed.getEntity() instanceof LivingEntity living ? living : null;
        s.target=victim==null?-1:victim.getId();
        s.uuid=victim==null?null:victim.getUUID();
        p.swing(form==CombatForm.JAR_KAI&&DualBladeRules.offhandLeads(cut)?net.minecraft.world.InteractionHand.OFF_HAND:net.minecraft.world.InteractionHand.MAIN_HAND,true);
        LightsaberItem.swingSound(p,form==CombatForm.JAR_KAI&&DualBladeRules.offhandLeads(cut)?p.getOffhandItem():p.getMainHandItem());
        ModNetwork.strike(p,form,cut);
    }

    @SubscribeEvent
    public static void vanilla(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !(event.getTarget() instanceof LivingEntity target)) return;
        if (EpicSaberCombat.controls(p)) return;
        State s=states.get(p);
        if (s!=null && s.resolving==target) return;
        if ((s!=null && s.clock.busy(p.level().getGameTime())) ||
                (p.getMainHandItem().getItem() instanceof LightsaberItem && LightsaberItem.isActive(p.getMainHandItem()))||TerasKasi.selected(p)) {
            event.setCanceled(true);
            begin(p,target.getId());
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase!=TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        State s=states.get(p);
        if (s==null || s.weapon==null) return;
        long now=p.level().getGameTime();
        if (EpicSaberCombat.controls(p) || !armed(p) || (s.aerial?!CombatTechnique.aerialActive(p):CombatTechnique.active(p)) || p.getInventory().selected!=s.slot || p.getMainHandItem()!=s.weapon || s.form==CombatForm.JAR_KAI&&(p.getOffhandItem()!=s.offhand||!LightsaberItem.dual(p))) {
            s.clock.cancel();
            s.weapon=null;
            if(s.form!=null)ModNetwork.strike(p,s.form,-1);
            return;
        }
        if (!s.clock.consume(now)) return;
        s.weapon=null;
        LivingEntity victim = s.uuid!=null && p.level().getEntity(s.target) instanceof LivingEntity old
                && s.uuid.equals(old.getUUID()) && valid(p,old) ? old : null;
        if (victim == null) {
            var hit = CombatTargeting.pick(p,TerasKasi.selected(p)&&!LightsaberItem.heldActive(p.getMainHandItem())?2.45:p.isCreative()?5:3.5,.42,t->eligible(p,t));
            if (hit!=null && hit.getEntity() instanceof LivingEntity living) victim=living;
        }
        if (victim==null) return;
        s.resolving=victim;
        // The form clock already enforces windup and recovery. Do not apply a second
        // vanilla cooldown multiplier (which can reduce a ten-damage saber to two).
        // Scope the full-charge speed modifier to this single vanilla attack so
        // armor, enchantments, PvP rules and guard events still work normally.
        var speed=p.getAttribute(Attributes.ATTACK_SPEED);
        boolean added=speed!=null && !speed.hasModifier(CONTACT_CHARGE);
        try {
            if(added)speed.addTransientModifier(CONTACT_CHARGE);
            if(s.form==CombatForm.TERAS_KASI&&!LightsaberItem.heldActive(p.getMainHandItem())){
                if(p.getMainHandItem().isEmpty()){
                    if(victim.hurt(p.damageSources().playerAttack(p),s.cut%3==0?5F:3.5F))
                        victim.knockback(s.cut%3==0?.58:.22,p.getX()-victim.getX(),p.getZ()-victim.getZ());
                }else p.attack(victim);
            }else if(s.form==CombatForm.JAR_KAI&&DualBladeRules.offhandLeads(s.cut)
                    &&s.offhand.getItem() instanceof LightsaberItem item){
                // Offhand damage is evaluated from that actual stack without swapping equipment.
                float damage=1+item.getDamage()+net.minecraft.world.item.enchantment.EnchantmentHelper.getDamageBonus(s.offhand,victim.getMobType());
                if(victim.hurt(p.damageSources().playerAttack(p),damage)){
                    int kb=net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.KNOCKBACK,s.offhand);
                    if(kb>0)victim.knockback(kb*.5,p.getX()-victim.getX(),p.getZ()-victim.getZ());
                    int fire=net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.FIRE_ASPECT,s.offhand);
                    if(fire>0)victim.setSecondsOnFire(fire*4);
                    s.offhand.hurtAndBreak(1,p,w->w.broadcastBreakEvent(net.minecraft.world.InteractionHand.OFF_HAND));
                }
            }else p.attack(victim);
            // Alternating off-hand cuts retain one authoritative hit per attack.
            // Cross/staff sweeps can clip one additional nearby hostile at reduced strength.
            if(s.clock.bladeContact(now)&&(s.form==CombatForm.STAFF&&LightsaberItem.activeBladeCount(p.getMainHandItem())==2
                    ||s.form==CombatForm.JAR_KAI&&DualBladeRules.cross(s.cut))){
                LivingEntity first=victim;
                var others=p.level().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(2.4),t->t!=first&&eligible(p,t)
                        &&!p.isAlliedTo(t)&&t.distanceToSqr(p)<=7.0&&GuardRules.inFront(p.getYRot(),t.getX()-p.getX(),t.getZ()-p.getZ()));
                others.sort(java.util.Comparator.comparingDouble(t->t.distanceToSqr(p)));
                if(!others.isEmpty()){
                    var secondary=others.get(0);
                    secondary.hurt(p.damageSources().playerAttack(p),s.form==CombatForm.STAFF?5F:4F);
                }
            }
        } finally {
            if(added)speed.removeModifier(CONTACT_CHARGE);
            s.resolving=null;
        }
    }
}

