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
        super(SoundEvent.createVariableRangeEvent(new ResourceLocation("galacticlightsabers","force_lightning_loop")),SoundSource.PLAYERS,RandomSource.create());
        this.caster=caster;
        looping=true;delay=0;volume=.12F;
        tick();
    }
    public void tick(){
        if(caster.isRemoved()){stop();return;}
        if(!ForceClient.lightning(caster)){volume-=.17F;if(volume<=.02F){stop();return;}}
        else volume=Math.min(.76F,volume+.22F);
        x=caster.getX();y=caster.getEyeY();z=caster.getZ();
    }
}
