package com.igorsusq.galacticlightsabers.combat;

import com.igorsusq.galacticlightsabers.entity.TelekineticMass;
import com.igorsusq.galacticlightsabers.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import java.util.ArrayList;
import java.util.Comparator;

/** All excavation is validated and performed on the server. */
final class Telekinesis {
    private static boolean eligible(ServerPlayer p,BlockPos pos,BlockState state){
        ServerLevel l=p.serverLevel();
        if(!l.hasChunkAt(pos)||l.isOutsideBuildHeight(pos)||!l.getWorldBorder().isWithinBounds(pos)||!l.mayInteract(p,pos)
                ||state.isAir()||state.hasBlockEntity()||!state.getFluidState().isEmpty()
                ||!state.isSolidRender(l,pos)||state.getDestroySpeed(l,pos)<.1F||state.getDestroySpeed(l,pos)>8F)return false;
        for(Direction d:Direction.values())
            if(l.hasChunkAt(pos.relative(d))&&l.getBlockState(pos.relative(d)).isAir())return true;
        return false;
    }
    static TelekineticMass begin(ServerPlayer p){
        var l=p.serverLevel();
        if(p.gameMode.getGameModeForPlayer()==GameType.ADVENTURE)return null;
        Vec3 eye=p.getEyePosition();
        BlockHitResult hit=l.clip(new ClipContext(eye,eye.add(p.getLookAngle().scale(TelekinesisRules.REACH)),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
        if(hit.getType()==HitResult.Type.MISS||!l.hasChunkAt(hit.getBlockPos()))return noTarget(p);
        BlockPos anchor=hit.getBlockPos();
        if(!eligible(p,anchor,l.getBlockState(anchor)))return noTarget(p);
        var candidates=new ArrayList<BlockPos>();
        candidates.add(anchor);
        for(int x=-2;x<=2;x++)for(int y=-2;y<=2;y++)for(int z=-2;z<=2;z++){
            if(x*x+y*y+z*z>5)continue;
            BlockPos at=anchor.offset(x,y,z);
            if(at.equals(anchor)||!l.hasChunkAt(at))continue;
            if(eye.distanceToSqr(Vec3.atCenterOf(at))>(TelekinesisRules.REACH+1)*(TelekinesisRules.REACH+1)
                    ||!eligible(p,at,l.getBlockState(at)))continue;
            BlockHitResult visible=l.clip(new ClipContext(eye,Vec3.atCenterOf(at),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
            if(visible.getType()==HitResult.Type.BLOCK&&visible.getBlockPos().equals(at))candidates.add(at);
        }
        candidates.sort(Comparator.comparingDouble((BlockPos at)->at.distSqr(anchor)).thenComparingLong(BlockPos::asLong));
        var mass=ModEntities.TELEKINETIC_MASS.get().create(l);
        if(mass==null)return null;
        var pieces=new ArrayList<TelekineticMass.Piece>();
        for(BlockPos at:candidates){
            if(pieces.size()>=TelekinesisRules.MAX_BLOCKS)break;
            BlockState before=l.getBlockState(at);
            if(!eligible(p,at,before)||ForgeHooks.onBlockBreakEvent(l,p.gameMode.getGameModeForPlayer(),p,at)==-1){
                if(at.equals(anchor))return noTarget(p);
                continue;
            }
            if(l.getBlockState(at)!=before||!l.setBlock(at,Blocks.AIR.defaultBlockState(),3)){
                if(at.equals(anchor))return noTarget(p);
                continue;
            }
            pieces.add(new TelekineticMass.Piece(at,before));
            l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,before),at.getX()+.5,at.getY()+.5,at.getZ()+.5,9,.35,.35,.35,.12);
            if(pieces.size()<=3)l.playSound(null,at,before.getSoundType().getBreakSound(),SoundSource.BLOCKS,.7F,.8F);
        }
        if(pieces.isEmpty())return noTarget(p);
        mass.initialize(p,pieces);
        if(!l.addFreshEntity(mass)){mass.cancel();return null;}
        return mass;
    }
    private static TelekineticMass noTarget(ServerPlayer p){
        p.displayClientMessage(Component.translatable("gui.galacticlightsabers.telekinesis.no_target"),true);
        return null;
    }
    private Telekinesis(){}
}
