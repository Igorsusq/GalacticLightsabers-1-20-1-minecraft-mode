package com.igorsusq.galacticlightsabers.combat;

import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;
import net.minecraft.sounds.SoundSource;
import java.util.WeakHashMap;
import static com.igorsusq.galacticlightsabers.combat.TechniqueRules.*;

public final class CombatTechnique {
    private record State(long activeUntil,long ready){}
    private static final WeakHashMap<LivingEntity,State> STATES=new WeakHashMap<>();
    private CombatTechnique(){}
    public static boolean active(LivingEntity e){
        State s=STATES.get(e);
        return s!=null&&e.level().getGameTime()<s.activeUntil;
    }
    public static void request(ServerPlayer p,int kind){
        if(!p.isAlive()||p.isSpectator()||p.isPassenger()||ForceEffects.restrained(p))return;
        if(kind==OFFHAND){toggleOffhand(p);return;}
        if(SaberStrikes.busy(p)||ForcePower.casting(p))return;
        CombatForm form=LightsaberItem.effective(p,CombatForm.fromName(p.getPersistentData().getString(CombatForm.TAG)));
        if(begin(p,kind,form)&&kind==FEINT)SaberStrikes.primeFeint(p);
    }
    public static boolean npc(PathfinderMob p,int kind,CombatForm form){return begin(p,kind,form);}
    private static boolean begin(LivingEntity e,int kind,CombatForm form){
        if(!valid(kind)||!e.isAlive()||e.isSpectator()||e.isPassenger()||!e.onGround()||e.isInWaterOrBubble()
                ||e.isFallFlying()||e.isUsingItem()||ForceEffects.restrained(e)
                ||SaberThrow.active(e)||!LightsaberItem.heldActive(e.getMainHandItem())||kind==LEAP&&!canLeap(form))return false;
        long now=e.level().getGameTime();
        State old=STATES.get(e);
        if(old!=null&&now<old.ready||!SaberGuard.spendTechnique(e,cost(kind)))return false;
        STATES.put(e,new State(now+duration(kind),now+cooldown(kind)));
        if(e instanceof PathfinderMob mob)mob.getNavigation().stop();
        if(kind!=FEINT){
            double yaw=Math.toRadians(e.getYRot());
            Vec3 forward=new Vec3(-Math.sin(yaw),0,Math.cos(yaw));
            Vec3 right=new Vec3(-Math.cos(yaw),0,-Math.sin(yaw));
            Vec3 motion=kind==LEAP?forward.scale(.50):kind==BACK?forward.scale(-.54):right.scale(side(kind)*.58);
            e.setDeltaMovement(motion.x,kind==LEAP?.54:.19,motion.z);
            e.hurtMarked=true;
        }
        ModNetwork.techniqueCue(e,kind);
        return true;
    }
    private static void toggleOffhand(ServerPlayer p){
        var main=p.getMainHandItem();var off=p.getOffhandItem();
        if(!LightsaberItem.heldActive(main)||LightsaberItem.staff(main)||!(off.getItem() instanceof LightsaberItem item)
                ||LightsaberItem.staff(off)||LightsaberItem.inFlight(off)||SaberStrikes.busy(p)||active(p)||ForcePower.casting(p))return;
        boolean on=!LightsaberItem.frontActive(off);
        LightsaberItem.setActive(off,on,p.level().getGameTime());
        p.level().playSound(null,p.blockPosition(),(on?item.sounds().ignite():item.sounds().retract()).get(),SoundSource.PLAYERS,.7F,1F);
        p.getInventory().setChanged();
    }
}
