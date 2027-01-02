package com.igorsusq.galacticlightsabers.mixin;

import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yesman.epicfight.client.particle.AnimationTrailParticle;

/** Epic packs the wielder id into the raw bits of the first particle coordinate.
 * Match the concrete provider method, not its synthetic ParticleOptions bridge. */
@Mixin(value=AnimationTrailParticle.Provider.class, remap=false)
abstract class SaberTrailMixin {
    private static final String SIGNATURE="(Lnet/minecraft/core/particles/SimpleParticleType;Lnet/minecraft/client/multiplayer/ClientLevel;DDDDDD)Lnet/minecraft/client/particle/Particle;";
    @Inject(method={"createParticle"+SIGNATURE,"m_6966_"+SIGNATURE},at=@At("HEAD"),cancellable=true,require=0,remap=false)
    private void galacticlightsabers$skipRibbon(SimpleParticleType type,ClientLevel level,double id,
            double y,double z,double vx,double vy,double vz,CallbackInfoReturnable<Particle> callback){
        if(com.igorsusq.galacticlightsabers.client.TrailSettings.style().nativeEpic())return;
        if(level.getEntity((int)Double.doubleToRawLongBits(id)) instanceof LivingEntity owner
                && (owner.getMainHandItem().getItem() instanceof LightsaberItem||owner.getOffhandItem().getItem() instanceof LightsaberItem))
            callback.setReturnValue(null);
    }
}
