package com.igorsusq.galacticlightsabers.mixin;

import com.igorsusq.galacticlightsabers.client.BladeEffects;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import java.util.ArrayDeque;
import java.util.Optional;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=ItemRenderer.class,remap=false)
abstract class BladeRenderMixin {
    @Unique private final ArrayDeque<Optional<LivingEntity>> galacticlightsabers$owners=new ArrayDeque<>();

    @Inject(method={"renderStatic(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/level/Level;III)V",
            "m_269491_(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/level/Level;III)V"},at=@At("HEAD"),require=0,remap=false)
    private void galacticlightsabers$ownerStart(LivingEntity owner,ItemStack stack,ItemDisplayContext view,boolean left,
            PoseStack poses,MultiBufferSource buffers,Level level,int light,int overlay,int seed,CallbackInfo ci){
        galacticlightsabers$owners.push(Optional.ofNullable(owner));
    }
    @Inject(method={"renderStatic(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/level/Level;III)V",
            "m_269491_(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/level/Level;III)V"},at=@At("RETURN"),require=0,remap=false)
    private void galacticlightsabers$ownerEnd(LivingEntity owner,ItemStack stack,ItemDisplayContext view,boolean left,
            PoseStack poses,MultiBufferSource buffers,Level level,int light,int overlay,int seed,CallbackInfo ci){
        if(!galacticlightsabers$owners.isEmpty())galacticlightsabers$owners.pop();
    }
    @Inject(method={"render","m_115143_"},at=@At("HEAD"),cancellable=true,require=0,remap=false)
    private void galacticlightsabers$blade(ItemStack stack, ItemDisplayContext view, boolean left,
            PoseStack poses, MultiBufferSource buffers, int light, int overlay, BakedModel model, CallbackInfo ci){
        if(!(stack.getItem() instanceof LightsaberItem saber))return;
        var heldOwner=galacticlightsabers$owners.peek();
        if((view==ItemDisplayContext.THIRD_PERSON_LEFT_HAND||view==ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)
                &&heldOwner!=null&&com.igorsusq.galacticlightsabers.client.SaberHolster.hideHand(heldOwner.orElse(null),stack,left)){ci.cancel();return;}
        if(!view.firstPerson() && view!=ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                && view!=ItemDisplayContext.THIRD_PERSON_RIGHT_HAND && view!=ItemDisplayContext.GROUND)return;
        if(LightsaberItem.inFlight(stack)&&view!=ItemDisplayContext.GROUND){ci.cancel();return;}
        poses.pushPose();
        try {
            model.getTransforms().getTransform(view).apply(left,poses);
            var owner=galacticlightsabers$owners.peek();
            BladeEffects.draw(stack,saber,view,poses.last().pose(),buffers,owner==null?null:owner.orElse(null),left);
        } finally { poses.popPose(); }
    }
}

