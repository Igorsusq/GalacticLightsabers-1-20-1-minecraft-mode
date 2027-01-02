package com.igorsusq.galacticlightsabers.mixin;

import com.igorsusq.galacticlightsabers.combat.EpicSaberCombat;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.item.WeaponCapability;

/** Preserve Epic's native combo counter, stamina, hit phases and tracking packets. */
@Mixin(value=WeaponCapability.class,remap=false)
abstract class SaberComboMixin {
    @Inject(method="getAutoAttackMotion",at=@At("RETURN"),cancellable=true,require=1)
    private void galacticlightsabers$opening(PlayerPatch<?> patch,
            CallbackInfoReturnable<List<AnimationAccessor<? extends AttackAnimation>>> result){
        var original=result.getReturnValue();
        if(original==null||original.size()!=7||patch==null)return;
        var moves=EpicSaberCombat.directionalCombo(patch,original);
        if(moves!=original)result.setReturnValue(moves);
    }
}
