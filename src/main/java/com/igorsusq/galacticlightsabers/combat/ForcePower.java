package com.igorsusq.galacticlightsabers.combat;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.EntityHitResult;
import com.igorsusq.galacticlightsabers.entity.PloKoon;
import net.minecraft.sounds.*;
import net.minecraft.core.particles.ParticleTypes;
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
        return p.isAlive() && !p.isSpectator() && !p.isUsingItem() && p.getOffhandItem().isEmpty() && (side(p)==1||side(p)==2);
    }
    public static void input(ServerPlayer p,int action){
        if(action==0){if(side(p)==2)stop(p);return;}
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
        ModNetwork.arc(p,p.position(),-1,0);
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
    private static boolean hostile(ServerPlayer p,LivingEntity t){
        return t!=p && t.isAlive() && !t.isSpectator() && !p.isAlliedTo(t)
                && (!(t instanceof Player other) || (!other.isCreative() && p.serverLevel().getServer().isPvpAllowed()
                && p.canHarmPlayer(other))) && p.hasLineOfSight(t);
    }
    private static void pushEffect(LivingEntity p,ServerLevel level){
        var look=p.getLookAngle();
        var origin=p.getEyePosition();
        level.playSound(null,p.getX(),p.getY(),p.getZ(),SoundEvents.PLAYER_ATTACK_SWEEP,SoundSource.PLAYERS,1F,.65F);
        for(int i=-5;i<=5;i++){
            Vec3 v=look.yRot(i*.115F);
            Vec3 at=origin.add(v.scale(.8)).add(0,-.25,0);
            level.sendParticles(ParticleTypes.CLOUD,at.x,at.y,at.z,0,v.x,v.y,v.z,.45);
        }
    }

    /** Training push affects only the current student. No direct damage. */
    public static void trainerPush(PloKoon p,ServerPlayer target){
        if(!p.trainingWith(target)||!target.isAlive()||target.isSpectator()||target.isCreative()
                ||!p.hasLineOfSight(target)||p.level()!=target.level())return;
        Vec3 offset=target.getEyePosition().subtract(p.getEyePosition());
        double power=GuardRules.pushStrength(offset.length(),offset.normalize().dot(p.getLookAngle()));
        pushEffect(p,target.serverLevel());
        if(power<=0)return;
        Vec3 away=target.position().subtract(p.position());
        target.knockback(Math.min(.95,power),-away.x,-away.z);
        target.hurtMarked=true;
    }

    private record Ray(Vec3 end,EntityHitResult hit){}
    private static Ray ray(ServerPlayer p){
        Vec3 eye=p.getEyePosition(), delta=p.getLookAngle().scale(12);
        Vec3 end=p.serverLevel().clip(new ClipContext(eye,eye.add(delta),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).getLocation();
        var hit=ProjectileUtil.getEntityHitResult(p,eye,end,p.getBoundingBox().expandTowards(delta).inflate(1),
                x->x instanceof LivingEntity && x.isAlive() && x.isPickable() && !x.isSpectator(),eye.distanceToSqr(end));
        return new Ray(hit==null?end:hit.getLocation(),hit);
    }

    public static int lightningThreat(ServerPlayer caster,PloKoon target){
        Long start=active.get(caster);
        if(start==null||side(caster)!=2||!allowed(caster)||!hostile(caster,target))return -1;
        int age=(int)(caster.level().getGameTime()-start);
        if(age<0||age>=244)return -1;
        var hit=ray(caster).hit();
        if(hit==null||hit.getEntity()!=target)return -1;
        return age<=4?4-age:(10-(age-4)%10)%10;
    }

    private static void push(ServerPlayer p){
        var level=p.serverLevel();
        var look=p.getLookAngle();
        var origin=p.getEyePosition();
        pushEffect(p,level);
        for(var t:level.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(8))){
            Vec3 offset=t.getEyePosition().subtract(origin);
            double power=GuardRules.pushStrength(offset.length(),offset.normalize().dot(look));
            if(power<=0 || !hostile(p,t))continue;
            Vec3 away=t.position().subtract(p.position());
            t.knockback(power,-away.x,-away.z);
            t.hurtMarked=true;
        }
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || !casting(p))return;
        int age=(int)(p.level().getGameTime()-active.get(p));
        if(!allowed(p)||age>=244){stop(p);return;}
        if(side(p)==1){
            if(age>=8){stop(p);return;}
            if(age%2==0)ModNetwork.arc(p,p.position(),age,1);
            if(age==4)push(p);
            return;
        }
        if(age%2!=0)return;
        var level=p.serverLevel();
        var ray=ray(p);
        Vec3 end=ray.end();
        var hit=ray.hit();
        boolean pulse=age>=4 && age%10==4;
        boolean reflected=false;
        if(age>=4 && hit!=null && hit.getEntity() instanceof LivingEntity target && hostile(p,target)){
            if(SaberGuard.raised(target) && SaberGuard.facing(target,p)){
                end=target.getEyePosition().add(target.getLookAngle().scale(.68)).add(0,-.24,0);
                float residual=SaberGuard.residual(target,3F);
                if(pulse && SaberGuard.lightningImpact(target)){
                    reflected=true;
                    p.hurt(level.damageSources().indirectMagic(target,target),3F);
                }else if(pulse && residual>0)target.hurt(level.damageSources().indirectMagic(p,p),residual);
            }else if(pulse)target.hurt(level.damageSources().indirectMagic(p,p),3F);
        }
        ModNetwork.arc(p,end,age,reflected?2:0);

    }
}
