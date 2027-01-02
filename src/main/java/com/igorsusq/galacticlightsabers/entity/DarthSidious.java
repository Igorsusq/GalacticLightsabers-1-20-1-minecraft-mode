package com.igorsusq.galacticlightsabers.entity;

import com.igorsusq.galacticlightsabers.combat.CombatForm;
import com.igorsusq.galacticlightsabers.combat.ForceSelection;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.igorsusq.galacticlightsabers.registry.ModItems;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;
import net.minecraft.network.syncher.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Darth Sidious: Force-first ranged Sith who falls back to Vaapad when forced into melee. */
public final class DarthSidious extends PathfinderMob implements FactionCombatant, GeoEntity {
    private static final RawAnimation GEO_IDLE=RawAnimation.begin().thenLoop("animation.sidious.idle");
    private static final RawAnimation GEO_WALK=RawAnimation.begin().thenLoop("animation.sidious.walk");
    private static final RawAnimation GEO_GUARD=RawAnimation.begin().thenLoop("animation.sidious.guard");
    private static final RawAnimation GEO_ATTACK=RawAnimation.begin().thenPlay("animation.sidious.attack");
    private static final RawAnimation GEO_PUSH=RawAnimation.begin().thenPlay("animation.sidious.push");
    private final AnimatableInstanceCache geoCache=GeckoLibUtil.createInstanceCache(this);
    private static final EntityDataAccessor<Integer> STRIKE=SynchedEntityData.defineId(DarthSidious.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FORM=SynchedEntityData.defineId(DarthSidious.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STAMINA=SynchedEntityData.defineId(DarthSidious.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> PUSH=SynchedEntityData.defineId(DarthSidious.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DRAWN=SynchedEntityData.defineId(DarthSidious.class,EntityDataSerializers.BOOLEAN);
    private final FactionDuel duel=new FactionDuel();
    private static final EntityDataAccessor<Long> STRIKE_START=SynchedEntityData.defineId(DarthSidious.class,EntityDataSerializers.LONG);
    public int strikeAge(){return strike()==0?Integer.MAX_VALUE:(int)Math.max(0,Math.min(Integer.MAX_VALUE,level().getGameTime()-entityData.get(STRIKE_START)));}
    public boolean saberDrawn(){return entityData.get(DRAWN);}
    public void setSaberDrawn(boolean value){entityData.set(DRAWN,value);}
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "gl_locomotion", 4, state ->
                state.setAndContinue(state.isMoving()?GEO_WALK:GEO_IDLE)));
        controllers.add(new AnimationController<>(this, "gl_combat", 1, state -> {
            if (pushing()) return state.setAndContinue(GEO_PUSH);
            if (isUsingItem()) return state.setAndContinue(GEO_GUARD);
            if (strike()!=0) return state.setAndContinue(GEO_ATTACK);
            return PlayState.STOP;
        }));
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return geoCache;}

    public DarthSidious(EntityType<? extends DarthSidious> type,Level level){
        super(type,level);setPersistenceRequired();setCustomNameVisible(true);
        var sword=new ItemStack(ModItems.RED_LIGHTSABER.get());
        LightsaberItem.setActive(sword,false,level.getGameTime());
        setItemSlot(EquipmentSlot.MAINHAND,sword);setDropChance(EquipmentSlot.MAINHAND,-1);
    }
    public static AttributeSupplier.Builder attributes(){return Mob.createMobAttributes().add(Attributes.MAX_HEALTH,180)
        .add(Attributes.MOVEMENT_SPEED,.29).add(Attributes.FOLLOW_RANGE,32).add(Attributes.ATTACK_DAMAGE,8)
        .add(Attributes.KNOCKBACK_RESISTANCE,.45);}
    @Override public HumanoidArm getMainArm(){return HumanoidArm.RIGHT;}
    @Override protected void registerGoals(){goalSelector.addGoal(0,new FloatGoal(this));goalSelector.addGoal(2,new LookAtPlayerGoal(this,Player.class,10));}
    @Override protected void defineSynchedData(){
        super.defineSynchedData();entityData.define(DRAWN,false);entityData.define(STRIKE,0);entityData.define(STRIKE_START,0L);entityData.define(FORM,CombatForm.VAAPAD.ordinal());
        entityData.define(STAMINA,100);entityData.define(PUSH,false);
    }
    public int faction(){return ForceSelection.SITH;}
    public CombatForm combatForm(){return CombatForm.safe(entityData.get(FORM));}
    public void setCombatForm(CombatForm f){entityData.set(FORM,f.ordinal());}
    public int attackEvent(){return entityData.get(STRIKE);}
    public int strike(){return attackEvent()&15;}
    public void signalCut(int cut){
        if(cut>0)LightsaberItem.swingSound(this,getMainHandItem());
        if(cut>0)entityData.set(STRIKE_START,level().getGameTime());entityData.set(STRIKE,((attackEvent()+16)&~15)|cut);}
    public int stamina(){return entityData.get(STAMINA);}
    public void syncStamina(int n){entityData.set(STAMINA,n);}
    public boolean pushing(){return entityData.get(PUSH);}
    public void setPushing(boolean value){entityData.set(PUSH,value);}
    public void parry(){duel.parry();}
    public void stagger(){duel.stagger();signalCut(0);setPushing(false);stopUsingItem();}
    @Override protected void customServerAiStep(){
        super.customServerAiStep();
        if(com.igorsusq.galacticlightsabers.combat.BladeBind.active(this)){getNavigation().stop();return;}
        var target=duel.enemy(this);
        if(target==null)duel.idle(this,this);else duel.tick(this,this,target);
    }
}