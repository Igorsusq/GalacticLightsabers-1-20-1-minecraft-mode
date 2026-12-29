package com.igorsusq.galacticlightsabers.combat;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid=GalacticLightsabers.MOD_ID)
public final class ForcePower {
    private static final String SIDE="GLForceSide", READY="GLForceReady";
    private static final WeakHashMap<ServerPlayer,Long> active=new WeakHashMap<>();
    private static int side(ServerPlayer p){return p.getPersistentData().getInt(SIDE);}
    public static boolean casting(ServerPlayer p){return active.containsKey(p);}
    private static boolean allowed(ServerPlayer p){
        return p.isAlive() && !p.isSpectator() && !p.isUsingItem() && p.getOffhandItem().isEmpty() && side(p)==2;
    }
    public static void input(ServerPlayer p,int action){
        if(action==0){stop(p);return;}
        if(!p.isAlive() || p.isSpectator())return;
        if(action==1 || action==2){
            stop(p);
            p.getPersistentData().putInt(SIDE,action);
            ModNetwork.side(p,action);
        } else if(action==3 && allowed(p) && !casting(p) && !SaberStrikes.busy(p)
                && p.level().getGameTime()>=p.getPersistentData().getLong(READY)){
            active.put(p,p.level().getGameTime());
        }
    }
    private static void stop(ServerPlayer p){
        if(active.remove(p)==null)return;
        p.getPersistentData().putLong(READY,p.level().getGameTime()+80);
        ModNetwork.arc(p,p.position(),-1);
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){
        if(e.getEntity() instanceof ServerPlayer p) ModNetwork.side(p,side(p));
    }
    @SubscribeEvent public static void clone(PlayerEvent.Clone e){
        var old=e.getOriginal().getPersistentData();
        var data=e.getEntity().getPersistentData();
        data.putInt(SIDE,old.getInt(SIDE));
        data.putLong(READY,old.getLong(READY));
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p)stop(p);
    }
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e){
        if(e.getEntity() instanceof ServerPlayer p){stop(p);ModNetwork.side(p,side(p));}
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || !casting(p))return;
        int age=(int)(p.level().getGameTime()-active.get(p));
        if(!allowed(p)||age>=64){stop(p);return;}
        if(age%2!=0)return;
        var level=p.serverLevel();
        Vec3 eye=p.getEyePosition(), delta=p.getLookAngle().scale(12);
        Vec3 end=level.clip(new ClipContext(eye,eye.add(delta),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).getLocation();
        var hit=ProjectileUtil.getEntityHitResult(p,eye,end,p.getBoundingBox().expandTowards(delta).inflate(1),
                x->x instanceof LivingEntity && x.isAlive() && x.isPickable() && !x.isSpectator(),eye.distanceToSqr(end));
        if(hit!=null)end=hit.getLocation();
        ModNetwork.arc(p,end,age);
        if(age<4)return;
        if(age%10==4){
            level.playSound(null,p.getX(),p.getY(),p.getZ(),SoundEvents.TRIDENT_RETURN,SoundSource.PLAYERS,.45F,1.8F);
            if(hit!=null && hit.getEntity() instanceof LivingEntity target && !p.isAlliedTo(target)
                    && p.hasLineOfSight(target) && (!(target instanceof Player other)
                    || level.getServer().isPvpAllowed() && p.canHarmPlayer(other))){
                target.hurt(level.damageSources().indirectMagic(p,p),3F);
            }
        }
    }
}
