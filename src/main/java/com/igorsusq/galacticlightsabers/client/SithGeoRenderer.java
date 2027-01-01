package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.entity.FactionCombatant;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;

/**
 * Opt-in GeckoLib renderer shared by the Sith NPCs.
 * Existing articulated renderers remain the default until visual QA is complete.
 */
final class SithGeoRenderer<T extends Mob & software.bernie.geckolib.animatable.GeoEntity> extends GeoEntityRenderer<T> {
    SithGeoRenderer(EntityRendererProvider.Context context, String model, String texture, String animation) {
        super(context, new SithModel<>(model, texture, animation));
        shadowRadius = .5F;
        addRenderLayer(new BlockAndItemGeoLayer<T>(this) {
            @Override protected ItemStack getStackForBone(GeoBone bone, T npc) {
                float phase = SaberHolster.phase(npc, Minecraft.getInstance().getFrameTime());
                boolean drawn = phase >= .5F;
                ItemStack stack = switch (bone.getName()) {
                    case "right_hand_item" -> drawn ? npc.getMainHandItem() : ItemStack.EMPTY;
                    case "left_hand_item" -> drawn ? npc.getOffhandItem() : ItemStack.EMPTY;
                    case "right_belt" -> !drawn ? npc.getMainHandItem() : ItemStack.EMPTY;
                    case "left_belt" -> !drawn ? npc.getOffhandItem() : ItemStack.EMPTY;
                    default -> ItemStack.EMPTY;
                };
                if (stack.isEmpty() || !(stack.getItem() instanceof LightsaberItem) || LightsaberItem.inFlight(stack)) return null;
                return bone.getName().endsWith("belt") ? new ItemStack(stack.getItem()) : stack;
            }

            @Override protected void renderStackForBone(PoseStack pose, GeoBone bone, ItemStack stack, T npc,
                    MultiBufferSource buffers, float partial, int light, int overlay) {
                boolean belt = bone.getName().endsWith("belt");
                boolean left = bone.getName().startsWith("left");
                pose.pushPose();
                try {
                    if (!belt) {
                        pose.mulPose(Axis.XP.rotationDegrees(-90));
                        pose.mulPose(Axis.YP.rotationDegrees(180));
                    } else {
                        pose.mulPose(Axis.ZP.rotationDegrees(left ? -13 : 13));
                    }
                    ItemDisplayContext display = belt ? ItemDisplayContext.GROUND
                            : left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
                    Minecraft.getInstance().getItemRenderer().renderStatic(npc, stack, display, left && !belt,
                            pose, buffers, npc.level(), light, overlay, npc.getId());
                } finally {
                    pose.popPose();
                }
            }
        });
    }

    private static final class SithModel<T extends Mob & software.bernie.geckolib.animatable.GeoEntity> extends GeoModel<T> {
        private final ResourceLocation model;
        private final ResourceLocation texture;
        private final ResourceLocation animation;

        SithModel(String model, String texture, String animation) {
            this.model = id(model);
            this.texture = id(texture);
            this.animation = id(animation);
        }
        private static ResourceLocation id(String path) { return new ResourceLocation(GalacticLightsabers.MOD_ID, path); }
        @Override public ResourceLocation getModelResource(T entity) { return model; }
        @Override public ResourceLocation getTextureResource(T entity) { return texture; }
        @Override public ResourceLocation getAnimationResource(T entity) { return animation; }
    }
}
