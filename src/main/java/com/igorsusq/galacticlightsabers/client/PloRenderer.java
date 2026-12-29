package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.entity.PloKoon;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;

final class PloRenderer extends HumanoidMobRenderer<PloKoon, PloRenderer.Model> {
    private static final ResourceLocation SKIN = new ResourceLocation(GalacticLightsabers.MOD_ID,"textures/entity/plo_koon.png");
    PloRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.bakeLayer(ModelLayers.PLAYER)), .5F);
    }
    @Override public ResourceLocation getTextureLocation(PloKoon entity) { return SKIN; }

    static final class Model extends PlayerModel<PloKoon> {
        private CombatPose.Frame frame;
        Model(ModelPart root) { super(root, false); }
        @Override public void setupAnim(PloKoon trainer, float walk, float amount, float age, float yaw, float pitch) {
            attackTime = 0;
            super.setupAnim(trainer,walk,amount,age,yaw,pitch);
            var state = ClientForgeEvents.trainerPose(trainer);
            frame = state == null ? null : state.frame(Math.max(0, Math.min(1, age-trainer.tickCount)), age);
            if (frame == null) return;
            rightArm.setRotation(rad(frame.main().pitch()),rad(frame.main().yaw()),rad(frame.main().roll()));
            leftArm.setRotation(rad(frame.support().pitch()),rad(frame.support().yaw()),rad(frame.support().roll()));
            body.yRot = rad(frame.turn());
            rightSleeve.copyFrom(rightArm);
            leftSleeve.copyFrom(leftArm);
            jacket.copyFrom(body);
        }
        @Override public void translateToHand(HumanoidArm arm, PoseStack stack) {
            super.translateToHand(arm, stack);
            if (arm == HumanoidArm.RIGHT && frame != null) {
                stack.translate(0,.625,0);
                stack.mulPose(Axis.XP.rotationDegrees(frame.blade().pitch()));
                stack.mulPose(Axis.ZP.rotationDegrees(frame.blade().roll()));
                stack.translate(0,-.625,0);
            }
        }
        private static float rad(float value) { return (float)Math.toRadians(value); }
    }
}
