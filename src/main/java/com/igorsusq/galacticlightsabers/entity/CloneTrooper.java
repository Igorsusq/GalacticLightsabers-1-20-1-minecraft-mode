package com.igorsusq.galacticlightsabers.entity;
import com.igorsusq.galacticlightsabers.registry.ModItems;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class CloneTrooper extends PathfinderMob {
    private int shootDelay,burst;
    public CloneTrooper(EntityType<? extends CloneTrooper> type,Level level){
        super(type,level);setPersistenceRequired();
        setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(ModItems.BLASTER.get()));
        setDropChance(EquipmentSlot.MAINHAND,0);
    }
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
    @Override public void aiStep(){
        super.aiStep();if(level().isClientSide||!isAlive())return;
        if(getTarget()!=null&&(!FactionCombatant.enemy(this,getTarget())||distanceToSqr(getTarget())>36*36))setTarget(null);
        if(getTarget()==null&&tickCount%10==0){
            var list=level().getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(28),
                t->FactionCombatant.enemy(this,t)&&hasLineOfSight(t));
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
            setAggressive(true);getLookControl().setLookAt(target,30,30);
            double distance=distanceTo(target);
            boolean visible=hasLineOfSight(target);
            if(tickCount%5==0){
                if(distance<6){
                    Vec3 away=position().subtract(target.position()).multiply(1,0,1).normalize();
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
                    swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    burst++;shootDelay=burst>=3?28:6;if(burst>=3)burst=0;
                }
            }
        }
    }
}
