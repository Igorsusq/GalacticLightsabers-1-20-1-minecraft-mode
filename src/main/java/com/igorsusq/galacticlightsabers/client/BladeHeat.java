package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.LinkedHashMap;
import java.util.Iterator;

/** Client-only, bounded thermal decals. Never replaces blocks, fluids or their physics. */
@Mod.EventBusSubscriber(modid=GalacticLightsabers.MOD_ID,value=Dist.CLIENT)
public final class BladeHeat {
    private static final RenderType HEAT=RenderType.entityTranslucentEmissive(new ResourceLocation(
            GalacticLightsabers.MOD_ID,"textures/effect/blade_bloom.png"));
    private static final int MAX_POINTS=8192;
    private static final double CELL=1.0/24;
    private record Key(BlockPos block,Direction face,int x,int y,int z){}
    private record Mark(Vec3 point,BlockState state,AABB bounds,double born){}
    private static final LinkedHashMap<Key,Mark> marks=new LinkedHashMap<>();
    private static ClientLevel world;
    static final class Trace {
        Vec3 root,tip;
        double at=-1e9,steam=-1e9,hiss=-1e9,spark=-1e9;
        void reset(){root=null;tip=null;at=-1e9;steam=-1e9;hiss=-1e9;spark=-1e9;}
    }
    private BladeHeat(){}
    private static void world(ClientLevel level){
        if(level!=world){world=level;marks.clear();}
    }
    private static BlockHitResult clip(ClientLevel level,Entity owner,Vec3 a,Vec3 b){
        return level.clip(new ClipContext(a,b,ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,owner));
    }
    private static Vec3 normal(Direction d){return Vec3.atLowerCornerOf(d.getNormal());}
    private static boolean deposit(ClientLevel l,BlockHitResult hit,double now){
        if(hit.getType()!=HitResult.Type.BLOCK||hit.isInside())return false;
        BlockPos pos=hit.getBlockPos().immutable();
        if(!l.hasChunkAt(pos))return false;
        BlockState state=l.getBlockState(pos);
        if(state.isAir()||state.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock||state.getShape(l,pos).isEmpty())return false;
        Vec3 at=hit.getLocation(),n=normal(hit.getDirection());
        AABB matched=null;
        for(AABB local:state.getShape(l,pos).toAabbs()){
            AABB box=local.move(pos.getX(),pos.getY(),pos.getZ());
            if(!box.inflate(.025).contains(at))continue;
            double face=hit.getDirection().getAxis().choose(n.x>0?box.maxX:box.minX,n.y>0?box.maxY:box.minY,n.z>0?box.maxZ:box.minZ);
            double coord=hit.getDirection().getAxis().choose(at.x,at.y,at.z);
            if(Math.abs(face-coord)<.025){matched=box;break;}
        }
        if(matched==null)return false;
        Key key=new Key(pos,hit.getDirection(),(int)Math.floor((at.x-pos.getX())/CELL+.5),
                (int)Math.floor((at.y-pos.getY())/CELL+.5),(int)Math.floor((at.z-pos.getZ())/CELL+.5));
        Mark old=marks.get(key);
        if(old!=null&&now-old.born<HeatMath.LIFE&&old.state==state)return true;
        if(old!=null)marks.remove(key);
        if(marks.size()>=MAX_POINTS){var it=marks.keySet().iterator();it.next();it.remove();}
        // Align each core to its own grid cell, leaving the contact face unchanged.
        Vec3 grid=new Vec3(pos.getX()+key.x*CELL,pos.getY()+key.y*CELL,pos.getZ()+key.z*CELL);
        Direction.Axis axis=hit.getDirection().getAxis();
        Vec3 center=new Vec3(axis==Direction.Axis.X?(n.x>0?matched.maxX:matched.minX):Math.max(matched.minX+.0005,Math.min(matched.maxX-.0005,grid.x)),
                axis==Direction.Axis.Y?(n.y>0?matched.maxY:matched.minY):Math.max(matched.minY+.0005,Math.min(matched.maxY-.0005,grid.y)),
                axis==Direction.Axis.Z?(n.z>0?matched.maxZ:matched.minZ):Math.max(matched.minZ+.0005,Math.min(matched.maxZ-.0005,grid.z)));
        marks.put(key,new Mark(center,state,matched,now));
        return true;
    }
    static void sweep(Minecraft mc,Entity owner,Trace trace,Vec3 root,Vec3 tip,double now,boolean held){
        ClientLevel l=mc.level;
        if(l==null||owner==null||mc.isPaused())return;
        world(l);
        if(now-trace.at<.15)return;
        Vec3 oldRoot=trace.root,oldTip=trace.tip;
        double dt=now-trace.at;
        trace.root=root;trace.tip=tip;trace.at=now;
        if(root.distanceToSqr(tip)<.003)return;
        // A held emitter itself cannot legitimately start beyond a wall.
        if(held&&clip(l,owner,owner.getEyePosition(),root).getType()!=HitResult.Type.MISS){trace.reset();return;}
        boolean continuous=oldRoot!=null&&oldTip!=null&&dt>0&&dt<2.8
                &&oldRoot.distanceToSqr(root)<9&&oldTip.distanceToSqr(tip)<16;
        BlockHitResult recent=null;
        // Interpolate the complete segment, then cast every point along its swept path.
        int along=HeatMath.steps(root.distanceTo(tip),.07,30);
        int across=continuous?HeatMath.steps(Math.max(oldRoot.distanceTo(root),oldTip.distanceTo(tip)),.065,25):1;
        for(int i=1;i<=across;i++){
            double t=i/(double)across;
            Vec3 a=continuous?oldRoot.lerp(root,t):root,b=continuous?oldTip.lerp(tip,t):tip;
            if(held&&clip(l,owner,owner.getEyePosition(),a).getType()!=HitResult.Type.MISS)continue;
            var hit=clip(l,owner,a,b.add(b.subtract(a).normalize().scale(.035)));
            if(deposit(l,hit,now))recent=hit;
        }
        // A sweep must not heat the exit face of an opaque block. Each
        // sampled movement is clipped to the first face visible from its
        // interpolated hilt; never probe outward from inside the solid.
        if(continuous)for(int i=0;i<=along;i++){
            double u=i/(double)along;
            Vec3 a=oldRoot.lerp(oldTip,u),b=root.lerp(tip,u);
            if(a.distanceToSqr(b)<.00001)continue;
            var hit=clip(l,owner,a,b);
            if(hit.getType()!=HitResult.Type.BLOCK||hit.isInside())continue;
            double f=Math.max(0,Math.min(1,a.distanceTo(hit.getLocation())/a.distanceTo(b)));
            Vec3 hilt=oldRoot.lerp(root,f);
            if(held&&clip(l,owner,owner.getEyePosition(),hilt).getType()!=HitResult.Type.MISS)continue;
            Vec3 inside=hit.getLocation().subtract(normal(hit.getDirection()).scale(.008));
            var first=clip(l,owner,hilt,inside);
            if(first.getType()==HitResult.Type.BLOCK&&!first.isInside()
                    &&first.getBlockPos().equals(hit.getBlockPos())&&first.getDirection()==hit.getDirection()
                    &&deposit(l,first,now))recent=first;
        }
        if(recent!=null&&now-trace.spark>=2.1){
            trace.spark=now;
            BladeEffects.surfaceSpark(recent.getLocation(),normal(recent.getDirection()),now);
        }
        if(now-trace.steam>=2){trace.steam=now;water(l,trace,root,tip,now);}
    }
    private static void water(ClientLevel l,Trace trace,Vec3 root,Vec3 tip,double now){
        int n=HeatMath.steps(root.distanceTo(tip),.19,12);
        int wet=0;Vec3 first=null;
        for(int i=0;i<=n;i++){
            Vec3 p=root.lerp(tip,i/(double)n);BlockPos b=BlockPos.containing(p);
            if(!l.hasChunkAt(b))continue;
            var fluid=l.getFluidState(b);
            if(!fluid.is(FluidTags.WATER)||p.y>b.getY()+fluid.getHeight(l,b)+.025)continue;
            wet++;if(first==null)first=p;
            double dx=(l.random.nextDouble()-.5)*.09,dz=(l.random.nextDouble()-.5)*.09;
            l.addParticle(ParticleTypes.BUBBLE,p.x+dx,p.y,p.z+dz,dx*.4,.11,dz*.4);
            BlockPos surface=b;
            for(int j=0;j<3&&l.getFluidState(surface.above()).is(FluidTags.WATER);j++)surface=surface.above();
            if(!l.getFluidState(surface.above()).is(FluidTags.WATER)){
                double top=surface.getY()+l.getFluidState(surface).getHeight(l,surface);
                if(top-p.y<2.6&&i%2==0){
                    l.addParticle(ParticleTypes.CLOUD,p.x+dx,top+.018,p.z+dz,dx*.5,.035,dz*.5);
                    l.addParticle(ParticleTypes.BUBBLE_POP,p.x,top,p.z,0,0,0);
                }
            }
        }
        if(wet>0&&now-trace.hiss>=14){
            trace.hiss=now;
            l.playLocalSound(first.x,first.y,first.z,SoundEvents.FIRE_EXTINGUISH,SoundSource.PLAYERS,
                    Math.min(.38f,.085f+.035f*wet),1.25f,false);
        }
    }
    private static void prune(ClientLevel level,double now){
        Iterator<java.util.Map.Entry<Key,Mark>> it=marks.entrySet().iterator();
        while(it.hasNext()){
            var entry=it.next();var mark=entry.getValue();
            if(now-mark.born>=HeatMath.LIFE||now<mark.born-1||
                    level.hasChunkAt(entry.getKey().block)&&level.getBlockState(entry.getKey().block)!=mark.state)it.remove();
        }
    }
    static void lights(ClientLevel level,Long2IntOpenHashMap next){
        world(level);if(level==null)return;
        double now=level.getGameTime();prune(level,now);
        Vec3 camera=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Long2IntOpenHashMap heat=new Long2IntOpenHashMap();
        for(var e:marks.entrySet()){
            Mark m=e.getValue();int strength=HeatMath.at(now-m.born).light();
            if(strength==0||camera.distanceToSqr(m.point)>32*32)continue;
            BlockPos pos=BlockPos.containing(m.point.add(normal(e.getKey().face).scale(.10)));
            if(!level.hasChunkAt(pos)||level.getBlockState(pos).getLightBlock(level,pos)>=15)continue;
            long key=pos.asLong();
            if(heat.size()<96||heat.containsKey(key))heat.put(key,Math.max(strength,heat.get(key)));
        }
        for(long key:heat.keySet())next.put(key,Math.max(next.get(key),heat.get(key)));
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent event){
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)return;
        var mc=Minecraft.getInstance();world(mc.level);
        if(world==null||marks.isEmpty())return;
        double now=world.getGameTime()+event.getPartialTick();
        Vec3 cam=event.getCamera().getPosition();
        var buffers=mc.renderBuffers().bufferSource();var out=buffers.getBuffer(HEAT);
        var pose=event.getPoseStack().last();
        for(var e:marks.entrySet()){
            Mark m=e.getValue();Key k=e.getKey();
            if(!world.hasChunkAt(k.block)||world.getBlockState(k.block)!=m.state||m.point.distanceToSqr(cam)>48*48)continue;
            var glow=HeatMath.at(now-m.born);if(glow.alpha()==0)continue;
            Vec3 n=normal(k.face);
            if(cam.subtract(m.point).dot(n)<=.001)continue;
            // Do not rely solely on a shader pack's translucent depth buffer.
            // Ray test against visible block outlines (including thin snow).
            Vec3 visible=m.point.add(n.scale(.009));
            var viewer=mc.getCameraEntity();
            if(viewer==null||clip(world,viewer,cam,visible).getType()!=HitResult.Type.MISS)continue;
            // Stable face-local depth: avoids z-fighting when viewed obliquely.
            quad(out,pose,m,cam,n,glow.radius()*2.0,glow.rgb(),glow.alpha()/4,.009,true);
            quad(out,pose,m,cam,n,glow.radius(),glow.rgb(),glow.alpha(),.010,false);
        }
        buffers.endBatch(HEAT);
    }
    private static void quad(VertexConsumer out,PoseStack.Pose pose,Mark m,Vec3 cam,Vec3 n,double radius,int rgb,int alpha,double depth,boolean halo){
        Vec3 u=n.cross(new Vec3(0,1,0)).normalize();
        if(u.lengthSqr()<.01)u=new Vec3(1,0,0);
        Vec3 v=n.cross(u).normalize();
        for(int i=0;i<4;i++){
            double x=i==0||i==3?-1:1,y=i<2?-1:1;
            Vec3 p=m.point.add(u.scale(x*radius)).add(v.scale(y*radius));
            AABB b=m.bounds;
            p=new Vec3(Math.max(b.minX,Math.min(b.maxX,p.x)),Math.max(b.minY,Math.min(b.maxY,p.y)),Math.max(b.minZ,Math.min(b.maxZ,p.z))).add(n.scale(depth)).subtract(cam);
            out.vertex(pose.pose(),(float)p.x,(float)p.y,(float)p.z).color(rgb>>16&255,rgb>>8&255,rgb&255,alpha)
                    .uv(halo?(float)(x+1)*.5f:.5f,halo?(float)(y+1)*.5f:.5f).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xf000f0)
                    .normal(pose.normal(),(float)n.x,(float)n.y,(float)n.z).endVertex();
        }
    }
}


