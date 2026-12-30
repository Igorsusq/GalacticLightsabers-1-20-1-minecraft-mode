package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.util.*;

@Mod.EventBusSubscriber(modid=GalacticLightsabers.MOD_ID,value=Dist.CLIENT)
public final class BladeEffects {
    private static final RenderType GLOW=RenderType.entityTranslucentEmissive(
            new ResourceLocation(GalacticLightsabers.MOD_ID,"textures/effect/blade_bloom.png"));
    private static final int GUARD=0, CLASH=1, HIT=2, SURFACE=3;
    private static final double TRAIL_LIFE=3.8;
    private record Sample(Vec3 root,Vec3 tip,double time,ItemDisplayContext view){}
    record WorldBlade(Vec3 root,Vec3 tip,double time){}
    private record Spark(Vec3 velocity,double life,double width,double tail,int color){}
    private record Burst(Vec3 point,double time,int kind,List<Spark> sparks){}
    private static final class Track {
        final Deque<Sample> samples=new ArrayDeque<>();
        double probe=-1e9,contact=-1e9;
        Vec3 previousTip;
        void reset(){samples.clear();probe=-1e9;contact=-1e9;previousTip=null;}
    }
    private static final Map<ItemStack,Track> history=new WeakHashMap<>();
    private static final Map<Integer,WorldBlade> blades=new HashMap<>();
    private static final Deque<Burst> bursts=new ArrayDeque<>();
    private static java.lang.ref.WeakReference<Object> world=new java.lang.ref.WeakReference<>(null);
    private static Matrix4f worldView,viewWorld;
    private static long burstSerial;
    private static double clock(Minecraft mc){
        if(world.get()!=mc.level){
            world=new java.lang.ref.WeakReference<>(mc.level);
            history.clear();blades.clear();bursts.clear();worldView=null;viewWorld=null;
        }
        return mc.level.getGameTime()+(double)mc.getFrameTime();
    }
    static WorldBlade renderedBlade(LivingEntity owner){
        var mc=Minecraft.getInstance();
        if(mc.level==null||owner.level()!=mc.level)return null;
        double now=clock(mc);
        WorldBlade blade=blades.get(owner.getId());
        return blade!=null&&Math.abs(now-blade.time)<2.5&&blade.root.distanceToSqr(owner.position())<12.25?blade:null;
    }
    private static Vec3 vec(Vector3f p){return new Vec3(p.x,p.y,p.z);}
    private static Vec3 transform(Matrix4f m,Vec3 p){return vec(m.transformPosition(p.toVector3f()));}
    private static BladeFxMath.Point point(Vec3 p){return new BladeFxMath.Point(p.x,p.y,p.z);}
    private static Vec3 vec(BladeFxMath.Point p){return new Vec3(p.x(),p.y(),p.z());}
    private static void vertex(VertexConsumer out,Vec3 p,int rgb,int a,float u,float v){
        out.vertex(p.x,p.y,p.z).color(rgb>>16&255,rgb>>8&255,rgb&255,Math.max(0,Math.min(255,a))).uv(u,v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xf000f0).normal(0,0,1).endVertex();
    }
    private static void strip(VertexConsumer out,Vec3 a,Vec3 b,Vec3 w,int rgb,int alpha,float edge){
        vertex(out,a.subtract(w),rgb,alpha,0,edge);
        vertex(out,b.subtract(w),rgb,alpha,0,1-edge);
        vertex(out,b.add(w),rgb,alpha,1,1-edge);
        vertex(out,a.add(w),rgb,alpha,1,edge);
    }
    private static void ellipse(VertexConsumer out,Vec3 p,double x,double y,int rgb,int a){
        strip(out,p.add(0,-y,0),p.add(0,y,0),new Vec3(x,0,0),rgb,a,0);
    }
    private static void ribbon(VertexConsumer out,Vec3 a,Vec3 b,Vec3 c,Vec3 d,int rgb,int head,int tail){
        double[] edges={0,.28,.76,1};
        double[] opacity={.025,.34,.86,1};
        for(int i=0;i<3;i++){
            vertex(out,a.lerp(b,edges[i]),rgb,(int)(head*opacity[i]),.5f,.5f);
            vertex(out,a.lerp(b,edges[i+1]),rgb,(int)(head*opacity[i+1]),.5f,.5f);
            vertex(out,c.lerp(d,edges[i+1]),rgb,(int)(tail*opacity[i+1]),.5f,.5f);
            vertex(out,c.lerp(d,edges[i]),rgb,(int)(tail*opacity[i]),.5f,.5f);
        }
        // Thin luminous rim follows the tip of the blade throughout a cut.
        vertex(out,a.lerp(b,.96),0xfff5df,head/3,.5f,.5f);
        vertex(out,b,0xffffff,head/2,.5f,.5f);
        vertex(out,d,0xffffff,tail/2,.5f,.5f);
        vertex(out,c.lerp(d,.96),0xfff5df,tail/3,.5f,.5f);
    }
    public static void draw(ItemStack stack,LightsaberItem saber,ItemDisplayContext view,Matrix4f pose,
                            MultiBufferSource buffers,LivingEntity owner,boolean left){
        var mc=Minecraft.getInstance();
        if(mc.level==null)return;
        double now=clock(mc);
        float length=LightsaberItem.getBladeProgress(stack,mc.level.getGameTime(),mc.getFrameTime());
        boolean first=view.firstPerson();
        if(first&&owner==null)owner=mc.player;
        boolean main=owner!=null && left==(owner.getMainArm()==HumanoidArm.LEFT);
        if(length<.05f){
            history.remove(stack);
            if(main)blades.remove(owner.getId());
            return;
        }
        int rgb=switch(saber.getColor()){
            case BLUE->0x269cff; case GREEN->0x38ff76; case RED->0xff263b; case PURPLE->0xc34aff;
        };
        Vec3 a=vec(pose.transformPosition(new Vector3f(0,-.5f,0)));
        Vec3 b=vec(pose.transformPosition(new Vector3f(0,-.5f+1.98f*length,0)));
        if(a.lengthSqr()>64*64)return;
        Vec3 axis=b.subtract(a), side=axis.cross(a).normalize();
        if(side.lengthSqr()<.01)side=new Vec3(1,0,0);
        var out=buffers.getBuffer(GLOW);
        double width=first?.135:.22;
        strip(out,a,b,side.scale(width),rgb,86,.5f);
        strip(out,a,b,side.scale(width*.48),rgb,106,.5f);
        ellipse(out,b,width*.88,width*.88,rgb,90);
        if(length<.98f){
            history.remove(stack);
            if(main)blades.remove(owner.getId());
            return;
        }

        Vec3 camera=mc.gameRenderer.getMainCamera().getPosition();
        Vec3 worldRoot=viewWorld==null?null:transform(viewWorld,a).add(camera);
        Vec3 worldTip=viewWorld==null?null:transform(viewWorld,b).add(camera);
        boolean worldSpace=!first&&worldRoot!=null;
        Sample current=new Sample(worldSpace?worldRoot:a,worldSpace?worldTip:b,now,view);
        var track=history.computeIfAbsent(stack,k->new Track());
        var samples=track.samples;
        Sample last=samples.peekFirst();
        if(last!=null&&(last.view!=view||!BladeFxMath.fresh(now-last.time,last.root.distanceToSqr(current.root))))track.reset();

        // Use the rendered blade, rather than a ray cast from the player's crosshair.
        if(owner!=null&&worldRoot!=null&&owner.level()==mc.level&&owner.isAlive()
                &&worldRoot.distanceToSqr(owner.position())<12.25&&!mc.isPaused()){
            if(main)blades.put(owner.getId(),new WorldBlade(worldRoot,worldTip,now));
            probeSurface(mc,owner,track,worldRoot,worldTip,now);
        }
        while(!samples.isEmpty()&&now-samples.getLast().time>TRAIL_LIFE)samples.removeLast();
        Vec3 root=a,tip=b;
        double time=now;
        if(!mc.isPaused())for(var s:samples){
            Vec3 r=worldSpace?transform(worldView,s.root.subtract(camera)):s.root;
            Vec3 t=worldSpace?transform(worldView,s.tip.subtract(camera)):s.tip;
            double dt=time-s.time;
            if(dt<.012)continue;
            double speed=tip.subtract(root).subtract(t.subtract(r)).length()/dt;
            double power=BladeFxMath.sweep(speed);
            int head=(int)(178*power*BladeFxMath.fade(now-time,TRAIL_LIFE));
            int tail=(int)(178*power*BladeFxMath.fade(now-s.time,TRAIL_LIFE));
            if(head>2)ribbon(out,root,tip,r,t,rgb,head,tail);
            root=r;tip=t;time=s.time;
        }
        if(!mc.isPaused()&&(samples.isEmpty()||now-samples.getFirst().time>=.075)){
            samples.addFirst(current);
            while(samples.size()>38)samples.removeLast();
        }
    }

