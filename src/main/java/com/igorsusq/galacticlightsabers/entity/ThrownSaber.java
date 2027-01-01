package com.igorsusq.galacticlightsabers.entity;

import com.igorsusq.galacticlightsabers.combat.SaberThrow;
import com.igorsusq.galacticlightsabers.combat.SaberThrowRules;
import com.igorsusq.galacticlightsabers.combat.SaberGuard;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import java.util.HashSet;
import java.util.UUID;

/** A real server projectile-like entity with a non-pickup visual stack and swept impacts. */
public final class ThrownSaber extends Entity {
    private static final EntityDataAccessor<ItemStack> STACK=SynchedEntityData.defineId(ThrownSaber.class,EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Boolean> RETURNING=SynchedEntityData.defineId(ThrownSaber.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> AGE=SynchedEntityData.defineId(ThrownSaber.class,EntityDataSerializers.INT);
    private UUID owner;
    private Vec3 direction=Vec3.ZERO;
    private final HashSet<UUID> hit=new HashSet<>();
    private int age,interpolation;
    private double traveled,targetX,targetY,targetZ;
    public ThrownSaber(EntityType<? extends ThrownSaber> type,Level level){super(type,level);setNoGravity(true);}
    @Override protected void defineSynchedData(){
        entityData.define(STACK,ItemStack.EMPTY);entityData.define(RETURNING,false);entityData.define(AGE,0);
    }
    public ItemStack stack(){return entityData.get(STACK);}
    public boolean returning(){return entityData.get(RETURNING);}
    public float visualAge(float partial){return entityData.get(AGE)+partial;}
    public void initialize(LivingEntity p,ItemStack visual){
        owner=p.getUUID();direction=p.getLookAngle().normalize();
        visual.removeTagKey(LightsaberItem.THROWN_TAG);
        entityData.set(STACK,visual);
        setPos(hand(p));setYRot(p.getYRot());setXRot(p.getXRot());
        if(visual.getItem() instanceof LightsaberItem item)
            level().playSound(null,p.blockPosition(),item.sounds().swing().get(),SoundSource.PLAYERS,.85F,.78F);
    }
    private static Vec3 hand(LivingEntity p){
        Vec3 look=p.getLookAngle(),right=new Vec3(-look.z,0,look.x).normalize();
        return p.getEyePosition().add(look.scale(.38)).add(0,-.28,0)
                .add(right.scale(p.getMainArm()==net.minecraft.world.entity.HumanoidArm.RIGHT?.22:-.22));
    }
    public void recall(){
        if(!level().isClientSide&&!returning()){
            entityData.set(RETURNING,true);
            hit.clear(); // at most one hit per entity per leg of the flight
        }
    }
    private LivingEntity caster(){
        return level() instanceof ServerLevel l&&owner!=null&&l.getEntity(owner) instanceof LivingEntity p?p:null;
    }
    private boolean clear(Vec3 a,Vec3 b){
        return level().hasChunkAt(BlockPos.containing(b))&&level().getWorldBorder().isWithinBounds(BlockPos.containing(b))
                &&level().clip(new ClipContext(a,b,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,this)).getType()==HitResult.Type.MISS;
    }
    private boolean target(LivingEntity p,LivingEntity t){
        if(t==p||!t.isAlive()||!t.isPickable()||t.isSpectator()||p.isAlliedTo(t)||hit.contains(t.getUUID()))return false;
        if(p instanceof FactionCombatant)return FactionCombatant.enemy(p,t);
        return !(t instanceof Player other)||p instanceof ServerPlayer player&&!other.isCreative()&&player.serverLevel().getServer().isPvpAllowed()&&player.canHarmPlayer(other);
    }
    private void impacts(LivingEntity p,Vec3 a,Vec3 b){
        int blades=LightsaberItem.activeBladeCount(stack());
        if(blades==0)return;
        double radius=SaberThrowRules.impactRadius(blades);
        AABB volume=new AABB(a,b).inflate(radius);
        for(var t:level().getEntitiesOfClass(LivingEntity.class,volume,e->target(p,e))){
            Vec3 centre=t.getBoundingBox().getCenter();
            if(!clear(b,centre))continue;
            hit.add(t.getUUID());
            float damage=SaberThrowRules.damage(blades,returning());
            damage=SaberGuard.thrownImpact(t,p,damage,b);
            if(damage>0&&t.hurt(level().damageSources().thrown(this,p),damage)){
                if(stack().getItem() instanceof LightsaberItem item)
                    level().playSound(null,t.blockPosition(),item.sounds().hit().get(),SoundSource.PLAYERS,.75F,1F);
                if(level() instanceof ServerLevel l)l.sendParticles(ParticleTypes.ELECTRIC_SPARK,centre.x,centre.y,centre.z,6,.1,.15,.1,.05);
            }
        }
    }
    @Override public void tick(){
        super.tick();
        if(level().isClientSide){
            if(interpolation>0){setPos(getX()+(targetX-getX())/interpolation,getY()+(targetY-getY())/interpolation,getZ()+(targetZ-getZ())/interpolation);interpolation--;}
            return;
        }
        LivingEntity p=caster();
        if(p==null){discard();return;}
        if(!SaberThrow.valid(p,this)||++age>=SaberThrowRules.MAX_TICKS){SaberThrow.finish(p,this);discard();return;}
        entityData.set(AGE,age);
        Vec3 toHand=hand(p).subtract(position());
        if(returning()&&toHand.length()<=SaberThrowRules.CATCH_RADIUS){SaberThrow.finish(p,this);return;}
        Vec3 move=returning()?toHand.normalize().scale(Math.min(SaberThrowRules.RETURN_SPEED,toHand.length()))
                :direction.scale(SaberThrowRules.SPEED);
        setYRot((float)Math.toDegrees(Math.atan2(-move.x,move.z)));
        setXRot((float)-Math.toDegrees(Math.atan2(move.y,Math.hypot(move.x,move.z))));
        int steps=SaberThrowRules.steps(move.length());
        Vec3 step=move.scale(1.0/steps);
        for(int i=0;i<steps;i++){
            Vec3 at=position(),next=at.add(step);
            if(!clear(at,next)){
                if(returning()){SaberThrow.finish(p,this);return;}
                recall();break;
            }
            setPos(next);impacts(p,at,next);
            if(!returning())traveled+=step.length();
        }
        if(!returning()&&SaberThrowRules.returnNow(age,traveled,false))recall();
        if(age%2==0&&p instanceof ServerPlayer player)ModNetwork.arc(player,position(),age,3);
        if(age%5==0&&stack().getItem() instanceof LightsaberItem item)
            level().playSound(null,blockPosition(),item.sounds().turn().get(),SoundSource.PLAYERS,.37F,1.3F);
    }
    @Override public void lerpTo(double x,double y,double z,float yaw,float pitch,int steps,boolean teleport){
        targetX=x;targetY=y;targetZ=z;interpolation=Math.max(1,Math.min(3,steps));setYRot(yaw);setXRot(pitch);
    }
    @Override protected void addAdditionalSaveData(CompoundTag tag){}
    @Override protected void readAdditionalSaveData(CompoundTag tag){}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
}
