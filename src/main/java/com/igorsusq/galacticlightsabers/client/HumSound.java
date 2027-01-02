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
        this.volume = 0.01F; // 15% above the 0.2.4 idle volume.
        relative=player==net.minecraft.client.Minecraft.getInstance().player;
        follow();
    }

    boolean gone(net.minecraft.client.multiplayer.ClientLevel world) {
        return player.isRemoved() || world.getEntity(player.getId()) != player;
    }

    public boolean matches(LivingEntity other, LightsaberItem item) {
        return player == other && saber.sounds() == item.sounds();
    }

    static net.minecraft.world.item.ItemStack stack(LivingEntity e){
        if(!e.isAlive()||e.isSpectator())return net.minecraft.world.item.ItemStack.EMPTY;
        var main=e.getMainHandItem();var off=e.getOffhandItem();
        long now=e.level().getGameTime();
        if(main.getItem() instanceof LightsaberItem&&!LightsaberItem.inFlight(main)&&LightsaberItem.maxBladeProgress(main,now,0)>.02F)return main;
        if(off.getItem() instanceof LightsaberItem&&!LightsaberItem.inFlight(off)&&LightsaberItem.maxBladeProgress(off,now,0)>.02F)return off;
        return net.minecraft.world.item.ItemStack.EMPTY;
    }
    @Override
    public void tick() {
        var stack = stack(player);
        if (player.isRemoved() || !player.isAlive() || !(stack.getItem() instanceof LightsaberItem held)
                || held.sounds() != saber.sounds() ) {
            stop();
            return;
        }
        float progress=LightsaberItem.getBladeProgress(stack,player.level().getGameTime(),0)
                +LightsaberItem.getRearProgress(stack,player.level().getGameTime(),0);
        float target=.342125F*Math.min(1F,progress)*(1F+.22F*Math.max(0F,progress-1F));
        volume+=(target-volume)*.25F;
        follow();
    }

    private void follow() {
        x=relative?0:player.getX();y=relative?0:player.getY()+1.0;z=relative?0:player.getZ();
    }
}

