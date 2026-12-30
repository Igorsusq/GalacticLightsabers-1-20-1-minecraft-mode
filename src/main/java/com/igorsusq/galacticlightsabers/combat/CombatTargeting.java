package com.igorsusq.galacticlightsabers.combat;

import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Server-authoritative aim assistance: expanded boxes, real surface impact, no hits through walls. */
public final class CombatTargeting {
    private CombatTargeting() {}
    public static Vec3 end(LivingEntity caster, double reach) {
        Vec3 eye = caster.getEyePosition();
        return caster.level().clip(new ClipContext(eye,eye.add(caster.getLookAngle().scale(reach)),
                ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,caster)).getLocation();
    }
    private static Vec3 intersection(AABB box, Vec3 start, Vec3 end) {
        return box.contains(start) ? start : box.clip(start,end).orElse(null);
    }
    private static Vec3 closest(AABB box,Vec3 v) {
        return new Vec3(Math.max(box.minX,Math.min(box.maxX,v.x)),
                Math.max(box.minY,Math.min(box.maxY,v.y)),Math.max(box.minZ,Math.min(box.maxZ,v.z)));
    }
    public static EntityHitResult pick(LivingEntity caster, double reach, double padding, Predicate<LivingEntity> filter) {
        Vec3 eye = caster.getEyePosition(), end = end(caster,reach);
        EntityHitResult exact = null, assisted = null;
        double exactDist = Double.POSITIVE_INFINITY, assistedDist = Double.POSITIVE_INFINITY;
        for (LivingEntity target : caster.level().getEntitiesOfClass(LivingEntity.class,
                caster.getBoundingBox().expandTowards(end.subtract(eye)).inflate(padding+1))) {
            if (target == caster || !target.isAlive() || target.isSpectator() || !target.isPickable() || !filter.test(target)) continue;
            AABB box = target.getBoundingBox();
            Vec3 direct = intersection(box,eye,end);
            Vec3 wide = direct != null ? direct : intersection(box.inflate(padding),eye,end);
            if (wide == null) continue;
            Vec3 point = closest(box,wide);
            if (eye.distanceToSqr(point) > reach*reach + .01) continue;
            // Padded bounds may protrude around a corner. The actual impact point must be visible.
            if (caster.level().clip(new ClipContext(eye,point,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,caster)).getType()!=HitResult.Type.MISS) continue;
            double distance = eye.distanceToSqr(wide);
            if (direct != null && distance < exactDist) { exactDist=distance; exact=new EntityHitResult(target,point); }
            else if (direct == null && distance < assistedDist) { assistedDist=distance; assisted=new EntityHitResult(target,point); }
        }
        // Prefer a precise aim unless a different mob is significantly closer along the beam.
        if (exact != null && exactDist <= assistedDist + 1.0) return exact;
        return assisted != null ? assisted : exact;
    }
}
