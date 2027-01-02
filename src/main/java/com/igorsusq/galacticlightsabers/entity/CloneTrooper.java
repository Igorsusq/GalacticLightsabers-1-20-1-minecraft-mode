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
import net.minecraft.util.Mth;

public final class CloneTrooper extends PathfinderMob {
    private static final EntityDataAccessor<Long> LAST_SHOT=
            SynchedEntityData.defineId(CloneTrooper.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> RELOADING=
            SynchedEntityData.defineId(CloneTrooper.class,EntityDataSerializers.BOOLEAN);
    private final BlasterCycle cycle=new BlasterCycle();
    private int unseen;
    private float oldAim,aim;

    public CloneTrooper(EntityType<? extends CloneTrooper> type,Level level){
        super(type,level);setPersistenceRequired();
        setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(ModItems.E11_BLASTER.get()));
        setDropChance(EquipmentSlot.MAINHAND,0);
    }
    @Override protected void defineSynchedData(){
        super.defineSynchedData();
        entityData.define(RELOADING,false);
        entityData.define(LAST_SHOT,-100L);
    }
    public boolean isReloading(){return entityData.get(RELOADING);}
    public float shotAge(float partial){return (level().getGameTime()-entityData.get(LAST_SHOT))+partial;}
    public float aim(float partial){return oldAim+(aim-oldAim)*partial;}
    @Override public HumanoidArm getMainArm(){return HumanoidArm.RIGHT;}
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
        if(!target.isAlive()||target.isRemoved()||target.level()!=level()||isAlliedTo(target))return false;
        if(target instanceof Player player){
            return !player.isCreative()&&!player.isSpectator()
                    &&FactionCombatant.factionOf(player)!=1;
        }
        return FactionCombatant.enemy(this,target);
    }
    @Override public void aiStep(){
        if(!level().isClientSide&&isAlive()){
            // Migrate old saves whose HandItems tag overwrote constructor equipment.
            if(getMainHandItem().isEmpty())
                setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(ModItems.E11_BLASTER.get()));
            cycle.tick();
            if(!cycle.reloading()&&isReloading())entityData.set(RELOADING,false);
            LivingEntity current=getTarget();
            if(current!=null&&(!isEnemy(current)||distanceToSqr(current)>40*40))setTarget(null);
            if(getTarget()==null||hasLineOfSight(getTarget()))unseen=0;
            else if(++unseen>=60)setTarget(null);
            if(tickCount%5==0&&(getTarget()==null||unseen>=5||tickCount%20==0)){
                var list=level().getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(32),
                        t->isEnemy(t)&&distanceToSqr(t)<=32*32&&hasLineOfSight(t));
                var best=list.stream().min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
                if(best!=null&&(getTarget()==null||unseen>=5||distanceToSqr(best)<distanceToSqr(getTarget())*.55)){
                    setTarget(best);
                    unseen=0;
                }
            }
        }
        super.aiStep();
        if(level().isClientSide){
            oldAim=aim;
            aim=Math.max(0,Math.min(1,aim+(isAggressive()?.25F:-.2F)));
        }
    }
    private final class RangedGoal extends Goal{
        RangedGoal(){setFlags(java.util.EnumSet.of(Flag.MOVE,Flag.LOOK));}
        @Override public boolean canUse(){return getTarget()!=null&&isEnemy(getTarget())&&!com.igorsusq.galacticlightsabers.combat.ForceEffects.restrained(CloneTrooper.this);}
        @Override public void stop(){getNavigation().stop();setAggressive(false);}
        @Override public boolean requiresUpdateEveryTick(){return true;}
        @Override public void tick(){
            LivingEntity target=getTarget();if(target==null)return;
            if(!canUse())return;
            getLookControl().setLookAt(target,40,30);
            lookAt(target,35,25);
            double distance=distanceTo(target);
            boolean visible=hasLineOfSight(target);
            setAggressive(visible&&!cycle.reloading());
            boolean withdraw=visible&&distance<(cycle.reloading()?10:6);
            if(withdraw&&onGround()&&distance>1.0){
                // A navigation path behind the trooper turns his back to the target.
                // Strafe while sighted, only seek a path if obstructed.
                getNavigation().stop();
                getMoveControl().strafe(-.86F,((tickCount/36+getId())&1)==0?.36F:-.36F);
            }else if(tickCount%5==0){
                if(!visible||distance>17)getNavigation().moveTo(target,1.08);
                else if(withdraw){
                    Vec3 away=position().subtract(target.position()).multiply(1,0,1);
                    if(away.lengthSqr()<1.0e-5)away=getLookAngle().multiply(-1,0,-1);
                    away=away.normalize();
                    Vec3 retreat=position().add(away.scale(5));
                    if(!getNavigation().moveTo(retreat.x,retreat.y,retreat.z,1.25)){
                        Vec3 flank=position().add(away.yRot(.9F).scale(3));
                        getNavigation().moveTo(flank.x,flank.y,flank.z,1.15);
                    }
                }else getNavigation().stop();
            }
            if(visible&&distance<=17){
                setYBodyRot(yBodyRot+Mth.clamp(Mth.wrapDegrees(getYRot()-yBodyRot),-26F,26F));
            }
            if(!visible||distance>22||!cycle.ready())return;
            Vec3 origin=getEyePosition().add(0,-.23,0);
            Vec3 velocity=target.getDeltaMovement().multiply(1,0,1);
            Vec3 chest=target.position().add(0,target.getBbHeight()*.64,0);
            Vec3 aim=chest.add(velocity.scale(Math.min(7,distance/BlasterBolt.SPEED))).subtract(origin);
            if(getLookAngle().dot(aim.normalize())<.78)return;
            // Do not spawn a bolt beyond cover or past a point-blank target.
            if(level().clip(new net.minecraft.world.level.ClipContext(origin,origin.add(aim),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,
                    CloneTrooper.this)).getType()!=net.minecraft.world.phys.HitResult.Type.MISS)return;
            if(BlasterBolt.fire(CloneTrooper.this,origin,aim)){
                cycle.fired();
                entityData.set(LAST_SHOT,level().getGameTime());
                entityData.set(RELOADING,cycle.reloading());
            }
        }
    }
}
