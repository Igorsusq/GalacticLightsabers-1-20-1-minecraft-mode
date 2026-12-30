package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.combat.TelekinesisRules;
import com.igorsusq.galacticlightsabers.entity.TelekineticMass;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Original block models rotate together, with an eased extraction into the rigid mass. */
final class TelekineticRenderer extends EntityRenderer<TelekineticMass> {
    TelekineticRenderer(EntityRendererProvider.Context context){super(context);shadowRadius=0;}
    @Override public ResourceLocation getTextureLocation(TelekineticMass mass){return TextureAtlas.LOCATION_BLOCKS;}
    @Override public void render(TelekineticMass mass,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        var renderer=Minecraft.getInstance().getBlockRenderer();
        Vec3 center=new Vec3(Mth.lerp(partial,mass.xo,mass.getX()),Mth.lerp(partial,mass.yo,mass.getY()),Mth.lerp(partial,mass.zo,mass.getZ()));
        float age=mass.visualAge(partial);
        float spin=age*1.75F+5*(float)Math.sin(age*.18);
        var materials=mass.pieces();
        for(int i=0;i<materials.size();i++){
            var piece=materials.get(i);
            double progress=mass.held()?TelekinesisRules.gather(age,i):1;
            Vec3 offset=new Vec3(TelekinesisRules.offset(i,0),TelekinesisRules.offset(i,1),TelekinesisRules.offset(i,2))
                    .yRot((float)Math.toRadians(spin));
            Vec3 from=Vec3.atCenterOf(piece.origin()).subtract(center);
            Vec3 point=from.lerp(offset,progress);
            float scale=(float)(1-(.34+.055*(i%3))*progress);
            pose.pushPose();
            pose.translate(point.x,point.y,point.z);
            pose.mulPose(Axis.YP.rotationDegrees((spin+i*37)*(float)progress));
            pose.mulPose(Axis.ZP.rotationDegrees((i%3-1)*11*(float)progress));
            pose.scale(scale,scale,scale);
            pose.translate(-.5,-.5,-.5);
            BlockPos sample=BlockPos.containing(center.add(point));
            int packed=mass.level().hasChunkAt(sample)?LevelRenderer.getLightColor(mass.level(),sample):light;
            renderer.renderSingleBlock(piece.state(),pose,buffers,packed,OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        super.render(mass,yaw,partial,pose,buffers,light);
    }
}
