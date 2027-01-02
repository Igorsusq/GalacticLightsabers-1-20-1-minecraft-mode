package com.igorsusq.galacticlightsabers.combat;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.entity.PloKoon;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = GalacticLightsabers.MOD_ID)
public final class SaberGuard {
    private static final WeakHashMap<LivingEntity, Long> LAST_PARRY = new WeakHashMap<>();
    static boolean canRiposte(ServerPlayer player, long now) {
        Long tick = LAST_PARRY.get(player);
        return tick != null && TechniqueRules.riposteWindow(now - tick);
    }
    private record Clash(int opponent, long time) {}
    private static final WeakHashMap<LivingEntity, Clash> LAST_CLASH = new WeakHashMap<>();
    private SaberGuard() {}

    private static boolean armed(LivingEntity entity) {
        return (entity instanceof Player || entity instanceof com.igorsusq.galacticlightsabers.entity.FactionCombatant) && entity.isAlive() && !entity.isSpectator()
                && entity.getMainHandItem().getItem() instanceof LightsaberItem
                && LightsaberItem.heldActive(entity.getMainHandItem());
    }
    public static boolean raised(LivingEntity entity) {
        return armed(entity) && !broken(entity) && entity.isUsingItem() && entity.getUsedItemHand() == InteractionHand.MAIN_HAND
                && entity.getUseItem().getItem() == entity.getMainHandItem().getItem();
    }
    public static boolean facing(LivingEntity a, LivingEntity b) {
        return GuardRules.inFront(a.getYRot(), b.getX()-a.getX(), b.getZ()-a.getZ());
    }
    private static final WeakHashMap<LivingEntity,Integer> ENERGY=new WeakHashMap<>();
    // Fixed-point regeneration: 8/5 stamina per tick = 1.6 stamina/tick.
    private static final WeakHashMap<LivingEntity,Integer> RECOVERY_PROGRESS=new WeakHashMap<>();
    static int energy(LivingEntity e){return ENERGY.getOrDefault(e,100);}
    public static void resetStamina(PloKoon trainer){
        ENERGY.remove(trainer);
        RECOVERY_PROGRESS.remove(trainer);
        LAST_PARRY.remove(trainer);
        trainer.syncStamina(100);
    }
    private static void set(LivingEntity e,int value){
        if(value==energy(e))return;
        if(value==100){ENERGY.remove(e);RECOVERY_PROGRESS.remove(e);}else ENERGY.put(e,value);
        if(e instanceof com.igorsusq.galacticlightsabers.entity.FactionCombatant trainer)trainer.syncStamina(value);
        if(e instanceof ServerPlayer player)com.igorsusq.galacticlightsabers.network.ModNetwork.energy(player,value);
    }
    private static CombatForm style(LivingEntity e){
        return e instanceof com.igorsusq.galacticlightsabers.entity.FactionCombatant npc?npc.combatForm():LightsaberItem.effective(e,CombatForm.fromName(e.getPersistentData().getString(CombatForm.TAG)));
    }
    public static boolean spendTechnique(LivingEntity e,int cost){if(cost<=0||energy(e)<cost)return false;set(e,energy(e)-cost);return true;}
    private static final WeakHashMap<LivingEntity,Long> BROKEN=new WeakHashMap<>();
    public static boolean broken(LivingEntity e){return BROKEN.getOrDefault(e,Long.MIN_VALUE)>e.level().getGameTime();}
    private static void spend(LivingEntity e){spendGuard(e,GuardRules.cost(style(e)));}
    private static void spendGuard(LivingEntity e,int cost){
        int before=energy(e);set(e,Math.max(0,before-cost));
        if(before>0&&energy(e)==0){
            BROKEN.put(e,e.level().getGameTime()+20);e.stopUsingItem();BladeBind.cancel(e);
            e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN,20,2,false,false));
            if(e instanceof ServerPlayer p){
                SaberStrikes.interrupt(p);
                var patch=yesman.epicfight.world.capabilities.EpicFightCapabilities.getEntityPatch(p,yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch.class);
                if(patch!=null&&EpicSaberCombat.controls(p))patch.playAnimationSynchronized(yesman.epicfight.gameasset.Animations.BIPED_HIT_LONG,0);
            }else if(e instanceof com.igorsusq.galacticlightsabers.entity.FactionCombatant npc)npc.stagger();
            com.igorsusq.galacticlightsabers.network.ModNetwork.guardImpact(e,true);
        }
    }
    @SubscribeEvent public static void restore(net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent event){
        var e=event.getEntity();
        if(e.level().isClientSide || !ENERGY.containsKey(e))return;
        if(broken(e)||raised(e)||BladeBind.active(e)){RECOVERY_PROGRESS.remove(e);return;}
        int progress=RECOVERY_PROGRESS.getOrDefault(e,0)+8;
        int gain=progress/5;
        RECOVERY_PROGRESS.put(e,progress%5);
        if(gain>0)set(e,Math.min(100,energy(e)+gain));
    }
    @SubscribeEvent public static void respawn(net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent event){
        if(event.getEntity() instanceof ServerPlayer p)com.igorsusq.galacticlightsabers.network.ModNetwork.energy(p,energy(p));
    }
    static boolean lightningImpact(LivingEntity defender) {
        long tick=defender.level().getGameTime();
        boolean perfect=GuardRules.canParry(style(defender),defender.getTicksUsingItem(),tick,LAST_PARRY.get(defender))
                && (defender instanceof com.igorsusq.galacticlightsabers.entity.FactionCombatant ? GuardRules.npcSuccess(energy(defender),defender.getRandom().nextFloat()) : GuardRules.success(energy(defender),defender.getRandom().nextFloat()));
        if(perfect)LAST_PARRY.put(defender,tick);
        spend(defender);
        feedback(defender,perfect,true);
        return perfect;
    }
    public static float thrownImpact(LivingEntity defender,LivingEntity caster,float damage,net.minecraft.world.phys.Vec3 position){
        if(!raised(defender)||!GuardRules.inFront(defender.getYRot(),position.x-defender.getX(),position.z-defender.getZ()))return damage;
        float remainder=residual(defender,damage);
        if(lightningImpact(defender)){
            if(defender instanceof ServerPlayer p)SaberStrikes.parry(p);
            if(defender instanceof com.igorsusq.galacticlightsabers.entity.FactionCombatant npc)npc.parry();
            return 0;
        }
        return remainder;
    }
    static float residual(LivingEntity defender,float amount){return GuardRules.reducedDamage(amount,energy(defender));}
    private static LivingEntity threat(LivingEntity defender, DamageSource source) {
        if (defender.level().isClientSide || !armed(defender) || defender.isInvulnerableTo(source)) return null;
        if (!(source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK)
                || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO)) || source.is(DamageTypeTags.BYPASSES_SHIELD))
            return null;
        if (!(source.getDirectEntity() instanceof LivingEntity attacker)
                || attacker == defender || attacker != source.getEntity()) return null;
        if (attacker instanceof Player a && defender instanceof Player b && !a.canHarmPlayer(b)) return null;
        return facing(defender, attacker) ? attacker : null;
    }
    private static void recoil(LivingEntity target, LivingEntity other, double amount) {
        target.knockback(amount, other.getX()-target.getX(), other.getZ()-target.getZ());
        if (target instanceof ServerPlayer p){target.hurtMarked = true;SaberStrikes.interrupt(p);}
        if (target instanceof com.igorsusq.galacticlightsabers.entity.FactionCombatant trainer) trainer.stagger();
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void parry(LivingAttackEvent event) {
        var defender = event.getEntity();
        if (event.getAmount() <= 0) return;
        // Stop remaining phases of a multi-hit special once the attacker is in a bind.
        if (event.getSource().getDirectEntity() instanceof ServerPlayer source && BladeBind.active(source)) {
            event.setCanceled(true);
            return;
        }
        LivingEntity attacker = threat(defender, event.getSource());
        if (attacker == null) return;
        long tick = defender.level().getGameTime();
        if(BladeBind.paired(defender,attacker)){event.setCanceled(true);return;}
        if (raised(defender)) {
            if (!GuardRules.canParry(style(defender),defender.getTicksUsingItem(), tick, LAST_PARRY.get(defender)) || !(defender instanceof com.igorsusq.galacticlightsabers.entity.FactionCombatant ? GuardRules.npcSuccess(energy(defender),defender.getRandom().nextFloat()) : GuardRules.success(energy(defender),defender.getRandom().nextFloat()))) return;
            spend(defender);
            LAST_PARRY.put(defender, tick);
            event.setCanceled(true);
            if (defender instanceof ServerPlayer player) SaberStrikes.parry(player);
            if (defender instanceof com.igorsusq.galacticlightsabers.entity.FactionCombatant trainer) trainer.parry();
            recoil(attacker, defender, .52);
            if(armed(attacker)) com.igorsusq.galacticlightsabers.network.ModNetwork.contact(defender,attacker,true);
            feedback(defender, true, true);
            return;
        }
        if (!armed(attacker) || !facing(attacker, defender) || defender.distanceToSqr(attacker)>12.25) return;
        var last = LAST_CLASH.get(defender);
        if (last != null && last.opponent == attacker.getId() && tick-last.time <= 3) {
            event.setCanceled(true);
            return;
        }
        if(defender instanceof com.igorsusq.galacticlightsabers.entity.FactionCombatant npc){
            if(!npc.bladeContact())return;
        }else if(defender instanceof ServerPlayer p){if(!SaberStrikes.bladeContact(p))return;}
        else return;
        if(attacker instanceof com.igorsusq.galacticlightsabers.entity.FactionCombatant npc&&npc.combatForm()==CombatForm.TERAS_KASI||attacker instanceof ServerPlayer p&&!SaberStrikes.bladeContact(p))return;
        event.setCanceled(true);
        boolean bind=BladeBind.begin(defender,attacker);
        LAST_CLASH.put(defender, new Clash(attacker.getId(), tick));
        LAST_CLASH.put(attacker, new Clash(defender.getId(), tick));
        if(!bind){
            recoil(attacker, defender, .28);
            recoil(defender, attacker, .28);
        }
        com.igorsusq.galacticlightsabers.network.ModNetwork.guardImpact(attacker, true);
        com.igorsusq.galacticlightsabers.network.ModNetwork.guardImpact(defender, true);
        // One impact between the two combatants instead of a burst on a single shoulder.
        var centre = defender.getEyePosition().lerp(attacker.getEyePosition(),.5).add(0,-.33,0);
        var level = (ServerLevel)defender.level();
        com.igorsusq.galacticlightsabers.network.ModNetwork.contact(defender,attacker,true);
        LightsaberItem saber = (LightsaberItem)defender.getMainHandItem().getItem();
        level.playSound(null,centre.x,centre.y,centre.z,saber.sounds().hit().get(),SoundSource.PLAYERS,
                .68F,.96F+level.random.nextFloat()*.22F);
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void block(LivingHurtEvent event) {
        var defender = event.getEntity();
        if (event.getAmount() <= 0 || !raised(defender)) return;
        LivingEntity attacker = threat(defender, event.getSource());
        if(attacker==null){
            if(event.getSource().getDirectEntity() instanceof AbstractArrow arrow && !defender.level().isClientSide
                    && energy(defender)==0 && GuardRules.inFront(defender.getYRot(),-arrow.getDeltaMovement().x,-arrow.getDeltaMovement().z))
                event.setAmount(residual(defender,event.getAmount()));
            return;
        }
        float amount=residual(defender,event.getAmount());
        spend(defender);
        if(amount==0)event.setCanceled(true);else event.setAmount(amount);
        if(armed(attacker)) com.igorsusq.galacticlightsabers.network.ModNetwork.contact(defender,attacker,false);
        feedback(defender, false, !armed(attacker));
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void training(LivingDamageEvent event) {
        if (event.getEntity().level().isClientSide || event.getAmount() <= 0) return;
        if (event.getEntity() instanceof PloKoon trainer && event.getSource().getEntity() instanceof Player p
                && trainer.trainingWith(p) && event.getAmount() >= trainer.getHealth()) {
            event.setCanceled(true);
            trainer.finish();
        } else if (event.getSource().getEntity() instanceof PloKoon trainer
                && event.getEntity() instanceof Player p && trainer.trainingWith(p)) {
            event.setAmount(Math.min(event.getAmount(), Math.max(0, p.getHealth()-2)));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void saberHit(LivingDamageEvent event) {
        LivingEntity defender=event.getEntity();
        DamageSource source=event.getSource();
        if(defender.level().isClientSide||event.getAmount()<=0
                ||!(source.getDirectEntity() instanceof LivingEntity attacker)
                ||attacker==defender||attacker!=source.getEntity()||!armed(attacker)
                ||!(source.is(DamageTypes.PLAYER_ATTACK)||source.is(DamageTypes.MOB_ATTACK)
                ||source.is(DamageTypes.MOB_ATTACK_NO_AGGRO)))return;
        // A guarded strike already emitted its blade contact, including partial blocks.
        if(raised(defender)&&threat(defender,source)!=null)return;
        BladeBind.cancel(defender);
        if(!(attacker instanceof Player player&&EpicSaberCombat.controls(player))
                &&attacker.getMainHandItem().getItem() instanceof LightsaberItem saber)
            defender.level().playSound(null,defender.getX(),defender.getEyeY()-.3,defender.getZ(),saber.sounds().hit().get(),
                    SoundSource.PLAYERS,.8F,1F);
        com.igorsusq.galacticlightsabers.network.ModNetwork.hit(defender,attacker);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void reflect(ProjectileImpactEvent event) {
        if (event.getImpactResult()!=ProjectileImpactEvent.ImpactResult.DEFAULT
                || !(event.getProjectile() instanceof AbstractArrow arrow)
                || !(arrow.level() instanceof ServerLevel level)
                || (arrow.getType()!=EntityType.ARROW && arrow.getType()!=EntityType.SPECTRAL_ARROW)
                || !(event.getRayTraceResult() instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof LivingEntity defender) || !raised(defender)
                || arrow.getOwner()==defender) return;
        var v = arrow.getDeltaMovement();
        if (v.lengthSqr()<.01 || !GuardRules.inFront(defender.getYRot(), -v.x, -v.z)) return;
        if(energy(defender)==0 && !(defender instanceof com.igorsusq.galacticlightsabers.entity.FactionCombatant ? GuardRules.npcSuccess(0,defender.getRandom().nextFloat()) : GuardRules.success(0,defender.getRandom().nextFloat())))return;
        // A fresh flight resets vanilla's leftOwner and piercing state. This avoids
        // skipping a full tick of collisions, hitting the defender or cloning pickups.
        if (!(arrow.getType().create(level) instanceof AbstractArrow reflected)) return;
        CompoundTag data = arrow.saveWithoutId(new CompoundTag());
        data.remove("UUID");
        data.remove("Owner");
        data.remove("LeftOwner");
        data.remove("Passengers");
        reflected.load(data);
        reflected.setOwner(defender);
        reflected.pickup = arrow.pickup;
        reflected.setPos(defender.getEyePosition().add(0,-.12,0));
        var aim = defender.getLookAngle();
        reflected.shoot(aim.x, aim.y, aim.z, (float)Math.min(3.2,v.length()), 0);
        if (!level.addFreshEntity(reflected)) return;
        spend(defender);
        event.setImpactResult(ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT_NO_DAMAGE);
        feedback(defender, true, true);
    }
    public static boolean reflectBolt(LivingEntity defender,com.igorsusq.galacticlightsabers.entity.BlasterBolt bolt){
        if(!armed(defender)||broken(defender)||BladeBind.active(defender)||!GuardRules.inFront(defender.getYRot(),-bolt.getDeltaMovement().x,-bolt.getDeltaMovement().z))return false;
        boolean contact=raised(defender)||(defender instanceof ServerPlayer p&&SaberStrikes.bladeContact(p))
                ||(defender instanceof com.igorsusq.galacticlightsabers.entity.FactionCombatant npc&&npc.bladeContact());
        if(!contact&&defender instanceof com.igorsusq.galacticlightsabers.entity.FactionCombatant
                &&defender.getRandom().nextFloat()<.65F)contact=true;
        if(!contact||energy(defender)<12||!bolt.reflect(defender,false))return false;
        spendGuard(defender,12);feedback(defender,true,true);
        if(defender instanceof ServerPlayer p&&EpicSaberCombat.controls(p)){
            var patch=yesman.epicfight.world.capabilities.EpicFightCapabilities.getEntityPatch(p,yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch.class);
            if(patch!=null&&!broken(defender))patch.playAnimationSynchronized(SaberChoreography.DEFLECT,0);
        }else if(defender instanceof com.igorsusq.galacticlightsabers.entity.FactionCombatant npc)npc.parry();
        return true;
    }
    private static void feedback(LivingEntity defender, boolean parry, boolean playSound) {
        if (raised(defender)) com.igorsusq.galacticlightsabers.network.ModNetwork.guardImpact(defender, parry);
        double yaw = Math.toRadians(defender.getYRot());
        ((ServerLevel)defender.level()).sendParticles(ParticleTypes.ELECTRIC_SPARK,
                defender.getX()-Math.sin(yaw)*.72, defender.getEyeY()-.29,
                defender.getZ()+Math.cos(yaw)*.72, parry ? 14 : 5, .11,.13,.11,.07);
        if (playSound) {
            LightsaberItem saber = (LightsaberItem) defender.getMainHandItem().getItem();
            defender.level().playSound(null, defender.getX(), defender.getY(), defender.getZ(),
                    saber.sounds().hit().get(), SoundSource.PLAYERS, parry ? .65F : .43F,
                    parry ? 1.18F : .95F);
        }
    }
}


