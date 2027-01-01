package com.igorsusq.galacticlightsabers.client;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

final class MenuMusicSound extends AbstractTickableSoundInstance {
    MenuMusicSound(SoundEvent event) {
        super(event, SoundSource.MUSIC, RandomSource.create());
        this.looping = false;
        this.delay = 0;
        this.volume = 0.55F;
        this.pitch = 1.0F;
        this.relative = true;
        this.attenuation = Attenuation.NONE;
    }

    void cancel() { stop(); }

    @Override
    public void tick() {
        // The client event handler owns the lifetime of this single menu track.
    }
}

