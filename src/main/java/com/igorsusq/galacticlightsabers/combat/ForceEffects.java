package com.igorsusq.galacticlightsabers.combat;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.entity.FactionCombatant;
import com.igorsusq.galacticlightsabers.registry.ModSounds;
import net.minecraft.core.BlockPos;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.lang.ref.WeakReference;
import java.util.WeakHashMap;
import static com.igorsusq.galacticlightsabers.combat.ForceSelection.*;

@Mod.EventBusSubscriber(modid=GalacticLightsabers.MOD_ID)
public final class ForceEffects {
    private record Timed(ServerLevel level,long until){}
    private record Restraint(ServerLevel level,long start,long until,WeakReference<LivingEntity> owner,Vec3 anchor,Vec3 initial,float yaw,float pitch,int kind){}
    private static final WeakHashMap<LivingEntity,Restraint> restraints=new WeakHashMap<>();
    private static final WeakHashMap<LivingEntity,Timed> barriers=new WeakHashMap<>(),jumps=new WeakHashMap<>();
    private ForceEffects(){}

    private static boolean valid(Timed effect,LivingEntity entity){
        return effect!=null&&entity.isAlive()&&entity.level()==effect.level&&effect.level.getGameTime()<effect.until;
    }
    private static boolean hostile(LivingEntity caster,LivingEntity target){
        if(target==null||target==caster||!target.isAlive()||target.isSpectator()||target.isPassenger()
                ||target.isSleeping()||caster.level()!=target.level()||caster.isAlliedTo(target)
                ||caster.distanceToSqr(target)>RESTRAINT_REACH*RESTRAINT_REACH||!caster.hasLineOfSight(target))return false;
        int other=FactionCombatant.factionOf(target),side=FactionCombatant.factionOf(caster);
        if(other!=NONE&&side==other)return false;
        if(target instanceof Player p){
            if(p.isCreative())return false;
            if(caster instanceof ServerPlayer player&&(!player.serverLevel().getServer().isPvpAllowed()||!player.canHarmPlayer(p)))return false;
        }
        return true;
    }
    private static boolean valid(Restraint effect,LivingEntity target){
        if(effect==null||target.level()!=effect.level||effect.level.getGameTime()>=effect.until)return false;
        LivingEntity caster=effect.owner.get();
        return caster!=null&&caster.isAlive()&&!caster.isSpectator()&&hostile(caster,target)
                &&available(FactionCombatant.factionOf(caster),effect.kind);
    }
    public static boolean restrained(LivingEntity target){return valid(restraints.get(target),target);}

