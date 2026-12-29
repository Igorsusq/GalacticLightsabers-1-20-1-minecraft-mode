package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/** Looping hum that follows a player while an active saber is in the main hand. */
public class HumSound extends AbstractTickableSoundInstance {
    private final Player player;
    private final LightsaberItem saber;

    public HumSound(Player player, LightsaberItem saber) {
        super(saber.sounds().hum().get(), SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        this.player = player;
        this.saber = saber;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.35F;
        follow();
    }

    public boolean matches(Player other, LightsaberItem item) {
        return player == other && saber.sounds() == item.sounds();
    }

    @Override
    public void tick() {
        var stack = player.getMainHandItem();
        if (player.isRemoved() || !player.isAlive() || !(stack.getItem() instanceof LightsaberItem held)
                || held.sounds() != saber.sounds() || !LightsaberItem.isActive(stack)) {
            stop();
            return;
        }
        follow();
    }

    private void follow() {
        x = player.getX();
        y = player.getY() + 1.0;
        z = player.getZ();
    }
}
