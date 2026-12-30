package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.igorsusq.galacticlightsabers.registry.ModSounds;
import net.minecraft.client.resources.sounds.SoundInstance;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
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
    private static MenuMusicSound menuMusic;

    private static final class TrainerState {
        int event;
        float oldWeight, weight, oldPush, push;
        final CombatPose pose = new CombatPose();
        TrainerState(int event) { this.event = event; }
    }
    private static final Map<PloKoon, TrainerState> TRAINERS = new WeakHashMap<>();

    static CombatPose trainerPose(PloKoon trainer) {
        var state = TRAINERS.get(trainer);
        return state == null ? null : state.pose;
    }
    static float trainerWeight(PloKoon trainer, float partial) {
        var state = TRAINERS.get(trainer);
        return state == null ? 0 : CombatPose.smooth(state.oldWeight + partial*(state.weight-state.oldWeight));
    }

    static float trainerPush(PloKoon trainer,float partial){
        var state=TRAINERS.get(trainer);
        return state==null?0:CombatPose.smooth(state.oldPush+(state.push-state.oldPush)*partial);
    }

    private static void animateTrainer(PloKoon trainer, boolean active) {
        var state = TRAINERS.get(trainer);
        int event = trainer.attackEvent();
        if (state == null) {
            if (!active) return;
            state = new TrainerState(event);
            TRAINERS.put(trainer, state);
        }
        state.oldWeight = state.weight;
        state.oldPush=state.push;
        state.push=Math.max(0,Math.min(1,state.push+(trainer.pushing()?.25F:-.25F)));
        state.weight = Math.max(0, Math.min(1, state.weight+(active ? .25F : -.25F)));
        if (!active && state.weight == 0 && state.oldWeight == 0) {
            TRAINERS.remove(trainer);
            return;
        }

        int cut = 0;
        if (state.event != event) {
            cut = trainer.strike() == 0 ? -1 : trainer.strike();
            state.event = event;
        }
        state.pose.setForm(trainer.combatForm());
        state.pose.tick(active && SaberGuard.raised(trainer), -1,
                state.push==0 && trainer.getOffhandItem().isEmpty(), active ? cut : (state.oldWeight == 1F ? -1 : 0));
    }

    /** Called on the client thread by the server's guard-impact packet. */
    public static void guardImpact(LivingEntity entity, boolean parry) {
        CombatPose pose = entity instanceof AbstractClientPlayer player ? pose(player)
                : entity instanceof PloKoon trainer ? trainerPose(trainer) : null;
        if (pose != null) pose.guardImpact(parry);
    }

    private record Cue(CombatForm form, int cut) {}
    private static final Map<AbstractClientPlayer,Cue> CUES = new WeakHashMap<>();
    public static void strike(int id, CombatForm form, int cut) {
        var level = Minecraft.getInstance().level;
        if (level != null && level.getEntity(id) instanceof AbstractClientPlayer player)
            CUES.put(player, new Cue(form,cut));
    }

    @SubscribeEvent
    public static void renderBladeGlow(net.minecraftforge.client.event.RenderLevelStageEvent event) {
        BladeGlowRenderer.render(event);
    }

    @SubscribeEvent
    public static void attack(net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack()) return;
        var mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null || player.isSpectator() || mc.hitResult == null
                || mc.hitResult.getType() == HitResult.Type.BLOCK
                || !(player.getMainHandItem().getItem() instanceof LightsaberItem)
                || !LightsaberItem.isActive(player.getMainHandItem())) return;
        int target = -1;
        if (mc.hitResult instanceof EntityHitResult hit) {
            if (!(hit.getEntity() instanceof LivingEntity)) return;
            target = hit.getEntity().getId();
        }
        event.setSwingHand(false);
        event.setCanceled(true);
        ModNetwork.requestStrike(target);
    }

    private record Held(int slot, Object blade, CombatPose pose) {}
    private static final Map<AbstractClientPlayer, Held> POSES = new WeakHashMap<>();

    static CombatPose pose(AbstractClientPlayer player) {
        Held held = POSES.get(player);
        return held == null ? null : held.pose();
    }

    private static void animate(AbstractClientPlayer player, boolean active) {
        Cue cue = CUES.remove(player);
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
            held.pose().setForm(cue == null ? CombatForm.fromName(player.getPersistentData().getString(CombatForm.TAG)) : cue.form());
            held.pose().tick(guarding, -1, !ForceClient.active(player) && player.getOffhandItem().isEmpty(), cue == null ? 0 : cue.cut());
        }
        if (ClientModEvents.animationsEnabled) SaberAnimations.update(player, pose(player));
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        var soundManager = minecraft.getSoundManager();
        // Keep the soundtrack alive across every front-end screen (Options,
        // Multiplayer, language/resource-pack menus, etc.). Stop only after a
        // world has actually loaded; checking TitleScreen alone cuts the music
        // whenever the user opens a submenu.
        boolean inFrontEnd = minecraft.player == null && minecraft.level == null;
        if (inFrontEnd) {
            if (menuMusic == null || menuMusic.isStopped() || !soundManager.isActive(menuMusic)) {
                menuMusic = new MenuMusicSound(ModSounds.MENU_THEME.get());
                soundManager.play(menuMusic);
            }
        } else if (menuMusic != null) {
            soundManager.stop(menuMusic);
            menuMusic = null;
        }
        ForceClient.tick(minecraft);
        BladeMotionSound.update(minecraft);

        if (minecraft.player == null || minecraft.level == null) {
            HUMS.values().forEach(minecraft.getSoundManager()::stop);
            HUMS.clear();
            POSES.clear();
            CUES.clear();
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