    private static void ring(ServerLevel level,LivingEntity entity,SimpleParticleType type,double radius,double height){
        for(int i=0;i<16;i++){
            double a=2*Math.PI*i/16+level.getGameTime()*.10;
            level.sendParticles(type,entity.getX()+radius*Math.cos(a),entity.getY()+height,entity.getZ()+radius*Math.sin(a),1,0,0,0,0);
        }
    }
    public static boolean cast(LivingEntity caster,LivingEntity target,int kind){
        if(!(caster.level() instanceof ServerLevel level)||!caster.isAlive()||caster.isSpectator()||restrained(caster)
                ||!available(FactionCombatant.factionOf(caster),kind))return false;
        long now=level.getGameTime();
        switch(kind){
            case STASIS,CHOKE -> {
                if(!hostile(caster,target)||restrained(target))return false;
                Vec3 anchor=target.position();
                if(kind==CHOKE){
                    double lift=0;
                    for(int i=1;i<=6;i++){
                        double dy=i*.2;
                        var box=target.getBoundingBox().move(0,dy,0);
                        if(level.isOutsideBuildHeight(BlockPos.containing(anchor.add(0,dy,0)))||!level.noCollision(target,box))break;
                        lift=dy;
                    }
                    anchor=anchor.add(0,lift,0);
                }
                Restraint effect=new Restraint(level,now,now+(kind==CHOKE?CHOKE_TICKS:STASIS_TICKS),new WeakReference<>(caster),anchor,target.position(),target.getYRot(),target.getXRot(),kind);
                restraints.put(target,effect);
                ModNetwork.pose(target,kind,now);
                hold(target,effect);
                if(kind==CHOKE)target.hurt(level.damageSources().indirectMagic(caster,caster),CHOKE_DAMAGE);

            }
            case BARRIER -> {
                if(valid(barriers.get(caster),caster))return false;
                barriers.put(caster,new Timed(level,now+BARRIER_TICKS));
                ring(level,caster,ParticleTypes.ENCHANT,.9,.9);
            }
            case HEAL -> {
                if(caster.getHealth()>=caster.getMaxHealth())return false;
                caster.heal(HEAL_AMOUNT);
                level.sendParticles(ParticleTypes.HEART,caster.getX(),caster.getY()+1,caster.getZ(),8,.4,.5,.4,0);
            }
            case SUPER_JUMP -> {
                if(!caster.onGround()||caster.isPassenger()||caster.isSleeping()||caster.isInWater()||valid(jumps.get(caster),caster))return false;
                caster.setDeltaMovement(caster.getLookAngle().normalize().scale(JUMP_VELOCITY));
                caster.hasImpulse=true;caster.hurtMarked=true;caster.fallDistance=0;
                jumps.put(caster,new Timed(level,now+JUMP_PROTECTION_TICKS));
                ring(level,caster,ParticleTypes.CLOUD,.65,.1);
            }
            default -> {return false;}
        }
        level.playSound(null,caster.blockPosition(),ModSounds.FORCE_PUSH.get(),SoundSource.PLAYERS,.65F,kind==CHOKE?.70F:kind==HEAL?1.45F:1.10F);
        return true;
    }
    private static void hold(LivingEntity target,Restraint effect){
        if(target instanceof PathfinderMob mob)mob.getNavigation().stop();
        target.setDeltaMovement(Vec3.ZERO);
        target.fallDistance=0;
        double u=Math.min(1,(effect.level.getGameTime()-effect.start)/18.0);
        Vec3 point=effect.initial.lerp(effect.anchor,u*u*(3-2*u));
        if(effect.kind==STASIS){
            target.setYRot(effect.yaw);target.setXRot(effect.pitch);
        }
        if(target.position().distanceToSqr(point)>1e-8){
            if(target instanceof ServerPlayer player)player.connection.teleport(point.x,point.y,point.z,target.getYRot(),target.getXRot());
            else target.setPos(point.x,point.y,point.z);
            target.hurtMarked=true;
        }
    }
    @SubscribeEvent public static void tick(LivingEvent.LivingTickEvent event){
        LivingEntity entity=event.getEntity();
        if(!(entity.level() instanceof ServerLevel level))return;
        long now=level.getGameTime();
        Restraint effect=restraints.get(entity);
        if(effect!=null){
            var box=entity.getBoundingBox().move(effect.anchor.subtract(entity.position()));
            if(!valid(effect,entity)||!level.noCollision(entity,box)){restraints.remove(entity);ModNetwork.pose(entity,NONE,now);}
            else{
                hold(entity,effect);
                long elapsed=now-effect.start;
                if(elapsed>0&&elapsed%20==0&&effect.kind==CHOKE){
                    LivingEntity caster=effect.owner.get();
                    if(caster!=null)entity.hurt(level.damageSources().indirectMagic(caster,caster),CHOKE_DAMAGE);
                }
                if(elapsed%10==0)ModNetwork.pose(entity,effect.kind,effect.start);
            }
        }
        Timed barrier=barriers.get(entity);
        if(barrier!=null){
            if(!valid(barrier,entity))barriers.remove(entity);
            else if(now%5==0){
                ring(level,entity,ParticleTypes.ENCHANT,.9,.55);
                ring(level,entity,ParticleTypes.END_ROD,.75,1.35);
            }
        }
        Timed jump=jumps.get(entity);
        if(jump!=null){
            if(!valid(jump,entity)||entity.onGround()&&now>jump.until-JUMP_PROTECTION_TICKS+4)jumps.remove(entity);
            else if(now%4==0)level.sendParticles(ParticleTypes.CLOUD,entity.getX(),entity.getY(),entity.getZ(),3,.2,.1,.2,.01);
        }
    }
    @SubscribeEvent public static void hurt(LivingHurtEvent event){
        LivingEntity entity=event.getEntity();
        if(valid(barriers.get(entity),entity)&&!event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)){
            event.setAmount(event.getAmount()*BARRIER_MULTIPLIER);
            ring((ServerLevel)entity.level(),entity,ParticleTypes.ELECTRIC_SPARK,.8,1);
        }
    }
    @SubscribeEvent public static void fall(LivingFallEvent event){
        LivingEntity entity=event.getEntity();
        jumps.remove(entity);
        int side=FactionCombatant.factionOf(entity);
        if(side!=JEDI&&side!=SITH)return;
        if(event.getDistance()<=30){event.setCanceled(true);entity.fallDistance=0;}
        else event.setDistance(event.getDistance()-27);
    }
}
