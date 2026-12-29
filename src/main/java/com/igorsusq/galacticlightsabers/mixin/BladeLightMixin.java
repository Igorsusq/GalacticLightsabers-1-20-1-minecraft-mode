package com.igorsusq.galacticlightsabers.mixin;

import com.igorsusq.galacticlightsabers.client.BladeLights;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.BlockLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BlockLightEngine.class, remap = false)
abstract class BladeLightMixin {
    // Official and SRG names for Forge 1.20.1. A replacement engine may omit this method.
    @Inject(method = {"getEmission(JLnet/minecraft/world/level/block/state/BlockState;)I",
            "m_284436_(JLnet/minecraft/world/level/block/state/BlockState;)I"},
            at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private void galacticlightsabers$emission(long pos, BlockState state, CallbackInfoReturnable<Integer> result) {
        int light = BladeLights.emission(this, pos);
        if (light > result.getReturnValueI()) result.setReturnValue(light);
    }
}
