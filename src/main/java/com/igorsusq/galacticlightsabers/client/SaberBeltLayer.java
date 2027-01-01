package com.igorsusq.galacticlightsabers.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

final class SaberBeltLayer<T extends LivingEntity,M extends HumanoidModel<T>> extends RenderLayer<T,M> {
    SaberBeltLayer(RenderLayerParent<T,M> parent){super(parent);}
    @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,T e,float walk,float amount,
            float partial,float age,float yaw,float pitch){
        if(e.isInvisible()||e.isSpectator())return;
        var belt=SaberHolster.belt(e,partial);
        int sign=e.getMainArm()==HumanoidArm.RIGHT?1:-1;
        for(int i=0;i<belt.length;i++){
            if(belt[i].isEmpty())continue;
            int side=i==0?sign:-sign;
            pose.pushPose();
            try{
                getParentModel().body.translateAndRotate(pose);
                pose.translate(-side*.31,.73,.02);
                pose.mulPose(Axis.ZP.rotationDegrees(side*13));
                // No active blade or transient animation NBT is copied onto the belt.
                var hilt=new ItemStack(belt[i].getItem());
                Minecraft.getInstance().getItemRenderer().renderStatic(hilt,ItemDisplayContext.GROUND,
                        light,OverlayTexture.NO_OVERLAY,pose,buffers,e.level(),e.getId());
            }finally{pose.popPose();}
        }
    }
}
