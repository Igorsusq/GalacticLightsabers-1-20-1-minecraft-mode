package com.igorsusq.galacticlightsabers.mixin;

import com.igorsusq.galacticlightsabers.client.ArticulatedModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=ModelPart.class,remap=false)
abstract class ArticulatedPartMixin {
    @Inject(method={"render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V",
            "m_104306_(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V"},
            at=@At("HEAD"),cancellable=true,require=0,remap=false)
    private void galacticlightsabers$articulated(PoseStack pose,VertexConsumer out,int light,int overlay,
                                                float r,float g,float b,float a,CallbackInfo ci){
        if(ArticulatedModel.render((ModelPart)(Object)this,pose,out,light,overlay,r,g,b,a))ci.cancel();
    }
}
