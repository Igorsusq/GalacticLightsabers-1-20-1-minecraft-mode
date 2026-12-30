package com.igorsusq.galacticlightsabers.client;
import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import java.util.*;

/** Vanilla light is scalar; a bounded blue surface wash supplies its chromatic component. */
final class ForceLightField {
    private static final RenderType TINT=RenderType.entityTranslucentEmissive(
            new ResourceLocation(GalacticLightsabers.MOD_ID,"textures/effect/blade_bloom.png"));
    private record Face(BlockPos pos,Direction side){}
    private static final Map<Face,Integer> faces=new HashMap<>();
    private static ClientLevel world;
    static void begin(ClientLevel level){world=level;faces.clear();}
    static void segment(ClientLevel level,Long2IntOpenHashMap next,Vec3 start,Vec3 end,int strength){
        if(strength<=0)return;
        int n=LightningStyle.samples(start.distanceTo(end));
        for(int i=0;i<=n;i++){
            Vec3 sample=start.lerp(end,i/(double)n);
            BlockPos pos=BlockPos.containing(sample);
            if(!level.hasChunkAt(pos)||level.isOutsideBuildHeight(pos)||level.getBlockState(pos).getLightBlock(level,pos)>=15)continue;
            next.put(pos.asLong(),Math.max(next.get(pos.asLong()),strength));
            for(Direction d:Direction.values()){
                BlockPos solid=pos.relative(d);
                if(!level.hasChunkAt(solid)||level.isOutsideBuildHeight(solid)||!level.getBlockState(solid).isSolidRender(level,solid))continue;
                Direction side=d.getOpposite();
                Vec3 middle=Vec3.atCenterOf(solid).add(Vec3.atLowerCornerOf(side.getNormal()).scale(.5));
                double dist=sample.distanceTo(middle);
                int opacity=(int)(strength*4.4*Math.max(.12,1-dist/1.65));
                Face face=new Face(solid,side);
                if(faces.size()<320||faces.containsKey(face))faces.merge(face,opacity,Math::max);
            }
        }
    }
    static void draw(ClientLevel level,RenderLevelStageEvent e,MultiBufferSource.BufferSource buffers){
        if(level!=world||faces.isEmpty())return;
        var out=buffers.getBuffer(TINT);var matrix=e.getPoseStack().last();
        Vec3 camera=e.getCamera().getPosition();
        for(var entry:faces.entrySet()){
            Face f=entry.getKey();
            if(!level.hasChunkAt(f.pos)||!level.getBlockState(f.pos).isSolidRender(level,f.pos)
                    ||level.getBlockState(f.pos.relative(f.side)).isSolidRender(level,f.pos.relative(f.side)))continue;
            Vec3 normal=Vec3.atLowerCornerOf(f.side.getNormal());
            Vec3 center=Vec3.atCenterOf(f.pos).add(normal.scale(.503)).subtract(camera);
            if(center.lengthSqr()>4096||center.dot(normal)>0)continue;
            Vec3 u=normal.cross(new Vec3(0,1,0)).normalize();
            if(u.lengthSqr()<.001)u=new Vec3(1,0,0);
            Vec3 v=normal.cross(u).normalize();u=u.scale(.499);v=v.scale(.499);
            int alpha=Math.min(36,entry.getValue());
            vertex(out,matrix,center.subtract(u).subtract(v),normal,0,0,alpha);
            vertex(out,matrix,center.add(u).subtract(v),normal,1,0,alpha);
            vertex(out,matrix,center.add(u).add(v),normal,1,1,alpha);
            vertex(out,matrix,center.subtract(u).add(v),normal,0,1,alpha);
        }
        buffers.endBatch(TINT);
    }
    private static void vertex(VertexConsumer out,com.mojang.blaze3d.vertex.PoseStack.Pose matrix,Vec3 p,Vec3 normal,float u,float v,int alpha){
        int rgb=LightningStyle.COLOR;
        out.vertex(matrix.pose(),(float)p.x,(float)p.y,(float)p.z).color(rgb>>16&255,rgb>>8&255,rgb&255,alpha).uv(u,v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xf000f0)
                .normal(matrix.normal(),(float)normal.x,(float)normal.y,(float)normal.z).endVertex();
    }
}
