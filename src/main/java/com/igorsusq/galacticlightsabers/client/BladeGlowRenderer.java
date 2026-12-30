package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Adds a soft, color-matched aura around active blades.
 * Vanilla's block-light engine stores brightness only, so this is a client-side
 * emissive overlay rather than true RGB illumination of every nearby block face.
 */
final class BladeGlowRenderer {
    private static final ResourceLocation GLOW = new ResourceLocation(
            "galacticlightsabers", "textures/effect/blade_glow.png");

    private BladeGlowRenderer() {}

    static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null) return;

        var camera = event.getCamera();
        Vec3 cameraPos = camera.getPosition();
        PoseStack pose = event.getPoseStack();
        var buffers = mc.renderBuffers().bufferSource();
        // Emissive entity pass keeps the aura bright in Iris shader pipelines, including Complementary.
        var type = RenderType.entityTranslucentEmissive(GLOW);
        VertexConsumer out = buffers.getBuffer(type);

        for (var raw : level.entitiesForRendering()) {
            if (!(raw instanceof LivingEntity entity) || !entity.isAlive() || entity.isSpectator()) continue;
            for (InteractionHand hand : InteractionHand.values()) {
                var stack = entity.getItemInHand(hand);
                if (!(stack.getItem() instanceof LightsaberItem saber) || !LightsaberItem.isActive(stack)) continue;
                float length = LightsaberItem.getBladeProgress(stack, level.getGameTime(), event.getPartialTick());
                if (length <= 0.015F) continue;

                Vec3 look = entity.getLookAngle().normalize();
                int sign = entity.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
                if (hand == InteractionHand.OFF_HAND) sign = -sign;
                Vec3 side = new Vec3(-look.z, 0, look.x).normalize().scale(sign * 0.22);
                Vec3 start = entity.getEyePosition(event.getPartialTick())
                        .add(look.scale(0.52)).add(side).add(0, -0.28, 0);
                Vec3 blade = look.scale(2.05 * length);
                float[] rgb = color(saber.getColor());

                // Tight radial sprites are sampled along the blade. Large camera-facing
                // squares overlap into a detached orb, so keep the halo narrow and continuous.
                for (int i = 0; i <= 8; i++) {
                    float t = 0.08F + i * 0.105F;
                    Vec3 point = start.add(blade.scale(t)).subtract(cameraPos);
                    drawGlow(pose, out, camera, point, 0.16F, rgb, 0.10F * length);
                    drawGlow(pose, out, camera, point, 0.075F, rgb, 0.16F * length);
                }
            }
        }
        buffers.endBatch(type);
    }

    private static float[] color(LightsaberItem.Color color) {
        return switch (color) {
            case BLUE -> new float[]{0.20F, 0.48F, 1.00F};
            case GREEN -> new float[]{0.20F, 1.00F, 0.36F};
            case RED -> new float[]{1.00F, 0.13F, 0.10F};
            case PURPLE -> new float[]{0.70F, 0.24F, 1.00F};
        };
    }

    private static void drawGlow(PoseStack pose, VertexConsumer out,
                                 net.minecraft.client.Camera camera, Vec3 point,
                                 float radius, float[] rgb, float alpha) {
        pose.pushPose();
        pose.translate(point.x, point.y, point.z);
        pose.mulPose(camera.rotation());
        float h = radius;
        PoseStack.Pose matrix = pose.last();
        Matrix4f poseMatrix = matrix.pose();
        Matrix3f normal = matrix.normal();
        int light = 0x00F000F0;
        vertex(out, poseMatrix, normal, -h, -h, 0, 0, 1, rgb, alpha, light);
        vertex(out, poseMatrix, normal, -h,  h, 0, 0, 0, rgb, alpha, light);
        vertex(out, poseMatrix, normal,  h,  h, 0, 1, 0, rgb, alpha, light);
        vertex(out, poseMatrix, normal,  h, -h, 0, 1, 1, rgb, alpha, light);
        pose.popPose();
    }

    private static void vertex(VertexConsumer out, Matrix4f pose, Matrix3f normal,
                               float x, float y, float z, float u, float v,
                               float[] rgb, float alpha, int light) {
        out.vertex(pose, x, y, z)
                .color(rgb[0], rgb[1], rgb[2], alpha)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(normal, 0, 0, 1)
                .endVertex();
    }
}
