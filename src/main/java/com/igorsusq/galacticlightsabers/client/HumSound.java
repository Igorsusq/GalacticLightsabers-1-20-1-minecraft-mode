package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/** Looping hum that follows a wielder while an active saber is in the main hand. */
public class HumSound extends AbstractTickableSoundInstance {
    private final LivingEntity player;
    private final LightsaberItem saber;

    public HumSound(LivingEntity player, LightsaberItem saber) {
        super(saber.sounds().hum().get(), SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        this.player = player;
        this.saber = saber;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.342125F; // 15% above the 0.2.4 idle volume.
        follow();
    }

    boolean gone(net.minecraft.client.multiplayer.ClientLevel world) {
        return player.isRemoved() || world.getEntity(player.getId()) != player;
    }

    public boolean matches(LivingEntity other, LightsaberItem item) {
        return player == other && saber.sounds() == item.sounds();
    }

    @Override
    public void tick() {
        var stack = player.getMainHandItem();
        if (player.isRemoved() || !player.isAlive() || !(stack.getItem() instanceof LightsaberItem held)
                || held.sounds() != saber.sounds() || !LightsaberItem.heldActive(stack)) {
            stop();
            return;
        }
        float progress=LightsaberItem.getBladeProgress(stack,player.level().getGameTime(),0)
                +LightsaberItem.getRearProgress(stack,player.level().getGameTime(),0);
        float target=.342125F*(1F+.22F*Math.max(0F,progress-1F));
        volume+=(target-volume)*.25F;
        follow();
    }

    private void follow() {
        x = player.getX();
        y = player.getY() + 1.0;
        z = player.getZ();
    }
}

