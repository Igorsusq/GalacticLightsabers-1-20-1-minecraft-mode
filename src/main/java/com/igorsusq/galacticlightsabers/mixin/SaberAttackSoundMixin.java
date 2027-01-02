package com.igorsusq.galacticlightsabers.mixin;

import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import net.minecraft.sounds.SoundEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/** Some Epic special moves override the weapon capability's sound with their default sword audio. */
@Mixin(value=AttackAnimation.class,remap=false)
abstract class SaberAttackSoundMixin {
    @Inject(method="getSwingSound",at=@At("HEAD"),cancellable=true,require=0)
    private void galacticlightsabers$swing(LivingEntityPatch<?> patch,AttackAnimation.Phase phase,CallbackInfoReturnable<SoundEvent> result){
        var stack=patch.getOriginal().getItemInHand(phase.hand);
        if(LightsaberItem.heldActive(stack)&&stack.getItem() instanceof LightsaberItem saber)
            result.setReturnValue(saber.sounds().swing().get());
    }
    @Inject(method="getHitSound",at=@At("HEAD"),cancellable=true,require=0)
    private void galacticlightsabers$hit(LivingEntityPatch<?> patch,AttackAnimation.Phase phase,CallbackInfoReturnable<SoundEvent> result){
        var stack=patch.getOriginal().getItemInHand(phase.hand);
        if(LightsaberItem.heldActive(stack)&&stack.getItem() instanceof LightsaberItem saber)
            result.setReturnValue(saber.sounds().hit().get());
    }
}
