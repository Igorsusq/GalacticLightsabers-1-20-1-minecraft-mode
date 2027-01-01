package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.CameraType;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/** Local movement is a separate, continuously modulated layer over the original idle loop. */
final class BladeMotionSound extends AbstractTickableSoundInstance {
    private static final TurnResponse RESPONSE = new TurnResponse();
    private static BladeMotionSound playing;
    private static LocalPlayer owner;
    private static LightsaberItem item;
    private static CameraType view;

    private BladeMotionSound(LightsaberItem blade, float speed) {
        super(blade.sounds().turn().get(), SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        looping = true;
        relative = true;
        attenuation = SoundInstance.Attenuation.NONE;
        modulate(speed);
    }

    static void update(Minecraft mc) {
        LocalPlayer player = mc.player;
        var camera = mc.gameRenderer.getMainCamera();
        LightsaberItem current = null;
        if (player != null && mc.level != null && player.isAlive() && !player.isSpectator()
                && mc.screen == null && !mc.isPaused() && camera.isInitialized() && camera.getEntity() == player) {
            var stack = player.getMainHandItem();
            if (stack.getItem() instanceof LightsaberItem saber && LightsaberItem.heldActive(stack))
                current = saber;
        }
        if (current == null || current != item || owner != player || view != mc.options.getCameraType()) {
            view = mc.options.getCameraType();
            silence(mc);
            RESPONSE.reset();
            owner = current == null ? null : player;
            item = current;
        }
        if (current == null) return;
        float speed = RESPONSE.sample(camera.getYRot(), camera.getXRot(), player.swinging);
        if (speed == 0) {
            silence(mc);
            return;
        }
        var manager = mc.getSoundManager();
        if (playing == null || playing.isStopped() || !manager.isActive(playing)) {
            playing = new BladeMotionSound(current, speed);
            manager.play(playing);
        } else {
            playing.modulate(speed);
        }
    }

    private static void silence(Minecraft mc) {
        if (playing != null) {
            playing.stop();
            mc.getSoundManager().stop(playing);
            playing = null;
        }
    }

    private void modulate(float speed) {
        volume = 0.2415F * speed;
        pitch = 0.87F + 0.34F * speed;
    }

    @Override public void tick() {
        // ClientTickEvent owns the camera sample. This guard retires the loop on a world change.
        if (this != playing || owner == null || owner.isRemoved()) stop();
    }
}

