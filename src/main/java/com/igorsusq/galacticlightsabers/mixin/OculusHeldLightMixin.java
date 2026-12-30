package com.igorsusq.galacticlightsabers.mixin;

import com.igorsusq.galacticlightsabers.client.ComplementaryHeldLight;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Both Oculus package namespaces used by Forge 1.20.1 releases. */
@Pseudo
@Mixin(targets = {
        "net.irisshaders.iris.uniforms.IdMapUniforms$HeldItemSupplier",
        "net.coderbot.iris.uniforms.IdMapUniforms$HeldItemSupplier"
}, remap = false)
public abstract class OculusHeldLightMixin {
    @Shadow @Final private InteractionHand hand;

    @Inject(method = "getIntID", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void galacticlightsabers$heldId(CallbackInfoReturnable<Integer> cir) {
        Integer id = ComplementaryHeldLight.material(hand);
        if (id != null) cir.setReturnValue(id);
    }

    @Inject(method = "getLightValue", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void galacticlightsabers$heldLight(CallbackInfoReturnable<Integer> cir) {
        Integer light = ComplementaryHeldLight.brightness(hand);
        if (light != null) cir.setReturnValue(light);
    }
}
