package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.entity.CloneTrooper;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Clone assault trooper renderer with a stable two-handed blaster-ready pose. */
final class CloneRenderer extends HumanoidMobRenderer<CloneTrooper,PlayerModel<CloneTrooper>> {
    CloneRenderer(EntityRendererProvider.Context c){
        super(c,new PlayerModel<CloneTrooper>(c.bakeLayer(ModelLayers.PLAYER),false){
            @Override public void setupAnim(CloneTrooper e,float limb,float amount,float age,float yaw,float pitch){
                super.setupAnim(e,limb,amount,age,yaw,pitch);
                if(e.isReloading()){
                    // Brief chest-level magazine/charging-handle motion.
                    float cycle=(float)Math.sin(age*.42F);
                    rightArm.xRot=-.72F+cycle*.12F;
                    rightArm.yRot=-.48F;
                    rightArm.zRot=-.16F;
                    leftArm.xRot=-.38F-cycle*.10F;
                    leftArm.yRot=.66F;
                    leftArm.zRot=.24F;
                }else if(e.isAggressive()){
                    // Keep the rifle aligned with the gaze while retaining subtle
                    // breathing/weight shifts, rather than freezing both arms.
                    float sway=(float)Math.sin(age*.105F)*.025F;
                    float recoil=Math.max(0,Math.min(1,attackTime));
                    rightArm.xRot=-1.30F+head.xRot*.78F-.34F*recoil+sway;
                    rightArm.yRot=-.12F+head.yRot*.72F;
                    rightArm.zRot=-.035F+sway*.35F;
                    leftArm.xRot=-1.20F+head.xRot*.78F-.18F*recoil-sway;
                    leftArm.yRot=.34F+head.yRot*.72F;
                    leftArm.zRot=.10F-sway*.25F;
                }
                rightSleeve.copyFrom(rightArm);
                leftSleeve.copyFrom(leftArm);
            }
        },.5F);
    }
    @Override public ResourceLocation getTextureLocation(CloneTrooper e){
        return new ResourceLocation("galacticlightsabers","textures/entity/clone_trooper.png");
    }
}
