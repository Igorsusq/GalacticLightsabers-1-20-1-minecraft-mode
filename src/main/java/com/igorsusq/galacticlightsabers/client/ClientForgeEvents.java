package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.InteractionHand;
import com.igorsusq.galacticlightsabers.combat.SaberGuard;
import com.igorsusq.galacticlightsabers.combat.CombatForm;
import java.util.WeakHashMap;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.ArrayList;
import net.minecraft.world.entity.LivingEntity;
import com.igorsusq.galacticlightsabers.entity.PloKoon;

@Mod.EventBusSubscriber(modid = GalacticLightsabers.MOD_ID, value = Dist.CLIENT)
public class ClientForgeEvents {
    private static final Map<UUID, HumSound> HUMS = new HashMap<>();

    private record TrainerState(int strike, CombatPose pose) {}
    private static final Map<PloKoon, TrainerState> TRAINERS = new WeakHashMap<>();

    static CombatPose trainerPose(PloKoon trainer) {
        var state = TRAINERS.get(trainer);
        return state == null ? null : state.pose();
    }
    private static void animateTrainer(PloKoon trainer, boolean active) {
        if (!active) {
            TRAINERS.remove(trainer);
            return;
        }
        var state = TRAINERS.get(trainer);
        int strike = trainer.strike();
        var pose = state == null ? new CombatPose() : state.pose();
        pose.setForm(CombatForm.SHII_CHO);
        pose.tick(SaberGuard.raised(trainer), -1, true,
                state == null || state.strike() == strike ? 0 : strike);
        if (state == null || state.strike() != strike) TRAINERS.put(trainer, new TrainerState(strike, pose));
    }

    private record Held(int slot, Object blade, CombatPose pose) {}
    private static final Map<AbstractClientPlayer, Held> POSES = new WeakHashMap<>();

    static CombatPose pose(AbstractClientPlayer player) {
        Held held = POSES.get(player);
        return held == null ? null : held.pose();
    }

    private static void animate(AbstractClientPlayer player, boolean active) {
        boolean guarding = active && SaberGuard.raised(player);
        if (!active || (player.isUsingItem() && !guarding) || player.isSwimming() || player.isFallFlying()) {
            POSES.remove(player);
        } else {
            int slot = player.getInventory().selected;
            var blade = player.getMainHandItem().getItem();
            Held held = POSES.get(player);
            if (held == null || held.slot() != slot || held.blade() != blade) {
                held = new Held(slot, blade, new CombatPose());
                POSES.put(player, held);
            }
            int swing = player.swinging && player.swingingArm == InteractionHand.MAIN_HAND
                    ? Math.max(0, player.swingTime) : -1;
            held.pose().setForm(CombatForm.fromName(player.getPersistentData().getString(CombatForm.TAG)));
            held.pose().tick(guarding, swing, player.getOffhandItem().isEmpty(), 0);
        }
        if (ClientModEvents.animationsEnabled) SaberAnimations.update(player, pose(player));
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        BladeMotionSound.update(minecraft);

        if (minecraft.player == null || minecraft.level == null) {
            HUMS.values().forEach(minecraft.getSoundManager()::stop);
            HUMS.clear();
            POSES.clear();
            TRAINERS.clear();
            BladeLights.update(null, java.util.List.of());
            return;
        }

        if (minecraft.isPaused()) return;
        while (ClientModEvents.OPEN_COMBAT_FORMS.consumeClick()) {
            if (minecraft.screen == null) minecraft.setScreen(new CombatFormScreen(CombatForm.fromName(minecraft.player.getPersistentData().getString(CombatForm.TAG))));
        }
        while (ClientModEvents.TOGGLE_LIGHTSABER.consumeClick()) {
            if (minecraft.screen == null && minecraft.player.getMainHandItem().getItem() instanceof LightsaberItem)
                ModNetwork.sendToggle();
        }

        var manager = minecraft.getSoundManager();
        HUMS.entrySet().removeIf(entry -> {
            var hum = entry.getValue();
            if (hum.isStopped() || !manager.isActive(hum) || hum.gone(minecraft.level)) {
                manager.stop(hum);
                return true;
            }
            return false;
        });
        var wielders = new ArrayList<LivingEntity>(minecraft.level.players());
        for (var entity : minecraft.level.entitiesForRendering())
            if (entity instanceof PloKoon trainer && !trainer.isRemoved()) wielders.add(trainer);
        BladeLights.update(minecraft.level, wielders);
        for (var player : wielders) {
            var stack = player.getMainHandItem();
            boolean active = player.isAlive() && !player.isSpectator()
                    && stack.getItem() instanceof LightsaberItem && LightsaberItem.isActive(stack);
            if (player instanceof AbstractClientPlayer client) animate(client, active);
            else if (player instanceof PloKoon trainer) animateTrainer(trainer, active);
            if (!active) {
                HumSound old = HUMS.remove(player.getUUID());
                if (old != null) manager.stop(old);
                continue;
            }
            LightsaberItem saber = (LightsaberItem) stack.getItem();
            HumSound hum = HUMS.get(player.getUUID());
            if (hum == null || hum.isStopped() || !hum.matches(player, saber)) {
                if (hum != null) manager.stop(hum);
                hum = new HumSound(player, saber);
                HUMS.put(player.getUUID(), hum);
                minecraft.getSoundManager().play(hum);
            }
        }
    }
}
