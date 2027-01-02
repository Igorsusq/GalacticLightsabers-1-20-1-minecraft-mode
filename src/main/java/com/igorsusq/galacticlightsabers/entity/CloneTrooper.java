package com.igorsusq.galacticlightsabers.entity;

import com.igorsusq.galacticlightsabers.registry.ModItems;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class CloneTrooper extends PathfinderMob {
    private static final EntityDataAccessor<Boolean> RELOADING=
            SynchedEntityData.defineId(CloneTrooper.class,EntityDataSerializers.BOOLEAN);
    private static final int MAGAZINE_SIZE=15,RELOAD_TICKS=36;
    private int shootDelay,burst,ammo=MAGAZINE_SIZE,reloadTicks;

    public CloneTrooper(EntityType<? extends CloneTrooper> type,Level level){
        super(type,level);setPersistenceRequired();
        setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(ModItems.BLASTER.get()));
        setDropChance(EquipmentSlot.MAINHAND,0);
    }
    @Override protected void defineSynchedData(){
        super.defineSynchedData();
        entityData.define(RELOADING,false);
    }
    public boolean isReloading(){return entityData.get(RELOADING);}
    public static AttributeSupplier.Builder attributes(){
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH,20).add(Attributes.MOVEMENT_SPEED,.29)
            .add(Attributes.FOLLOW_RANGE,32).add(Attributes.ATTACK_DAMAGE,2);
    }
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(2,new RangedGoal());
        goalSelector.addGoal(5,new WaterAvoidingRandomStrollGoal(this,.75));
        goalSelector.addGoal(6,new LookAtPlayerGoal(this,Player.class,8));
    }
    /** Clones treat unaffiliated survival/adventure players as hostile rebels.
     * FactionCombatant.enemy intentionally treats faction 0 as neutral globally;
     * applying that rule here made freshly joined players invisible to clone AI. */
    private boolean isEnemy(LivingEntity target){
        if(target instanceof Player player){
            return player!=this&&!player.isCreative()&&!player.isSpectator()
                    &&FactionCombatant.factionOf(player)!=1;
        }
        return FactionCombatant.enemy(this,target);
    }
    @Override public void aiStep(){
        super.aiStep();
        if(level().isClientSide||!isAlive())return;
        if(getTarget()!=null&&(!isEnemy(getTarget())||distanceToSqr(getTarget())>40*40))setTarget(null);
        if(getTarget()==null&&tickCount%6==0){
            var list=level().getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(32),
                t->isEnemy(t)&&hasLineOfSight(t));
            setTarget(list.stream().min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null));
        }
    }
    private final class RangedGoal extends Goal{
        RangedGoal(){setFlags(java.util.EnumSet.of(Flag.MOVE,Flag.LOOK));}
        @Override public boolean canUse(){return getTarget()!=null&&getTarget().isAlive();}
        @Override public void stop(){getNavigation().stop();setAggressive(false);burst=0;}
        @Override public boolean requiresUpdateEveryTick(){return true;}
        @Override public void tick(){
            LivingEntity target=getTarget();if(target==null)return;
            if(reloadTicks>0){
                reloadTicks--;
                setAggressive(false);
                getNavigation().stop();
                if(reloadTicks==0)entityData.set(RELOADING,false);
                return;
            }
            if(ammo<=0){
                reloadTicks=RELOAD_TICKS;
                entityData.set(RELOADING,true);
                setAggressive(false);
                getNavigation().stop();
                return;
            }
            setAggressive(true);getLookControl().setLookAt(target,30,30);
            double distance=distanceTo(target);
            boolean visible=hasLineOfSight(target);
            if(tickCount%5==0){
                if(distance<6){
                    Vec3 away=position().subtract(target.position()).multiply(1,0,1);
                    if(away.lengthSqr()<1.0e-5)away=getLookAngle().multiply(-1,0,-1);
                    away=away.normalize();
                    Vec3 retreat=position().add(away.scale(5));
                    if(!getNavigation().moveTo(retreat.x,retreat.y,retreat.z,1.25)){
                        Vec3 flank=position().add(away.yRot(.9F).scale(3));
                        getNavigation().moveTo(flank.x,flank.y,flank.z,1.15);
                    }
                }else if(distance>17||!visible)getNavigation().moveTo(target,1.0);
                else getNavigation().stop();
            }
            if(shootDelay>0)shootDelay--;
            if(visible&&distance<22&&distance>1.3&&shootDelay==0){
                Vec3 origin=getEyePosition().add(0,-.23,0);
                Vec3 aim=target.getEyePosition().add(target.getDeltaMovement().scale(Math.min(8,distance/2.2))).subtract(origin);
                origin=origin.add(aim.normalize().scale(.6));
                if(BlasterBolt.fire(CloneTrooper.this,origin,aim)){
                    ammo--;
                    swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    burst++;shootDelay=burst>=3?28:6;if(burst>=3)burst=0;
                }
            }
        }
    }
}
