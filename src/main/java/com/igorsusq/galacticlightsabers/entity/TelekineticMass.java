package com.igorsusq.galacticlightsabers.entity;

import com.igorsusq.galacticlightsabers.combat.ForcePower;
import com.igorsusq.galacticlightsabers.combat.TelekinesisRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One server-owned cluster, with actual block states, coherent flight and a single impact. */
public final class TelekineticMass extends Entity {
    private static final EntityDataAccessor<CompoundTag> MATERIALS=SynchedEntityData.defineId(TelekineticMass.class,EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Boolean> HELD=SynchedEntityData.defineId(TelekineticMass.class,EntityDataSerializers.BOOLEAN);
    private UUID owner;
    private int flight;
    private boolean creative;
    private int interpolation;
    private double targetX,targetY,targetZ;
    public record Piece(BlockPos origin,BlockState state){}
    public TelekineticMass(EntityType<? extends TelekineticMass> type,Level level){
        super(type,level);
        setNoGravity(true);
    }
    @Override protected void defineSynchedData(){
        entityData.define(MATERIALS,new CompoundTag());
        entityData.define(HELD,true);
    }
    public boolean held(){return entityData.get(HELD);}
    public float visualAge(float partial){
        CompoundTag tag=entityData.get(MATERIALS);
        return (float)Math.max(0,level().getGameTime()-tag.getLong("Start"))+partial;
    }
    public List<Piece> pieces(){
        CompoundTag tag=entityData.get(MATERIALS);
        int[] ids=tag.getIntArray("States");
        long[] origins=tag.getLongArray("Origins");
        var result=new ArrayList<Piece>(Math.min(ids.length,TelekinesisRules.MAX_BLOCKS));
        for(int i=0;i<Math.min(TelekinesisRules.MAX_BLOCKS,Math.min(ids.length,origins.length));i++){
            BlockState s=Block.stateById(ids[i]);
            if(!s.isAir())result.add(new Piece(BlockPos.of(origins[i]),s));
        }
        return result;
    }
    public void initialize(ServerPlayer p,List<Piece> pieces){
        owner=p.getUUID();
        creative=p.isCreative();
        var tag=new CompoundTag();
        tag.putLong("Start",level().getGameTime());
        tag.putIntArray("States",pieces.stream().mapToInt(b->Block.getId(b.state())).toArray());
        tag.putLongArray("Origins",pieces.stream().mapToLong(b->b.origin().asLong()).toArray());
        entityData.set(MATERIALS,tag);
        entityData.set(HELD,true);
        Vec3 start=holdingPoint(p);
        setPos(start.x,start.y,start.z);
    }
    private ServerPlayer caster(){
        if(!(level() instanceof ServerLevel l)||owner==null)return null;
        return l.getPlayerByUUID(owner) instanceof ServerPlayer p?p:null;
    }
    private AABB volume(Vec3 at){
        double r=TelekinesisRules.RADIUS;
        return new AABB(at.x-r,at.y-r,at.z-r,at.x+r,at.y+r,at.z+r);
    }
    private boolean clear(Vec3 at){
        AABB box=volume(at);
        if(!level().getWorldBorder().isWithinBounds(box))return false;
        if(!level().hasChunkAt(BlockPos.containing(box.minX,box.minY,box.minZ))
                ||!level().hasChunkAt(BlockPos.containing(box.maxX,box.maxY,box.maxZ))
                ||!level().hasChunkAt(BlockPos.containing(box.minX,box.minY,box.maxZ))
                ||!level().hasChunkAt(BlockPos.containing(box.maxX,box.maxY,box.minZ)))return false;
        return !level().getBlockCollisions(this,box).iterator().hasNext();
    }
    private Vec3 holdingPoint(ServerPlayer p){
        Vec3 eye=p.getEyePosition(),look=p.getLookAngle();
        var hit=level().clip(new ClipContext(eye,eye.add(look.scale(3.7)),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
        double dist=hit.getType()==HitResult.Type.MISS?3.7:Math.max(1.3,eye.distanceTo(hit.getLocation())-1);
        for(double d=dist;d>=1.15;d-=.25){
            Vec3 at=eye.add(look.scale(d)).add(0,1.05+.09*Math.sin(tickCount*.22),0);
            if(clear(at))return at;
        }
        for(double d=1.1;d<=2.6;d+=.3){
            Vec3 at=eye.add(0,d,0).add(look.scale(.4));
            if(clear(at))return at;
        }
        for(double d=dist;d>=1.15;d-=.25){
            Vec3 at=eye.add(look.scale(d)).add(0,.27,0);
            if(clear(at))return at;
        }
        return eye.add(look.scale(1.35));
    }
    public void launch(ServerPlayer p){
        if(!held()||isRemoved()||!p.getUUID().equals(owner))return;
        entityData.set(HELD,false);
        setDeltaMovement(p.getLookAngle().normalize().scale(TelekinesisRules.SPEED));
        hasImpulse=true;
        level().playSound(null,getX(),getY(),getZ(),SoundEvents.PLAYER_ATTACK_SWEEP,SoundSource.PLAYERS,1.1F,.66F);
    }
    public void cancel(){
        if(isRemoved()||!held()||!(level() instanceof ServerLevel l))return;
        for(var piece:pieces()){
            BlockPos pos=piece.origin();
            if(l.hasChunkAt(pos)&&l.getBlockState(pos).isAir()&&l.getWorldBorder().isWithinBounds(pos)
                    &&l.getEntitiesOfClass(LivingEntity.class,new AABB(pos)).isEmpty()
                    &&l.setBlock(pos,piece.state(),3))continue;
            if(!creative)Block.dropResources(piece.state(),l,blockPosition(),null,caster(),ItemStack.EMPTY);
        }
        discard();
    }
    private boolean target(ServerPlayer p,LivingEntity t){
        if(t==p||!t.isAlive()||t.isSpectator()||p.isAlliedTo(t))return false;
        return !(t instanceof Player other)||!other.isCreative()&&p.serverLevel().getServer().isPvpAllowed()&&p.canHarmPlayer(other);
    }
    private void impact(ServerPlayer p,LivingEntity target){
        if(isRemoved()||!(level() instanceof ServerLevel l))return;
        List<Piece> materials=pieces();
        if(target!=null&&target.hurt(l.damageSources().thrown(this,p),TelekinesisRules.damage(materials.size()))){
            Vec3 v=getDeltaMovement();
            target.knockback(.8,-v.x,-v.z);
            target.hurtMarked=true;
        }
        for(var piece:materials){
            var s=piece.state();
            l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,s),getX(),getY(),getZ(),10,.48,.48,.48,.19);
            if(!creative)Block.dropResources(s,l,blockPosition(),null,p,ItemStack.EMPTY);
        }
        if(!materials.isEmpty())l.playSound(null,getX(),getY(),getZ(),materials.get(0).state().getSoundType().getBreakSound(),SoundSource.BLOCKS,1.2F,.65F);
        discard();
    }
    @Override public void tick(){
        super.tick();
        if(level().isClientSide){
            if(interpolation>0){
                setPos(getX()+(targetX-getX())/interpolation,getY()+(targetY-getY())/interpolation,getZ()+(targetZ-getZ())/interpolation);
                interpolation--;
            }
            return;
        }
        ServerPlayer p=caster();
        if(held()){
            if(p==null||!p.isAlive()||!ForcePower.holding(p,this)){cancel();return;}
            Vec3 next=holdingPoint(p);
            Vec3 step=next.subtract(position()).scale(.46);
            if(step.length()>1.4)step=step.normalize().scale(1.4);
            Vec3 at=position().add(step);
            if(clear(at)||!clear(position()))setPos(at.x,at.y,at.z);
            return;
        }
        if(p==null||!p.isAlive()){impact(p,null);return;}
        if(++flight>TelekinesisRules.MAX_FLIGHT){impact(p,null);return;}
        Vec3 v=getDeltaMovement();
        int steps=TelekinesisRules.steps(v.length());
        Vec3 step=v.scale(1.0/steps);
        for(int i=0;i<steps;i++){
            Vec3 next=position().add(step);
            if(!clear(next)){impact(p,null);return;}
            var hits=level().getEntitiesOfClass(LivingEntity.class,volume(next),e->target(p,e));
            if(!hits.isEmpty()){
                hits.sort(java.util.Comparator.comparingDouble(e->e.distanceToSqr(next)));
                setPos(next.x,next.y,next.z);
                impact(p,hits.get(0));return;
            }
            setPos(next.x,next.y,next.z);
        }
        if(flight%2==0&&level() instanceof ServerLevel l){
            var materials=pieces();
            if(!materials.isEmpty())l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,materials.get(0).state()),getX(),getY(),getZ(),2,.24,.24,.24,.04);
        }
    }
    @Override public void lerpTo(double x,double y,double z,float yaw,float pitch,int steps,boolean teleport){
        targetX=x;targetY=y;targetZ=z;interpolation=Math.max(1,Math.min(3,steps));
    }
    @Override protected void addAdditionalSaveData(CompoundTag tag){
        tag.put("Materials",entityData.get(MATERIALS));
        tag.putBoolean("Held",held());tag.putInt("Flight",flight);tag.putBoolean("Creative",creative);
        if(owner!=null)tag.putUUID("Owner",owner);
    }
    @Override protected void readAdditionalSaveData(CompoundTag tag){
        entityData.set(MATERIALS,tag.getCompound("Materials"));
        entityData.set(HELD,tag.getBoolean("Held"));flight=tag.getInt("Flight");creative=tag.getBoolean("Creative");
        owner=tag.hasUUID("Owner")?tag.getUUID("Owner"):null;
    }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
    @Override public boolean isPickable(){return false;}
}
