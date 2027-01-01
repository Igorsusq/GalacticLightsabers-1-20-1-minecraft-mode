package com.igorsusq.galacticlightsabers.client;
import com.igorsusq.galacticlightsabers.entity.CloneTrooper;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

final class CloneRenderer extends HumanoidMobRenderer<CloneTrooper,PlayerModel<CloneTrooper>> {
    CloneRenderer(EntityRendererProvider.Context c){
        super(c,new PlayerModel<CloneTrooper>(c.bakeLayer(ModelLayers.PLAYER),false){
            @Override public void setupAnim(CloneTrooper e,float limb,float amount,float age,float yaw,float pitch){
                super.setupAnim(e,limb,amount,age,yaw,pitch);
                if(e.isAggressive()){
                    rightArm.xRot=-1.52F+head.xRot-.15F*attackTime;rightArm.yRot=-.10F+head.yRot;
                    leftArm.xRot=-1.37F+head.xRot-.09F*attackTime;leftArm.yRot=.43F+head.yRot;
                }
                rightSleeve.copyFrom(rightArm);leftSleeve.copyFrom(leftArm);
            }
        },.5F);
    }
    @Override public ResourceLocation getTextureLocation(CloneTrooper e){return new ResourceLocation("galacticlightsabers","textures/entity/clone_trooper.png");}
}