    private static BlockHitResult clip(Minecraft mc,LivingEntity owner,Vec3 a,Vec3 b){
        return mc.level.clip(new ClipContext(a,b,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,owner));
    }
    private static boolean surface(BlockHitResult hit){
        return hit.getType()==HitResult.Type.BLOCK&&!hit.isInside();
    }
    private static void probeSurface(Minecraft mc,LivingEntity owner,Track track,Vec3 root,Vec3 tip,double now){
        if(now-track.probe<.45)return;
        Vec3 previous=track.previousTip;
        double dt=now-track.probe;
        track.probe=now;track.previousTip=tip;
        Vec3 axis=tip.subtract(root);
        if(axis.lengthSqr()<.04)return;
        // Only accept a collision at the outer quarter of the blade.
        BlockHitResult hit=clip(mc,owner,root,tip.add(axis.normalize().scale(.055)));
        boolean valid=surface(hit)&&root.distanceToSqr(hit.getLocation())>=axis.lengthSqr()*.75*.75;
        if(!valid&&previous!=null&&BladeFxMath.fresh(dt,previous.distanceToSqr(tip))
                &&previous.distanceToSqr(tip)>.0004){
            hit=clip(mc,owner,previous,tip);
            valid=surface(hit);
        }
        if(!valid||now-track.contact<2.1)return;
        track.contact=now;
        var normal=Vec3.atLowerCornerOf(hit.getDirection().getNormal());
        emit(hit.getLocation().add(normal.scale(.025)),now,SURFACE,normal);
    }
    public static void contact(double x,double y,double z,int kind,int attacker,int defender){
        var mc=Minecraft.getInstance();
        if(mc.level==null||kind<GUARD||kind>HIT)return;
        double now=clock(mc);
        Vec3 p=new Vec3(x,y,z);
        var a=blades.get(attacker);var b=blades.get(defender);
        if(kind!=HIT&&a!=null&&b!=null&&Math.abs(now-a.time)<1.9&&Math.abs(now-b.time)<1.9){
            var closest=BladeFxMath.closest(point(a.root),point(a.tip),point(b.root),point(b.tip));
            Vec3 mid=vec(closest.midpoint());
            // Use visual contact only when both recent rendered blades are genuinely close.
            if(closest.distanceSquared()<.38*.38&&mid.distanceToSqr(p)<1.65*1.65)p=mid;
        }
        emit(p,now,kind,null);
    }
    private static void emit(Vec3 p,double now,int kind,Vec3 normal){
        if(bursts.size()>=36)bursts.removeFirst();
        Random random=new Random(Double.doubleToLongBits(p.x+p.z*13)^++burstSerial);
        int count=switch(kind){case CLASH->36;case GUARD->23;case HIT->17;default->8;};
        double scale=switch(kind){case CLASH->1;case GUARD->.8;case HIT->.69;default->.47;};
        var sparks=new ArrayList<Spark>(count);
        for(int i=0;i<count;i++){
            Vec3 v=new Vec3(random.nextGaussian(),random.nextGaussian()+.35,random.nextGaussian()).normalize();
            if(normal!=null){
                // Reflect inward directions and bias the spray out of the contacted surface.
                double dot=v.dot(normal);
                if(dot<0)v=v.subtract(normal.scale(2*dot));
                v=v.add(normal.scale(.28)).normalize();
            }
            v=v.scale((.1+random.nextDouble()*.28)*scale);
            sparks.add(new Spark(v,3.8+random.nextDouble()*(kind==SURFACE?4.5:7.8),
                    (.017+random.nextDouble()*.025)*scale,.45+random.nextDouble()*1.25,
                    random.nextBoolean()?0xff8a30:0xffb94d));
        }
        bursts.addLast(new Burst(p,now,kind,List.copyOf(sparks)));
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent event){
        var stage=event.getStage();
        if(stage!=RenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS&&stage!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)return;
        var mc=Minecraft.getInstance();
        if(mc.level==null)return;
        double now=clock(mc);
        worldView=new Matrix4f(event.getPoseStack().last().pose());
        viewWorld=new Matrix4f(worldView).invert();
        if(stage!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)return;
        blades.values().removeIf(b->Math.abs(now-b.time)>4);
        bursts.removeIf(b->now-b.time>12||now-b.time< -1);
        if(bursts.isEmpty())return;
        var buffers=mc.renderBuffers().bufferSource();
        var out=buffers.getBuffer(GLOW);
        var matrix=event.getPoseStack().last().pose();
        for(Burst burst:bursts){
            Vec3 origin=burst.point.subtract(event.getCamera().getPosition());
            if(origin.lengthSqr()>48*48)continue;
            double age=Math.max(0,now-burst.time);
            double scale=switch(burst.kind){case CLASH->1;case GUARD->.72;case HIT->.46;default->.19;};
            Vec3 p=transform(matrix,origin);
            double life=burst.kind==SURFACE?1.1:2.4;
            if(age<life){
                double k=BladeFxMath.fade(age,life),size=scale*(.52+.48*k);
                ellipse(out,p,.94*size,.94*size,0xff7d27,(int)(210*k));
                ellipse(out,p,.56*size,.56*size,0xffd48a,(int)(235*k));
                ellipse(out,p,.23*size,.23*size,0xffffff,(int)(255*k));
                if(burst.kind<=GUARD){
                    ellipse(out,p,1.22*size,.059*size,0xfff2d3,(int)(240*k));
                    ellipse(out,p,.049*size,.8*size,0xfff2d3,(int)(205*k));
                }
            }
            for(Spark spark:burst.sparks){
                if(age>=spark.life)continue;
                double before=Math.max(0,age-spark.tail);
                Vec3 end=transform(matrix,origin.add(spark.velocity.scale(age)).add(0,-.012*age*age,0));
                Vec3 start=transform(matrix,origin.add(spark.velocity.scale(before)).add(0,-.012*before*before,0));
                Vec3 w=new Vec3(start.y-end.y,end.x-start.x,0).normalize();
                int opacity=(int)(255*BladeFxMath.fade(age,spark.life));
                if(w.lengthSqr()<.01){ellipse(out,end,spark.width,spark.width,0xffe6aa,opacity);continue;}
                strip(out,start,end,w.scale(spark.width*1.5),spark.color,opacity,0);
                strip(out,start,end,w.scale(spark.width*.46),0xfff2c5,opacity,.5f);
            }
        }
        buffers.endBatch(GLOW);
    }
}
