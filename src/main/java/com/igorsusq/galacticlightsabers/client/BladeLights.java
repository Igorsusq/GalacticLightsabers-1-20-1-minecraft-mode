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
                var origin = player.getEyePosition();
                var look = player.getLookAngle().normalize();
                int sign = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
                if (hand == InteractionHand.OFF_HAND) sign = -sign;
                var side = new Vec3(-look.z, 0, look.x).normalize().scale(sign * 0.22);
                var hilt = origin.add(look.scale(0.42)).add(side).add(0, -0.28, 0);
                var blade = look.scale(2.05 * length);
                boolean trainer=player instanceof com.igorsusq.galacticlightsabers.entity.FactionCombatant&&hand==InteractionHand.MAIN_HAND;
                if(trainer){
                    var actual=BladeEffects.renderedBlade(player);
                    if(actual!=null&&length>=.98F){
                        hilt=actual.root();blade=actual.tip().subtract(hilt);
                    }else {
                        var npc=player;
                        var state=ClientForgeEvents.trainerPose(npc);
                        if(state!=null){
                            var frame=state.frame(1,npc.tickCount,
                                    net.minecraft.util.Mth.wrapDegrees(npc.yHeadRot-npc.yBodyRot),npc.getXRot());
                            var grip=frame.hand();
                            var axis=frame.axis();
                            float yaw=(float)-Math.toRadians(npc.yBodyRot);
                            double scale=.9375/16;
                            var dir=new Vec3(axis.x(),-axis.y(),-axis.z()).yRot(yaw).normalize();
                            hilt=npc.position().add(0,1.50,0)
                                    .add(new Vec3(grip.x(),-grip.y()-2,-grip.z()).scale(scale).yRot(yaw))
                                    .add(dir.scale(.23));
                            blade=dir.scale(2.05*length);
                        }
                    }
                    TrainerBladeLight.segment(level,hilt,hilt.add(blade),length,saber.getColor());
                }
                // Place several transient block-light samples along the blade instead of
                // concentrating all emitted light beside the player's eyes/hand.
                for (int sample = 1; sample <= 6; sample++) {
                    var target = hilt.add(blade.scale(sample / 6.0));
                    var hit = level.clip(new ClipContext(origin, target, ClipContext.Block.COLLIDER,
                            ClipContext.Fluid.NONE, player));
                    var point = hit.getType() == HitResult.Type.MISS
                            ? target : hit.getLocation().lerp(origin, 0.08);
                    BlockPos pos = BlockPos.containing(point);
                    if (!level.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4)
                            || level.isOutsideBuildHeight(pos)) continue;
                    if (level.getBlockState(pos).getLightBlock(level, pos) >= 15)
                        pos = BlockPos.containing(origin);
                    if (level.getBlockState(pos).getLightBlock(level, pos) >= 15) continue;
                    add(next, pos.asLong(), length);
                    if(rearLength>0){
                        Vec3 rear=origin.add(side).add(0,-.28,0).subtract(look.scale(.30+sample*.17*rearLength));
                        BlockPos rearPos=BlockPos.containing(rear);
                        if(level.hasChunkAt(rearPos)&&level.getBlockState(rearPos).getLightBlock(level,rearPos)<15)
                            add(next,rearPos.asLong(),rearLength);
                    }
                }
            }
        }
        if(level!=null)for(var e:level.entitiesForRendering())if(e instanceof com.igorsusq.galacticlightsabers.entity.ThrownSaber flight){
            BlockPos pos=flight.blockPosition();
            if(level.hasChunkAt(pos)&&level.getBlockState(pos).getLightBlock(level,pos)<15)add(next,pos.asLong(),1);
        }
        BladeHeat.lights(level,next);
        publish(engine, next, level != null && level.getGameTime() % 10 == 0);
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


