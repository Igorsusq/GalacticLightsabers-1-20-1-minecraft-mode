package com.igorsusq.galacticlightsabers.mixin;

import com.igorsusq.galacticlightsabers.combat.TechniqueRules;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/** Modify only root motion requested by the attack, before collision and position sync. */
@Mixin(value = ActionAnimation.class, remap = false)
abstract class SaberFootworkMixin {
    @Inject(method = "getCoordVector", at = @At("RETURN"), cancellable = true, require = 1)
    private void galacticlightsabers$shortStep(LivingEntityPatch<?> patch, AssetAccessor<?> animation,
                                               CallbackInfoReturnable<Vec3> result) {
        if (!((Object)this instanceof AttackAnimation) || !(patch instanceof PlayerPatch<?> player)
                || !player.isEpicFightMode() || !LightsaberItem.heldActive(player.getOriginal().getMainHandItem())) return;
        Vec3 delta = result.getReturnValue();
        double scale = TechniqueRules.attackScale(delta.horizontalDistance());
        result.setReturnValue(new Vec3(delta.x * scale, delta.y, delta.z * scale));
    }
}
