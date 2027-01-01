package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.lighting.LayerLightEventListener;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Transient client block light. Never change blocks or the integrated server's lighting. */
public final class BladeLights {
    private record Sources(LayerLightEventListener engine, Long2IntOpenHashMap levels) {}
    private static volatile Sources sources = new Sources(null, new Long2IntOpenHashMap());
    private BladeLights() {}

    public static int emission(Object engine, long pos) {
        Sources snapshot = sources;
        return engine == snapshot.engine ? snapshot.levels.get(pos) : 0;
    }

    static void update(ClientLevel level, Iterable<LivingEntity> wielders) {
        var engine = level == null ? null : level.getLightEngine().getLayerListener(LightLayer.BLOCK);
        var next = new Long2IntOpenHashMap(4);
        TrainerBladeLight.begin(level);
        if(level!=null) ForceClient.lights(level,next);
        if (level != null) for (var player : wielders) {
            if (player.isSpectator() || !player.isAlive()) continue;
            // Avoid adding beige vanilla light over Complementary's RGB handheld source.
            if (player == net.minecraft.client.Minecraft.getInstance().player
                    && ComplementaryHeldLight.ownsLocalLight()) continue;
            for (var hand : InteractionHand.values()) {
                var stack = player.getItemInHand(hand);
                if (!(stack.getItem() instanceof LightsaberItem saber)||LightsaberItem.inFlight(stack)) continue;
                float length = LightsaberItem.getBladeProgress(stack, level.getGameTime(), 0);
                float rearLength=LightsaberItem.getRearProgress(stack,level.getGameTime(),0);
                if (length<=0&&rearLength<=0) continue;
                var origin=player.getEyePosition();
                var look=player.getLookAngle().normalize();
                int sign=player.getMainArm()==HumanoidArm.RIGHT?1:-1;
                if(hand==InteractionHand.OFF_HAND)sign=-sign;
                var side=new Vec3(-look.z,0,look.x).normalize().scale(sign*.22);
                Vec3 grip=origin.add(look.scale(.42)).add(side).add(0,-.28,0);
                Vec3 axis=look;
                boolean main=hand==InteractionHand.MAIN_HAND;
                boolean trainer=player instanceof com.igorsusq.galacticlightsabers.entity.FactionCombatant&&main;
                if(trainer){
                    var state=ClientForgeEvents.trainerPose(player);
                    if(state!=null){
                        var frame=state.frame(1,player.tickCount,
                                net.minecraft.util.Mth.wrapDegrees(player.yHeadRot-player.yBodyRot),player.getXRot());
                        var handPoint=frame.hand();
                        var a=frame.axis();
                        float yaw=(float)-Math.toRadians(player.yBodyRot);
                        double scale=.9375/16;
                        axis=new Vec3(a.x(),-a.y(),-a.z()).yRot(yaw).normalize();
                        grip=player.position().add(0,1.50,0)
                                .add(new Vec3(handPoint.x(),-handPoint.y()-2,-handPoint.z()).scale(scale).yRot(yaw));
                    }
                }
                for(boolean rear:new boolean[]{false,true}){
                    float progress=rear?rearLength:length;
                    if(progress<=.015F)continue;
                    Vec3 direction=rear?axis.scale(-1):axis;
                    Vec3 hilt=saber.isStaff()?grip.add(axis.scale(.7*(rear?1.4-SaberRig.STAFF_GRIP_Y:14.6-SaberRig.STAFF_GRIP_Y)/16))
                            :trainer?grip.add(axis.scale(.23)):grip;
                    Vec3 tip=hilt.add(direction.scale((saber.isStaff()?.7*17.2/16:2.05)*progress));
                    var actual=main&&(saber.isStaff()||trainer)?BladeEffects.renderedBlade(player,rear):null;
                    if(actual!=null){hilt=actual.root();tip=actual.tip();}
                    sample(level,next,player,hilt,tip,progress);
                    if(trainer)TrainerBladeLight.segment(level,hilt,tip,progress,saber.getColor());
                }
            }
        }
        if(level!=null)for(var e:level.entitiesForRendering())if(e instanceof com.igorsusq.galacticlightsabers.entity.ThrownSaber flight){
            var stack=flight.stack();
            if(!(stack.getItem() instanceof LightsaberItem))continue;
            for(boolean rear:new boolean[]{false,true}){
                float progress=rear?LightsaberItem.getRearProgress(stack,level.getGameTime(),0)
                        :LightsaberItem.getBladeProgress(stack,level.getGameTime(),0);
                if(progress<=.015F)continue;
                var actual=BladeEffects.renderedBlade(flight,rear);
                if(actual!=null)sample(level,next,flight,actual.root(),actual.tip(),progress);
                else sample(level,next,flight,flight.position(),flight.position(),progress);
            }
        }
        if(level!=null)for(var e:level.entitiesForRendering())if(e instanceof com.igorsusq.galacticlightsabers.entity.BlasterBolt bolt)
            sample(level,next,bolt,bolt.position().subtract(bolt.getDeltaMovement().normalize().scale(.8)),bolt.position(),.85F);
        BladeHeat.lights(level,next);
        publish(engine, next, level != null && level.getGameTime() % 10 == 0);
    }

    private static void sample(ClientLevel level,Long2IntOpenHashMap next,net.minecraft.world.entity.Entity owner,
                               Vec3 root,Vec3 tip,float progress){
        for(int i=0;i<=6;i++){
            Vec3 target=root.lerp(tip,i/6.0);
            var hit=level.clip(new ClipContext(root,target,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,owner));
            Vec3 point=hit.getType()==HitResult.Type.MISS?target:hit.getLocation().lerp(root,.08);
            BlockPos pos=BlockPos.containing(point);
            if(!level.hasChunkAt(pos)||level.isOutsideBuildHeight(pos)
                    ||level.getBlockState(pos).getLightBlock(level,pos)>=15)continue;
            add(next,pos.asLong(),progress);
        }
    }

    static void add(Long2IntOpenHashMap next, long key, float length) {
        next.put(key, Math.max(next.get(key), Math.round(14 * length)));
    }

    static void publish(LayerLightEventListener engine, Long2IntOpenHashMap next, boolean refresh) {
        Sources old = sources;
        // Publish the entire set before scheduling decreases and increases, including overlaps.
        sources = new Sources(engine, next);
        if (engine == null) return;
        if (engine == old.engine) for (long key : old.levels.keySet()) {
            if (!next.containsKey(key)) engine.checkBlock(BlockPos.of(key));
        }
        for (long key : next.keySet()) {
            BlockPos pos = BlockPos.of(key);
            if (old.engine != engine || next.get(key) != old.levels.get(key)
                    || (refresh && engine.getLightValue(pos) < next.get(key)))
                engine.checkBlock(pos);
        }
    }
}


