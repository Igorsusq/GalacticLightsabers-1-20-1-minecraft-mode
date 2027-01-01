package com.igorsusq.galacticlightsabers.client;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
final class ArcSound extends AbstractTickableSoundInstance {
    private final LivingEntity caster;
    ArcSound(LivingEntity caster){
        super(SoundEvent.createVariableRangeEvent(new ResourceLocation("galacticlightsabers","force_lightning_loop")),SoundSource.PLAYERS,RandomSource.create());
        this.caster=caster;
        looping=true;delay=0;volume=.12F;
        tick();
    }
    public void tick(){
        if(caster.isRemoved()){stop();return;}
        if(!ForceClient.lightning(caster)){volume-=.10F;if(volume<=.02F){stop();return;}}
        else {
            float goal=(float)(.43+.09*(1-LightningStyle.budget(ForceClient.streamCount(caster))));
            volume+=(goal-volume)*.34F;
            pitch=(float)(.97+.045*LightningStyle.noise(caster.getId(),4,caster.tickCount*.65));
        }
        x=caster.getX();y=caster.getEyeY();z=caster.getZ();
    }
}
