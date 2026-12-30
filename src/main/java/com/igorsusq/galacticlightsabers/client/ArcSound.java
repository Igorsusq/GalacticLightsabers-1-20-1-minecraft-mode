package com.igorsusq.galacticlightsabers.client;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
final class ArcSound extends AbstractTickableSoundInstance {
    private final Player caster;
    ArcSound(Player caster){
        super(SoundEvent.createVariableRangeEvent(new ResourceLocation("galacticlightsabers","force_arc")),SoundSource.PLAYERS,RandomSource.create());
        this.caster=caster;
        looping=true;delay=0;volume=.55F;
        tick();
    }
    public void tick(){
        if(caster.isRemoved()||!ForceClient.active(caster)||ForceClient.pushing(caster)){stop();return;}
        x=caster.getX();y=caster.getEyeY();z=caster.getZ();
    }
}
