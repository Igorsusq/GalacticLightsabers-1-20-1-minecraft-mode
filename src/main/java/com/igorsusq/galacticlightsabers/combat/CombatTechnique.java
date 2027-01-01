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

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid=com.igorsusq.galacticlightsabers.GalacticLightsabers.MOD_ID)
public final class CombatTechnique {
    private record State(long start,long activeUntil,long ready,int kind,Vec3 direction,net.minecraft.world.level.Level level,boolean used,net.minecraft.world.item.ItemStack weapon){}
    private static final WeakHashMap<LivingEntity,State> STATES=new WeakHashMap<>();
    private CombatTechnique(){}
    public static boolean active(LivingEntity e){
        State s=STATES.get(e);
        return s!=null&&s.level==e.level()&&e.level().getGameTime()<s.activeUntil;
    }
    public static boolean claimLanding(LivingEntity e){
        State s=STATES.get(e);
        if(s==null||s.level!=e.level()||s.used||s.weapon!=e.getMainHandItem()||!e.onGround()
                ||!landingWindow(s.kind,(int)(e.level().getGameTime()-s.start))||!LightsaberItem.heldActive(s.weapon)
                ||e.isInWaterOrBubble()||e.isPassenger()||e.isFallFlying()||ForceEffects.restrained(e))return false;
        STATES.put(e,new State(s.start,s.activeUntil,s.ready,s.kind,s.direction,s.level,true,s.weapon));
        return true;
    }
    public static boolean aerialActive(LivingEntity e){
        State s=STATES.get(e);
        return active(e)&&s.weapon==e.getMainHandItem()&&s.kind==LEAP&&!e.onGround()&&!ForceEffects.restrained(e)
                &&LightsaberItem.heldActive(e.getMainHandItem());
    }
    public static boolean claimAerialStrike(LivingEntity e){
        State s=STATES.get(e);
        if(!aerialActive(e)||s.used||!aerialWindow(s.kind,(int)(e.level().getGameTime()-s.start)))return false;
        STATES.put(e,new State(s.start,s.activeUntil,s.ready,s.kind,s.direction,s.level,true,s.weapon));
        return true;
    }
    public static void request(ServerPlayer p,int kind){
        if(kind>=10&&kind<=14){if(p.isAlive()&&!p.isSpectator())EpicSaberCombat.direction(p,kind-10);return;}
        if(BladeBind.active(p)||SaberGuard.broken(p)||!p.isAlive()||p.isSpectator()||p.isPassenger()||ForceEffects.restrained(p))return;
        if(kind==OFFHAND){toggleOffhand(p);return;}
        if(SaberStrikes.busy(p)||ForcePower.casting(p))return;
        CombatForm form=LightsaberItem.effective(p,CombatForm.fromName(p.getPersistentData().getString(CombatForm.TAG)));
        if(kind==SPECIAL){SaberSpecials.strike(p,form);return;}
        if(kind==FORWARD&&!EpicSaberCombat.controls(p))kind=BACK;
        if(begin(p,kind,form)&&kind==FEINT)SaberStrikes.primeFeint(p);
    }
    public static boolean npc(PathfinderMob p,int kind,CombatForm form){return begin(p,kind,form);}
    private static boolean begin(LivingEntity e,int kind,CombatForm form){
        if(!valid(kind)||!e.isAlive()||e.isSpectator()||e.isPassenger()||!e.onGround()||e.isInWaterOrBubble()
                ||e.isFallFlying()||e.isUsingItem()||ForceEffects.restrained(e)
                ||SaberThrow.active(e)||!LightsaberItem.heldActive(e.getMainHandItem())||isLeap(kind)&&!canLeap(form))return false;
        var epic = e instanceof ServerPlayer player && EpicSaberCombat.controls(player);
        var patch = epic ? SaberSpecials.available((ServerPlayer)e) : null;
        if(epic && (patch==null || e.horizontalCollision && isLeap(kind)))return false;
        long now=e.level().getGameTime();
        State old=STATES.get(e);
        if(old!=null&&old.level==e.level()&&now<old.ready||!SaberGuard.spendTechnique(e,cost(kind)))return false;
        double yaw=Math.toRadians(e.getYRot());
        Vec3 forward=new Vec3(-Math.sin(yaw),0,Math.cos(yaw));
        Vec3 right=new Vec3(-Math.cos(yaw),0,-Math.sin(yaw));
        Vec3 direction=isLeap(kind)?forward:kind==BACK?forward.scale(-1):right.scale(side(kind));
        // Native dodges already move the player. Only the leap needs a launch impulse.
        if(epic&&!isLeap(kind))direction=Vec3.ZERO;
        STATES.put(e,new State(now,now+duration(kind),now+cooldown(kind),kind,direction,e.level(),false,e.getMainHandItem()));
        if(e instanceof PathfinderMob mob)mob.getNavigation().stop();
        if(epic)SaberSpecials.evade(patch,kind);
        else ModNetwork.techniqueCue(e,kind);
        return true;
    }
    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void move(net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent event){
        LivingEntity e=event.getEntity();
        if(e.level().isClientSide)return;
        State s=STATES.get(e);
        if(s==null)return;
        long now=e.level().getGameTime();
        if(s.level!=e.level()||now>=s.ready){STATES.remove(e);return;}
        if(s.kind==FEINT)return;
        if(now>=s.activeUntil){
            if(!s.used&&s.kind==FLIP&&(s.weapon!=e.getMainHandItem()||!LightsaberItem.heldActive(s.weapon)))
                STATES.put(e,new State(s.start,now,s.ready,FEINT,Vec3.ZERO,s.level,true,net.minecraft.world.item.ItemStack.EMPTY));
            return;
        }
        if(!e.isAlive()||s.weapon!=e.getMainHandItem()||e.isPassenger()||e.isInWaterOrBubble()||e.isFallFlying()
                ||ForceEffects.restrained(e)||!LightsaberItem.heldActive(e.getMainHandItem())){
            STATES.put(e,new State(s.start,now,s.ready,FEINT,Vec3.ZERO,s.level,true,net.minecraft.world.item.ItemStack.EMPTY));ModNetwork.techniqueCue(e,NONE);return;
        }
        if(s.direction==Vec3.ZERO)return;
        int elapsed=(int)(now-s.start);
        if(elapsed<=0)return;
        if(e instanceof PathfinderMob mob)mob.getNavigation().stop();
        if(e.horizontalCollision){ // do not accelerate into a wall after impact
            STATES.put(e,new State(s.start,now,s.ready,FEINT,Vec3.ZERO,s.level,true,net.minecraft.world.item.ItemStack.EMPTY));ModNetwork.techniqueCue(e,NONE);return;
        }
        Vec3 current=e.getDeltaMovement();
        double v=speed(s.kind,elapsed);
        if(e instanceof ServerPlayer p && EpicSaberCombat.controls(p))v*=.55;
        // Preserve gravity; the Ataru leap has a single stronger takeoff, never repeated in midair.
        double y=isLeap(s.kind)&&elapsed==1&&e.onGround()?Math.max(current.y,leapLift()):current.y;
        double x=current.x+(s.direction.x*v-current.x)*.65;
        double z=current.z+(s.direction.z*v-current.z)*.65;
        e.setDeltaMovement(x,y,z);
        e.hurtMarked=true;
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
