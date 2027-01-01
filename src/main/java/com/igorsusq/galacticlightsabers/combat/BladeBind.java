package com.igorsusq.galacticlightsabers.combat;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.entity.FactionCombatant;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/** One server-owned contest per pair. No position lock, immunity or extra damage. */
@Mod.EventBusSubscriber(modid=GalacticLightsabers.MOD_ID)
public final class BladeBind {
    private static final Map<LivingEntity,BladeBind> PAIRS=new IdentityHashMap<>();
    private static final Map<LivingEntity,Long> NEXT=new WeakHashMap<>();
    private final LivingEntity a,b;
    private final ItemStack first,second;
    private final long start;
    private int bonusA,bonusB,pressure;
    private BladeBind(LivingEntity a,LivingEntity b,long now){
        this.a=a;this.b=b;start=now;
        first=a.getMainHandItem();second=b.getMainHandItem();
    }
    public static boolean active(LivingEntity e){return PAIRS.containsKey(e);}
    static boolean paired(LivingEntity a,LivingEntity b){return active(a)&&PAIRS.get(a)==PAIRS.get(b);}
    static void cancel(LivingEntity e){var bind=PAIRS.get(e);if(bind!=null)bind.release(false);}
    private static boolean eligible(LivingEntity e){
        return !e.isRemoved()&&e.isAlive()&&!e.isSpectator()&&e.onGround()&&!e.isPassenger()
                &&!e.isInWaterOrBubble()&&!ForceEffects.restrained(e)&&!CombatTechnique.active(e)
                &&LightsaberItem.heldActive(e.getMainHandItem())&&!SaberThrow.active(e)
                &&(!(e instanceof ServerPlayer p)||!ForcePower.casting(p));
    }
    private boolean intact(){
        return eligible(a)&&eligible(b)&&a.level()==b.level()&&a.getMainHandItem()==first&&b.getMainHandItem()==second
                &&a.distanceToSqr(b)<=3.5*3.5&&a.hasLineOfSight(b)&&b.hasLineOfSight(a)
                &&SaberGuard.facing(a,b)&&SaberGuard.facing(b,a);
    }
    static boolean begin(LivingEntity a,LivingEntity b){
        long now=a.level().getGameTime();
        if(active(a)||active(b)||NEXT.getOrDefault(a,0L)>now||NEXT.getOrDefault(b,0L)>now
                ||!GuardRules.bindRange(a.distanceToSqr(b),SaberGuard.energy(a),SaberGuard.energy(b)))return false;
        if(b instanceof FactionCombatant npc&&!npc.bladeContact())return false;
        BladeBind duel=new BladeBind(a,b,now);
        if(!duel.intact())return false;
        for(var e:List.of(a,b)){
            PAIRS.put(e,duel);NEXT.put(e,now+GuardRules.BIND_COOLDOWN);
            if(e instanceof ServerPlayer p){
                SaberStrikes.interrupt(p);
                var patch=yesman.epicfight.world.capabilities.EpicFightCapabilities.getEntityPatch(p,yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch.class);
                if(patch!=null&&EpicSaberCombat.controls(p))patch.playAnimationSynchronized(SaberChoreography.BIND,0);
            }
            if(e instanceof FactionCombatant npc)npc.stagger();
            SaberGuard.spendTechnique(e,8);
            ModNetwork.bind(e,true);
        }
        return true;
    }
    static void press(LivingEntity e){
        BladeBind duel=PAIRS.get(e);
        if(duel==null)return;
        int value=GuardRules.pressure((int)(e.level().getGameTime()-duel.start));
        if(e==duel.a&&duel.bonusA==0)duel.bonusA=value;
        if(e==duel.b&&duel.bonusB==0)duel.bonusB=value;
    }
    private void update(){
        if(!intact()){release(false);return;}
        int age=(int)(a.level().getGameTime()-start);
        if(age<0||age>=GuardRules.BIND_TICKS){release(age==GuardRules.BIND_TICKS);return;}
        if(age%3==0){
            ModNetwork.contact(a,b,false);
            var position=a.getEyePosition().lerp(b.getEyePosition(),.5).add(0,-.35,0);
            if(a.level() instanceof net.minecraft.server.level.ServerLevel level)
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,position.x,position.y,position.z,6,.12,.12,.12,.04);
            pressure=TechniqueRules.bindPressure(pressure,SaberGuard.energy(a),SaberGuard.energy(b),bonusA,bonusB);
            if(Math.abs(pressure)>=5){
                LivingEntity loser=pressure>0?b:a,winner=pressure>0?a:b;
                var away=loser.position().subtract(winner.position()).multiply(1,0,1).normalize();
                loser.push(away.x*.035,0,away.z*.035);loser.hurtMarked=true;
            }
        }
        for(var e:List.of(a,b)){
            if(e instanceof FactionCombatant npc&&age>=5&&age<=12&&e.getRandom().nextFloat()<.22F)
                press(e);
        }
    }
    private void release(boolean resolve){
        PAIRS.remove(a);PAIRS.remove(b);
        for(var e:List.of(a,b))if(!e.isRemoved())ModNetwork.bind(e,false);
        if(!resolve)return;
        int result=GuardRules.outcome(SaberGuard.energy(a),bonusA+Math.max(0,pressure),SaberGuard.energy(b),bonusB+Math.max(0,-pressure));
        ModNetwork.contact(a,b,true);
        finish(a,b,result);finish(b,a,-result);
    }
    private static void finish(LivingEntity e,LivingEntity other,int result){
        if(result>0){
            if(e instanceof ServerPlayer p)SaberStrikes.parry(p);
            if(e instanceof FactionCombatant npc)npc.parry();
            return;
        }
        e.knockback(result==0?.23:.48,other.getX()-e.getX(),other.getZ()-e.getZ());
        if(e instanceof ServerPlayer)e.hurtMarked=true;
        ModNetwork.guardImpact(e,true);
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event){
        if(event.phase!=TickEvent.Phase.END||PAIRS.isEmpty())return;
        for(BladeBind duel:new HashSet<>(PAIRS.values()))duel.update();
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent event){PAIRS.clear();NEXT.clear();}
}
