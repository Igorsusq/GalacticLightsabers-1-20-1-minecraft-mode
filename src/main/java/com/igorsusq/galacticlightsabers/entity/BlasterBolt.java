package com.igorsusq.galacticlightsabers.entity;

import com.igorsusq.galacticlightsabers.combat.SaberGuard;
import com.igorsusq.galacticlightsabers.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.network.NetworkHooks;
import net.minecraft.nbt.CompoundTag;

public final class BlasterBolt extends ThrowableProjectile {
    public static final float SPEED=2.2F;
    private int rebounds;
    public BlasterBolt(EntityType<? extends BlasterBolt> type, Level level){super(type,level);setNoGravity(true);}
    @Override protected void defineSynchedData(){}
    @Override protected float getGravity(){return 0;}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
    public static boolean fire(LivingEntity shooter, Vec3 origin, Vec3 direction){
        if(!(shooter.level() instanceof ServerLevel level)||direction.lengthSqr()<1e-8)return false;
        BlasterBolt bolt=new BlasterBolt(ModEntities.BLASTER_BOLT.get(),level);
        bolt.setOwner(shooter);bolt.setPos(origin.x,origin.y,origin.z);
        bolt.shoot(direction.x,direction.y,direction.z,SPEED,.25F);
        boolean added=level.addFreshEntity(bolt);
        if(added)level.playSound(null,shooter.blockPosition(),net.minecraft.sounds.SoundEvents.FIREWORK_ROCKET_BLAST,net.minecraft.sounds.SoundSource.PLAYERS,.65F,1.8F);
        return added;
    }
    @Override public void tick(){
        super.tick();
        if(!level().isClientSide&&tickCount>55)discard();
        if(level().isClientSide){
            Vec3 v=getDeltaMovement().normalize();
            for(int i=0;i<5;i++){Vec3 p=position().subtract(v.scale(i*.13));level().addParticle(ParticleTypes.END_ROD,p.x,p.y,p.z,0,0,0);}
        }
    }
    @Override protected boolean canHitEntity(Entity target){
        if(!super.canHitEntity(target)||!(target instanceof LivingEntity living)||target==getOwner())return false;
        if(living instanceof Player p&&(p.isSpectator()||p.isCreative()))return false;
        if(getOwner() instanceof LivingEntity owner){
            int a=FactionCombatant.factionOf(owner),b=FactionCombatant.factionOf(living);
            if(a!=0&&a==b)return false;
            if(owner instanceof Player p&&living instanceof Player q&&!p.canHarmPlayer(q))return false;
        }
        return true;
    }
    public boolean reflect(LivingEntity defender, boolean force){
        if(!(level() instanceof ServerLevel level)||isRemoved()||getOwner()==defender||rebounds>=4)return false;
        Vec3 origin=position();
        Vec3 aim=getOwner() instanceof LivingEntity old&&old.isAlive()?old.getEyePosition().subtract(origin):getDeltaMovement().scale(-1);
        if(!com.igorsusq.galacticlightsabers.combat.TechniqueRules.aimedReflection(defender.getRandom().nextFloat())){
            // Deliberate angular miss, independent of the selected target's distance.
            aim=aim.normalize().yRot((defender.getRandom().nextBoolean()?1:-1)*1.12F).add(0,.15,0);
        }
        if(aim.lengthSqr()<1e-8)aim=defender.getLookAngle();
        aim=aim.normalize();
        BlasterBolt next=new BlasterBolt(ModEntities.BLASTER_BOLT.get(),level);
        next.setOwner(defender);next.rebounds=rebounds+1;
        Vec3 start=origin.add(aim.scale(.38));next.setPos(start.x,start.y,start.z);
        next.shoot(aim.x,aim.y,aim.z,SPEED,0);
        if(!level.addFreshEntity(next))return false;
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,origin.x,origin.y,origin.z,12,.12,.12,.12,.08);
        discard();return true;
    }
    @Override protected void onHitEntity(EntityHitResult hit){
        if(!(level() instanceof ServerLevel level)||isRemoved())return;
        setPos(hit.getLocation().x,hit.getLocation().y,hit.getLocation().z);
        if(hit.getEntity() instanceof LivingEntity target){
            if(SaberGuard.reflectBolt(target,this))return;
            target.hurt(damageSources().thrown(this,getOwner()),5F);
        }
        impact(level,hit.getLocation());
    }
    @Override protected void onHitBlock(BlockHitResult hit){
        if(level() instanceof ServerLevel level)impact(level,hit.getLocation());
    }
    private void impact(ServerLevel level,Vec3 p){level.sendParticles(ParticleTypes.ELECTRIC_SPARK,p.x,p.y,p.z,8,.08,.08,.08,.06);discard();}
    @Override protected void addAdditionalSaveData(CompoundTag tag){super.addAdditionalSaveData(tag);tag.putInt("Rebounds",rebounds);}
    @Override protected void readAdditionalSaveData(CompoundTag tag){super.readAdditionalSaveData(tag);rebounds=tag.getInt("Rebounds");}
}
