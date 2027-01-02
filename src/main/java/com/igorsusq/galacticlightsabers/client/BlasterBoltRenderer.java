package com.igorsusq.galacticlightsabers.client;
import com.igorsusq.galacticlightsabers.entity.BlasterBolt;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;

final class BlasterBoltRenderer extends EntityRenderer<BlasterBolt> {
    private static final ResourceLocation TEX=new ResourceLocation("minecraft","textures/block/white_concrete.png");
    BlasterBoltRenderer(EntityRendererProvider.Context context){super(context);shadowRadius=0;}
    @Override public ResourceLocation getTextureLocation(BlasterBolt e){return TEX;}
    @Override protected int getBlockLightLevel(BlasterBolt e,BlockPos pos){return 15;}
    @Override public void render(BlasterBolt e,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        var v=e.getDeltaMovement();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees((float)Math.toDegrees(Math.atan2(v.x,v.z))));
        pose.mulPose(Axis.XP.rotationDegrees((float)-Math.toDegrees(Math.atan2(v.y,v.horizontalDistance()))));
        var b=buffers.getBuffer(RenderType.entityTranslucentEmissive(TEX));
        for(int i=0;i<2;i++){
            pose.pushPose();pose.mulPose(Axis.ZP.rotationDegrees(i*90));
            // Long emissive bolt body and a wider, softer outer halo; entirely mesh-rendered.
            quad(b,pose.last(),.105F,255,42,30,78,1.55F);
            quad(b,pose.last(),.043F,255,116,76,220,1.35F);
            quad(b,pose.last(),.018F,255,245,225,255,.92F);
            pose.popPose();
        }
        pose.popPose();super.render(e,yaw,partial,pose,buffers,light);
    }
    private static void quad(VertexConsumer b,PoseStack.Pose p,float w,int r,int g,int blue,int alpha,float length){
        vertex(b,p,-w,0,-length,r,g,blue,0,0,0);
        vertex(b,p,w,0,-length,r,g,blue,0,1,0);
        vertex(b,p,w,0,.15F,r,g,blue,alpha,1,1);
        vertex(b,p,-w,0,.15F,r,g,blue,alpha,0,1);
    }
    private static void vertex(VertexConsumer b,PoseStack.Pose p,float x,float y,float z,int r,int g,int blue,int a,float u,float v){
        b.vertex(p.pose(),x,y,z).color(r,g,blue,a).uv(u,v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xf000f0).normal(p.normal(),0,1,0).endVertex();
    }
}
