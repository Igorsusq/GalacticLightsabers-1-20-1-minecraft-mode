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
        private float weight;
        Model(ModelPart root) { super(root, false); }
        @Override public void setupAnim(PloKoon trainer, float walk, float amount, float age, float yaw, float pitch) {
            attackTime = 0;
            super.setupAnim(trainer,walk,amount,age,yaw,pitch);
            var state = ClientForgeEvents.trainerPose(trainer);
            float partial = Math.max(0, Math.min(1, age-trainer.tickCount));
            frame = state == null ? null : state.frame(partial, age);
            weight = ClientForgeEvents.trainerWeight(trainer, partial);
            if (frame == null || weight == 0) return;
            blend(rightArm, frame.main(), weight);
            blend(leftArm, frame.support(), weight*frame.grip());
            body.yRot += (rad(frame.turn())-body.yRot)*weight;
            body.xRot += (rad(frame.lean())-body.xRot)*weight;
            rightSleeve.copyFrom(rightArm);
            leftSleeve.copyFrom(leftArm);
            jacket.copyFrom(body);
        }
        @Override public void translateToHand(HumanoidArm arm, PoseStack stack) {
            super.translateToHand(arm, stack);
            if (arm == HumanoidArm.RIGHT && frame != null) {
                stack.translate(0,.625,0);
                stack.mulPose(Axis.XP.rotationDegrees(frame.blade().pitch()*weight));
                stack.mulPose(Axis.YP.rotationDegrees(frame.blade().yaw()*weight));
                stack.mulPose(Axis.ZP.rotationDegrees(frame.blade().roll()*weight));
                stack.translate(0,-.625,0);
            }
        }
        private static void blend(ModelPart part, CombatPose.Angles a, float w) {
            part.setRotation(part.xRot+(rad(a.pitch())-part.xRot)*w,
                    part.yRot+(rad(a.yaw())-part.yRot)*w, part.zRot+(rad(a.roll())-part.zRot)*w);
        }
        private static float rad(float value) { return (float)Math.toRadians(value); }
    }
}

