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
            quad(b,pose.last(),.075F,55,145,255,110);
            quad(b,pose.last(),.025F,220,245,255,255);
            pose.popPose();
        }
        pose.popPose();super.render(e,yaw,partial,pose,buffers,light);
    }
    private static void quad(VertexConsumer b,PoseStack.Pose p,float w,int r,int g,int blue,int a){
        vertex(b,p,-w,0,-.8F,r,g,blue,a,0,0);vertex(b,p,w,0,-.8F,r,g,blue,a,1,0);
        vertex(b,p,w,0,.15F,r,g,blue,a,1,1);vertex(b,p,-w,0,.15F,r,g,blue,a,0,1);
    }
    private static void vertex(VertexConsumer b,PoseStack.Pose p,float x,float y,float z,int r,int g,int blue,int a,float u,float v){
        b.vertex(p.pose(),x,y,z).color(r,g,blue,a).uv(u,v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xf000f0).normal(p.normal(),0,1,0).endVertex();
    }
}
