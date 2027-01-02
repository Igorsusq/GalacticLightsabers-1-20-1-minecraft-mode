package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import java.util.WeakHashMap;

/** Play transitions from the same replicated timestamp that starts the visible blade.
 * No sound packet races against the equipment packet, and no repeated NBT updates replay it. */
final class SaberAudio {
    private static final WeakHashMap<LivingEntity,Channel[]> states=new WeakHashMap<>();
    private static final class Channel {
        long stamp=Long.MIN_VALUE;
        boolean active;
        LightsaberItem item;
        Transition sound;
    }
    static void clear(){states.clear();}
    static void update(Minecraft mc,LivingEntity entity){
        Channel[] channels=states.computeIfAbsent(entity,key->new Channel[]{new Channel(),new Channel(),new Channel(),new Channel()});
        update(mc,entity,entity.getMainHandItem(),false,channels[0]);
        update(mc,entity,entity.getMainHandItem(),true,channels[1]);
        update(mc,entity,entity.getOffhandItem(),false,channels[2]);
        update(mc,entity,entity.getOffhandItem(),true,channels[3]);
    }
    private static void update(Minecraft mc,LivingEntity entity,ItemStack stack,boolean rear,Channel c){
        if(!entity.isAlive()||entity.isSpectator()||!(stack.getItem() instanceof LightsaberItem item)
                ||LightsaberItem.inFlight(stack)||rear&&!item.isStaff()){
            if(c.sound!=null){mc.getSoundManager().stop(c.sound);c.sound=null;}
            c.item=null;return;
        }
        long stamp=LightsaberItem.transitionTick(stack,rear),now=entity.level().getGameTime();
        boolean active=rear?LightsaberItem.rearActive(stack):LightsaberItem.frontActive(stack);
        if(c.item==item&&c.stamp==stamp&&c.active==active)return;
        if(c.sound!=null){mc.getSoundManager().stop(c.sound);c.sound=null;}
        boolean changed=c.item!=item||c.active!=active||c.stamp!=stamp;
        c.item=item;c.stamp=stamp;c.active=active;
        if(!changed||stamp==Long.MIN_VALUE||now-stamp< -2||now-stamp>=8)return;
        float progress=rear?LightsaberItem.getRearProgress(stack,now,0):LightsaberItem.getBladeProgress(stack,now,0);
        float remaining=active?1-progress:progress;
        if(remaining<=.01F)return;
        c.sound=new Transition(entity,item,active,Math.min(2F,1F/Math.max(.5F,remaining)),rear);
        mc.getSoundManager().play(c.sound);
    }
    private static final class Transition extends AbstractTickableSoundInstance {
        private final LivingEntity owner;
        Transition(LivingEntity e,LightsaberItem item,boolean on,float speed,boolean rear){
            super((on?item.sounds().ignite():item.sounds().retract()).get(),SoundSource.PLAYERS,SoundInstance.createUnseededRandom());
            owner=e;volume=rear?.70F:.88F;pitch=speed;looping=false;
            relative=e==Minecraft.getInstance().player;
            follow();
        }
        private void follow(){x=relative?0:owner.getX();y=relative?0:owner.getEyeY();z=relative?0:owner.getZ();}
        @Override public void tick(){if(owner.isRemoved()||!owner.isAlive())stop();else follow();}
    }
}
