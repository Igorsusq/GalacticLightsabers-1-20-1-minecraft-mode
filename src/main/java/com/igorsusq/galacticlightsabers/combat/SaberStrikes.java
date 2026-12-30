package com.igorsusq.galacticlightsabers.combat;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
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
        int slot, target;
        UUID uuid;
        ItemStack weapon;
        LivingEntity resolving;
    }
    private static final WeakHashMap<ServerPlayer,State> states = new WeakHashMap<>();

    static boolean busy(ServerPlayer p){var s=states.get(p);return s!=null && s.clock.busy(p.level().getGameTime());}
    private static boolean armed(ServerPlayer p) {
        return !ForcePower.casting(p) && p.isAlive() && !p.isSpectator() && !p.isUsingItem()
                && p.getMainHandItem().getItem() instanceof LightsaberItem
                && LightsaberItem.isActive(p.getMainHandItem());
    }

    private static boolean valid(ServerPlayer p, LivingEntity target) {
        if (target==p || !target.isAlive() || target.isSpectator() || !target.isPickable()
                || !p.hasLineOfSight(target) || !p.level().getWorldBorder().isWithinBounds(target.blockPosition()))
            return false;
        if (target instanceof Player other && (!p.serverLevel().getServer().isPvpAllowed() || !p.canHarmPlayer(other)))
            return false;
        Vec3 eye=p.getEyePosition();
        var box=target.getBoundingBox().inflate(.12);
        return box.contains(eye) || box.clip(eye,eye.add(p.getLookAngle().scale(p.isCreative()? 5 : 3))).isPresent();
    }

    static void parry(ServerPlayer player) {
        states.computeIfAbsent(player, ignored -> new State()).clock.parry(player.level().getGameTime());
    }

    public static void interrupt(ServerPlayer p) {
        State s = states.get(p);
        if (s == null || s.weapon == null) return;
        s.clock.cancel();
        s.weapon = null;
    }

    public static void begin(ServerPlayer p, int id) {
        if (!armed(p)) return;
        State s=states.computeIfAbsent(p, ignored->new State());
        long now=p.level().getGameTime();
        if (s.clock.busy(now)) return;
        CombatForm form=CombatForm.fromName(p.getPersistentData().getString(CombatForm.TAG));
        int cut=s.clock.begin(now,form);
        s.weapon=p.getMainHandItem();
        s.slot=p.getInventory().selected;
        s.target=id;
        s.uuid=id>=0 && p.level().getEntity(id) instanceof LivingEntity victim && valid(p,victim)
                ? victim.getUUID() : null;
        p.swing(net.minecraft.world.InteractionHand.MAIN_HAND,true);
        ModNetwork.strike(p,form,cut);
    }

    @SubscribeEvent
    public static void vanilla(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !(event.getTarget() instanceof LivingEntity target)) return;
        State s=states.get(p);
        if (s!=null && s.resolving==target) return;
        if ((s!=null && s.clock.busy(p.level().getGameTime())) ||
                (p.getMainHandItem().getItem() instanceof LightsaberItem && LightsaberItem.isActive(p.getMainHandItem()))) {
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
        if (!armed(p) || p.getInventory().selected!=s.slot || p.getMainHandItem()!=s.weapon) {
            s.clock.cancel();
            s.weapon=null;
            return;
        }
        if (!s.clock.consume(now)) return;
        s.weapon=null;
        if (s.uuid==null || !(p.level().getEntity(s.target) instanceof LivingEntity victim)
                || !s.uuid.equals(victim.getUUID()) || !valid(p,victim)) return;
        s.resolving=victim;
        try { p.attack(victim); } finally { s.resolving=null; }
    }
}
