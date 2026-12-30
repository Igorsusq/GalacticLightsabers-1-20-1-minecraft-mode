package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.HashMap;
import java.util.Map;

/** Bounded chromatic surface lighting for the trainer; shaderpack hand lights are local-only. */
@Mod.EventBusSubscriber(modid=GalacticLightsabers.MOD_ID,value=Dist.CLIENT)
public final class TrainerBladeLight {
    private static final RenderType TINT=RenderType.entityTranslucentEmissive(
            new ResourceLocation(GalacticLightsabers.MOD_ID,"textures/effect/blade_bloom.png"));
    private record Face(BlockPos pos,Direction side){}
    private record Shade(int rgb,int alpha){}
    private static final Map<Face,Shade> faces=new HashMap<>();
    private static ClientLevel world;
    private TrainerBladeLight(){}
    static void begin(ClientLevel level){world=level;faces.clear();}
    static void segment(ClientLevel level,Vec3 root,Vec3 tip,float length,LightsaberItem.Color color){
        if(level!=world||length<=0)return;
        int rgb=switch(color){case BLUE->0x269cff;case GREEN->0x38ff76;case RED->0xff263b;case PURPLE->0xc34aff;};
        int n=Math.max(2,Math.min(10,(int)Math.ceil(root.distanceTo(tip)*4)));
        for(int i=0;i<=n;i++){
            Vec3 sample=root.lerp(tip,i/(double)n);
            BlockPos center=BlockPos.containing(sample);
            if(!level.hasChunkAt(center)||level.isOutsideBuildHeight(center)
                    ||level.getBlockState(center).isSolidRender(level,center))continue;
            for(Direction d:Direction.values()){
                BlockPos solid=center.relative(d);
                if(!level.hasChunkAt(solid)||level.isOutsideBuildHeight(solid)||!level.getBlockState(solid).isSolidRender(level,solid))continue;
                Direction side=d.getOpposite();
                Vec3 middle=Vec3.atCenterOf(solid).add(Vec3.atLowerCornerOf(side.getNormal()).scale(.5));
                int alpha=(int)(40*length*Math.max(0,1-sample.distanceTo(middle)/1.8));
                if(alpha<=1)continue;
                Face face=new Face(solid,side);
                if(faces.size()<240||faces.containsKey(face))
                    faces.merge(face,new Shade(rgb,alpha),(a,b)->a.alpha>=b.alpha?a:b);
            }
        }
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent event){
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES||faces.isEmpty())return;
        var mc=Minecraft.getInstance();
        if(mc.level!=world||world==null)return;
        var buffers=mc.renderBuffers().bufferSource();
        var out=buffers.getBuffer(TINT);var matrix=event.getPoseStack().last();
        Vec3 camera=event.getCamera().getPosition();
        for(var entry:faces.entrySet()){
            Face f=entry.getKey();
            if(!world.hasChunkAt(f.pos)||!world.getBlockState(f.pos).isSolidRender(world,f.pos)
                    ||world.getBlockState(f.pos.relative(f.side)).isSolidRender(world,f.pos.relative(f.side)))continue;
            Vec3 normal=Vec3.atLowerCornerOf(f.side.getNormal());
            Vec3 center=Vec3.atCenterOf(f.pos).add(normal.scale(.504)).subtract(camera);
            if(center.lengthSqr()>4096||center.dot(normal)>0)continue;
            Vec3 u=normal.cross(new Vec3(0,1,0)).normalize();
            if(u.lengthSqr()<.001)u=new Vec3(1,0,0);
            Vec3 v=normal.cross(u).normalize().scale(.499);u=u.scale(.499);
            Shade shade=entry.getValue();
            vertex(out,matrix,center.subtract(u).subtract(v),normal,0,0,shade);
            vertex(out,matrix,center.add(u).subtract(v),normal,1,0,shade);
            vertex(out,matrix,center.add(u).add(v),normal,1,1,shade);
            vertex(out,matrix,center.subtract(u).add(v),normal,0,1,shade);
        }
        buffers.endBatch(TINT);
    }
    private static void vertex(VertexConsumer out,PoseStack.Pose matrix,Vec3 p,Vec3 normal,float u,float v,Shade shade){
        int rgb=shade.rgb;
        out.vertex(matrix.pose(),(float)p.x,(float)p.y,(float)p.z)
                .color(rgb>>16&255,rgb>>8&255,rgb&255,Math.min(34,shade.alpha)).uv(u,v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xf000f0)
                .normal(matrix.normal(),(float)normal.x,(float)normal.y,(float)normal.z).endVertex();
    }
}
