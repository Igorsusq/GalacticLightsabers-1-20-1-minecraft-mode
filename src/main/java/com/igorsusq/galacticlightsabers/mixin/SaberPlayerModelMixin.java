package com.igorsusq.galacticlightsabers.mixin;

import com.igorsusq.galacticlightsabers.client.SaberVanillaPose;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=PlayerModel.class,remap=false)
abstract class SaberPlayerModelMixin {
    @Inject(method={"setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",
            "m_6973_(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V"},at=@At("TAIL"),require=0,remap=false)
    private void galacticlightsabers$pose(LivingEntity entity,float walk,float amount,float age,float yaw,float pitch,CallbackInfo ci){
        SaberVanillaPose.setup((PlayerModel<?>)(Object)this,entity,age,yaw,pitch);
    }
    @Inject(method={"translateToHand","m_6002_"},at=@At("TAIL"),require=0,remap=false)
    private void galacticlightsabers$grip(HumanoidArm arm,PoseStack stack,CallbackInfo ci){
        SaberVanillaPose.item((PlayerModel<?>)(Object)this,arm,stack);
    }
}
