package com.igorsusq.galacticlightsabers.entity;

import com.igorsusq.galacticlightsabers.combat.SaberGuard;
import com.igorsusq.galacticlightsabers.combat.ForcePower;
import com.igorsusq.galacticlightsabers.combat.CombatForm;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.igorsusq.galacticlightsabers.registry.ModItems;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class PloKoon extends PathfinderMob implements FactionCombatant, software.bernie.geckolib.animatable.GeoEntity {
    private static final EntityDataAccessor<Boolean> DRAWN=SynchedEntityData.defineId(PloKoon.class,EntityDataSerializers.BOOLEAN);
    private final FactionDuel duel=new FactionDuel();
    private final software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache geoCache =
            software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);
    @Override public software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache(){return geoCache;}
    @Override public void registerControllers(software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar controllers){
        PloAnimation.register(this,controllers);
    }
    private static final EntityDataAccessor<Long> STRIKE_START=SynchedEntityData.defineId(PloKoon.class,EntityDataSerializers.LONG);
    public int strikeAge(){return strike()==0?Integer.MAX_VALUE:(int)Math.max(0,Math.min(Integer.MAX_VALUE,level().getGameTime()-entityData.get(STRIKE_START)));}
    public boolean saberDrawn(){return entityData.get(DRAWN);}
    public void setSaberDrawn(boolean value){entityData.set(DRAWN,value);}
    public int faction(){return com.igorsusq.galacticlightsabers.combat.ForceSelection.JEDI;}
    public void setCombatForm(CombatForm form){entityData.set(FORM,form.ordinal());}
    public void setPushing(boolean value){entityData.set(PUSH,value);}
    private static final EntityDataAccessor<Integer> STRIKE =
            SynchedEntityData.defineId(PloKoon.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FORM =
            SynchedEntityData.defineId(PloKoon.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STAMINA =
            SynchedEntityData.defineId(PloKoon.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STUDENT =
            SynchedEntityData.defineId(PloKoon.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> PUSH =
            SynchedEntityData.defineId(PloKoon.class,EntityDataSerializers.BOOLEAN);
    private ServerPlayer student;
    public int stamina(){return entityData.get(STAMINA);}
    public void syncStamina(int value){entityData.set(STAMINA,value);}
    public int studentId(){return entityData.get(STUDENT);}
    public boolean pushing(){return entityData.get(PUSH);}

    private TrainingPlan plan;
    private int elapsed, lastApproach, igniteAfter;
    private boolean ignited;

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

    public PloKoon(EntityType<? extends PloKoon> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setCustomNameVisible(true);
        var sword = new ItemStack(ModItems.BLUE_LIGHTSABER.get());
        LightsaberItem.setActive(sword, false, level.getGameTime());
        setItemSlot(EquipmentSlot.MAINHAND, sword);
        setDropChance(EquipmentSlot.MAINHAND, -1);
    }
    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 100)
                .add(Attributes.MOVEMENT_SPEED, .28).add(Attributes.FOLLOW_RANGE, 20)
                .add(Attributes.ATTACK_DAMAGE, 1);
    }
    @Override public net.minecraft.world.entity.HumanoidArm getMainArm() {
        return net.minecraft.world.entity.HumanoidArm.RIGHT;
    }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 7));
    }
    @Override protected void defineSynchedData() {
        super.defineSynchedData();entityData.define(DRAWN,false);
        entityData.define(STRIKE, 0);entityData.define(STRIKE_START,0L);
        entityData.define(STAMINA,100);
        entityData.define(STUDENT,-1);
        entityData.define(PUSH,false);
        entityData.define(FORM, CombatForm.SHIEN.ordinal());
    }
    /** Low four bits encode cut 1..12 or 0 for cancellation; upper bits identify a new event. */
    public int attackEvent() { return entityData.get(STRIKE); }
    public int strike() { return attackEvent() & 15; }
    public CombatForm combatForm() { return CombatForm.safe(entityData.get(FORM)); }
    public void signalCut(int cut) {
        if(cut>0)entityData.set(STRIKE_START,level().getGameTime());
        entityData.set(STRIKE, ((attackEvent() + 16) & ~15) | cut);
    }
    public boolean trainingWith(Player player) { return student == player; }
    public void parry() { duel.parry(); if (plan != null) plan.parry(elapsed); }
    public void stagger() { duel.stagger(); signalCut(0); entityData.set(PUSH,false); if (plan != null) { plan.stagger(elapsed); signalCut(0); } stopUsingItem(); }
    private static void message(Player player, String key) {
        player.displayClientMessage(Component.translatable("training.galacticlightsabers."+key), true);
    }
    private ItemStack saberStack() { return getMainHandItem(); }
    private void ignite() {
        if (ignited || !(saberStack().getItem() instanceof LightsaberItem saber)) return;
        LightsaberItem.setActive(saberStack(), true, level().getGameTime());
        if(getOffhandItem().getItem() instanceof LightsaberItem)LightsaberItem.setActive(getOffhandItem(),true,level().getGameTime());
        level().playSound(null, blockPosition(), saber.sounds().ignite().get(), SoundSource.PLAYERS, .8F, 1F);
        ignited = true;
    }
    private void retract() {
        if (!(saberStack().getItem() instanceof LightsaberItem saber)) { ignited=false; return; }
        boolean wasActive=LightsaberItem.isActive(saberStack());
        if (wasActive) {
            LightsaberItem.setActive(saberStack(), false, level().getGameTime());
            level().playSound(null, blockPosition(), saber.sounds().retract().get(), SoundSource.PLAYERS, .8F, 1F);
        }
        if(getOffhandItem().getItem() instanceof LightsaberItem)LightsaberItem.setActive(getOffhandItem(),false,level().getGameTime());
        ignited=false;
    }
    @Override protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty())
            return super.mobInteract(player, hand);
        if (player instanceof ServerPlayer server && !player.isSpectator()) {
            if(duel.engaged()||FactionCombatant.enemy(this,player))message(player,"busy");
            else if (student == player) finish();
            else if (student != null) message(player, "busy");
            else if (player.getHealth() <= 4) message(player, "low");
            else {
                student=server;
                entityData.set(STUDENT,server.getId());
                SaberGuard.resetStamina(this);
                CombatForm form = CombatForm.fromName(server.getPersistentData().getString(CombatForm.TAG));
                if(form==CombatForm.JAR_KAI){setItemSlot(EquipmentSlot.OFFHAND,saberStack().copy());setDropChance(EquipmentSlot.OFFHAND,-1);}
                else setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);
                entityData.set(FORM, form.ordinal());
                signalCut(0);
                plan=new TrainingPlan(form);
                elapsed=0; lastApproach=-10; igniteAfter=10+random.nextInt(41); ignited=false;
                retract();
                setHealth(getMaxHealth()); message(player,"start");
                player.sendSystemMessage(Component.translatable("training.galacticlightsabers.form",
                        form.roman(), form.title()));
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
    public void finish() {
        if (student != null && !student.isRemoved()) message(student,"stop");
        retract();
        setSaberDrawn(false);
        setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);
        signalCut(0);
        entityData.set(PUSH,false);
        entityData.set(STUDENT,-1);
        SaberGuard.resetStamina(this);
        student=null; plan=null; stopUsingItem(); getNavigation().stop(); setAggressive(false);
        igniteAfter=0;
        if (isAlive()) setHealth(getMaxHealth());
    }
    private boolean threatened() {
        return !level().getEntitiesOfClass(AbstractArrow.class,getBoundingBox().inflate(7),arrow ->
                arrow.getOwner()==student && arrow.getDeltaMovement().dot(position().subtract(arrow.position()))>.2
                        && hasLineOfSight(arrow)).isEmpty();
    }
    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        if(com.igorsusq.galacticlightsabers.combat.BladeBind.active(this)){getNavigation().stop();return;}
        
        var enemy=duel.enemy(this);
        if(enemy!=null){if(student!=null)finish();duel.tick(this,this,enemy);return;}
        if(duel.engaged()){duel.idle(this,this);return;}
        if(student==null) {
            // A saved entity may be loaded after an interrupted session.
            if (LightsaberItem.isActive(saberStack())) retract();
            return;
        }
        if(student.isRemoved()||student.level()!=level()||!student.isAlive()||student.isSpectator()
                ||student.getHealth()<=4||distanceToSqr(student)>=256||++elapsed>3600){finish();return;}
        getLookControl().setLookAt(student,35,35); lookAt(student,35,35); setYBodyRot(getYRot());
        if(elapsed>=igniteAfter-9)setSaberDrawn(true);
        if(elapsed<igniteAfter)return;
        if(!ignited)ignite();
        if (LightsaberItem.getBladeProgress(saberStack(), level().getGameTime(), 0) < 1F) return;
        boolean visible=hasLineOfSight(student);
        var action=plan.decide(elapsed,distanceTo(student),visible,student.getAttackStrengthScale(0)>.84F,
                SaberGuard.raised(student),elapsed%2==0&&threatened(),random.nextFloat(),
                ForcePower.lightningThreat(student,this),stamina(),SaberGuard.raised(this),getOffhandItem().isEmpty());
        entityData.set(PUSH,plan.pushing());
        if(action!=TrainingPlan.Action.GUARD&&isUsingItem())stopUsingItem();
        if(action!=TrainingPlan.Action.APPROACH)getNavigation().stop();
        switch(action){
            case APPROACH->{if(elapsed-lastApproach>=5||getNavigation().isDone()){getNavigation().moveTo(student,1.08);lastApproach=elapsed;}}
            case RETREAT->getMoveControl().strafe(-.65F,.25F);
            case SIDESTEP->getMoveControl().strafe(0,(elapsed/30)%2==0?.42F:-.42F);
            case GUARD->{if(!isUsingItem())startUsingItem(InteractionHand.MAIN_HAND);}
            case WINDUP->{signalCut(plan.cut());swing(InteractionHand.MAIN_HAND);}
            case HIT->{
                if(!SaberGuard.facing(this,student))break;
                var target=student;
                if(target.hurt(damageSources().mobAttack(this),Math.min(4F,target.getHealth()-2F))){
                    var saber=(LightsaberItem)ModItems.BLUE_LIGHTSABER.get();
                    level().playSound(null,target.blockPosition(),saber.sounds().hit().get(),SoundSource.PLAYERS,.48F,1);
                    if(target.getHealth()<=4&&student!=null)finish();
                }
            }
            case PUSH_START->{signalCut(0);}
            case PUSH_HIT->ForcePower.trainerPush(this,student);
            case PUSH_HOLD, WAIT->{}
        }
    }
}

