package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.combat.SaberThrowRules;
import com.igorsusq.galacticlightsabers.entity.ThrownSaber;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;

final class ThrownSaberRenderer extends EntityRenderer<ThrownSaber>{
    ThrownSaberRenderer(EntityRendererProvider.Context context){super(context);shadowRadius=0;}
    @Override public ResourceLocation getTextureLocation(ThrownSaber entity){return TextureAtlas.LOCATION_BLOCKS;}
    @Override public void render(ThrownSaber entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        if(entity.stack().isEmpty())return;
        pose.pushPose();
        try{
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            pose.mulPose(Axis.XP.rotationDegrees(75+entity.getXRot()));
            pose.mulPose(Axis.ZP.rotationDegrees(SaberThrowRules.spin(entity.visualAge(partial),entity.returning())));
            pose.scale(1.45F,1.45F,1.45F);
            BladeEffects.flying(entity);
            Minecraft.getInstance().getItemRenderer().renderStatic(entity.stack(),ItemDisplayContext.GROUND,
                    0xf000f0,OverlayTexture.NO_OVERLAY,pose,buffers,entity.level(),entity.getId());
        }finally{BladeEffects.flying(null);pose.popPose();}
        super.render(entity,yaw,partial,pose,buffers,light);
    }
}
