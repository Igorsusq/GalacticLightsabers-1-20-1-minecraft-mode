package com.igorsusq.galacticlightsabers.mixin;

import com.igorsusq.galacticlightsabers.client.BladeEffects;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=ItemRenderer.class,remap=false)
abstract class BladeRenderMixin {
    @Inject(method={"render","m_115143_"},at=@At("HEAD"),require=0,remap=false)
    private void galacticlightsabers$blade(ItemStack stack, ItemDisplayContext view, boolean left,
            PoseStack poses, MultiBufferSource buffers, int light, int overlay, BakedModel model, CallbackInfo ci){
        if(!(stack.getItem() instanceof LightsaberItem saber))return;
        if(!view.firstPerson() && view!=ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                && view!=ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)return;
        poses.pushPose();
        try {
            model.getTransforms().getTransform(view).apply(left,poses);
            BladeEffects.draw(stack,saber,view,poses.last().pose(),buffers);
        } finally { poses.popPose(); }
    }
}
