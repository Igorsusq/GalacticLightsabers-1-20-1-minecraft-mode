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
    private record PendingContact(Vec3 point,double time,int kind,int attacker,int defender){}
    private static final class Track {
        final Deque<Sample> samples=new ArrayDeque<>();
        final BladeHeat.Trace heat=new BladeHeat.Trace();
        void reset(){samples.clear();heat.reset();}
    }
    private static final Map<ItemStack,Track> history=new WeakHashMap<>(),rearHistory=new WeakHashMap<>();
    private static net.minecraft.world.entity.Entity flying;
    static void flying(net.minecraft.world.entity.Entity entity){flying=entity;}
    private static final Map<Integer,WorldBlade> blades=new HashMap<>(),rearBlades=new HashMap<>(),offBlades=new HashMap<>();
    private static final Deque<Burst> bursts=new ArrayDeque<>();
    private static final Deque<PendingContact> contacts=new ArrayDeque<>();
    private static java.lang.ref.WeakReference<Object> world=new java.lang.ref.WeakReference<>(null);
    private static Matrix4f worldView,viewWorld;
    private static long burstSerial;
    private static double clock(Minecraft mc){
        if(world.get()!=mc.level){
            world=new java.lang.ref.WeakReference<>(mc.level);
            history.clear();rearHistory.clear();blades.clear();rearBlades.clear();offBlades.clear();bursts.clear();contacts.clear();worldView=null;viewWorld=null;
        }
        return mc.level.getGameTime()+(double)mc.getFrameTime();
    }
    static WorldBlade renderedBlade(net.minecraft.world.entity.Entity owner,boolean rear){
        var mc=Minecraft.getInstance();
        if(mc.level==null||owner.level()!=mc.level)return null;
        double now=clock(mc);
        WorldBlade blade=(rear?rearBlades:blades).get(owner.getId());
        return blade!=null&&Math.abs(now-blade.time)<2.5&&blade.root.distanceToSqr(owner.position())<12.25?blade:null;
    }
    static WorldBlade renderedBlade(LivingEntity owner){return renderedBlade(owner,false);}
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
        drawEnd(stack,saber,view,pose,buffers,owner,left,false);
        if(saber.isStaff())drawEnd(stack,saber,view,pose,buffers,owner,left,true);
    }
    private static void drawEnd(ItemStack stack,LightsaberItem saber,ItemDisplayContext view,Matrix4f pose,
                            MultiBufferSource buffers,LivingEntity owner,boolean left,boolean rear){
        var mc=Minecraft.getInstance();
        if(mc.level==null)return;
        double now=clock(mc);
        float length=rear?LightsaberItem.getRearProgress(stack,mc.level.getGameTime(),mc.getFrameTime()):LightsaberItem.getBladeProgress(stack,mc.level.getGameTime(),mc.getFrameTime());
        boolean first=view.firstPerson();
        if(first&&owner==null)owner=mc.player;
        boolean main=owner!=null && left==(owner.getMainArm()==HumanoidArm.LEFT);
        var worldBlades=rear?rearBlades:owner!=null&&!main?offBlades:blades;
        net.minecraft.world.entity.Entity source=owner!=null?owner:flying;
        if(length<.05f){
            (rear?rearHistory:history).remove(stack);
            if(source!=null)worldBlades.remove(source.getId());
            return;
        }
        int rgb=switch(saber.getColor()){
            case BLUE->0x269cff; case GREEN->0x38ff76; case RED->0xff263b; case PURPLE->0xc34aff;
        };
        float start=saber.isStaff()?(rear?-.4125F:.4125F):-.5F;
        float extended=saber.isStaff()?1.075F:1.98F;
        Vec3 a=vec(pose.transformPosition(new Vector3f(0,start,0)));
        Vec3 b=vec(pose.transformPosition(new Vector3f(0,start+(rear?-1:1)*extended*length,0)));
        if(a.lengthSqr()>64*64)return;
        Vec3 axis=b.subtract(a), side=axis.cross(a).normalize();
        if(side.lengthSqr()<.01)side=new Vec3(1,0,0);
        var out=buffers.getBuffer(GLOW);
        double width=first?.135:view==ItemDisplayContext.GROUND?.11:.22;
        strip(out,a,b,side.scale(width),rgb,86,.5f);
        strip(out,a,b,side.scale(width*.48),rgb,106,.5f);
        ellipse(out,b,width*.88,width*.88,rgb,90);
        Vec3 camera=mc.gameRenderer.getMainCamera().getPosition();
        Vec3 worldRoot=viewWorld==null?null:transform(viewWorld,a).add(camera);
        Vec3 worldTip=viewWorld==null?null:transform(viewWorld,b).add(camera);
        boolean worldSpace=!first&&worldRoot!=null;
        Sample current=new Sample(worldSpace?worldRoot:a,worldSpace?worldTip:b,now,view);
        var track=(rear?rearHistory:history).computeIfAbsent(stack,k->new Track());
        var samples=track.samples;
        Sample last=samples.peekFirst();
        if(last!=null&&(last.view!=view||!BladeFxMath.fresh(now-last.time,last.root.distanceToSqr(current.root))))track.reset();

        // Use the rendered blade, rather than a ray cast from the player's crosshair.
        if(source!=null&&worldRoot!=null&&source.level()==mc.level&&!source.isRemoved()
                &&worldRoot.distanceToSqr(source.position())<12.25&&!mc.isPaused())
            worldBlades.put(source.getId(),new WorldBlade(worldRoot,worldTip,now));
        boolean physical=owner!=null&&owner.level()==mc.level&&owner.isAlive()&&worldRoot!=null
                &&worldRoot.distanceToSqr(owner.position())<12.25;
        boolean dropped=view==ItemDisplayContext.GROUND&&worldRoot!=null&&mc.player!=null&&worldRoot.distanceToSqr(camera)<64*64;
        if(LightsaberItem.isActive(stack)&&(physical||dropped)){
            BladeHeat.sweep(mc,physical?owner:mc.player,track.heat,worldRoot,worldTip,now,physical);
        }else track.heat.reset();
        if(length<.98f||view==ItemDisplayContext.GROUND&&flying==null){samples.clear();return;}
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

    static void surfaceSpark(Vec3 p,Vec3 n,double now){emit(p.add(n.scale(.025)),now,SURFACE,n);}
    public static void contact(double x,double y,double z,int kind,int attacker,int defender){
        var mc=Minecraft.getInstance();
        if(mc.level==null||kind<GUARD||kind>HIT)return;
        double now=clock(mc);
        Vec3 p=new Vec3(x,y,z);
        if(kind==HIT){emit(p,now,kind,null);return;}
        // Network packets arrive before rendering. Resolve sparks after current-frame blade transforms exist.
        if(contacts.size()>=36)contacts.removeFirst();
        contacts.addLast(new PendingContact(p,now,kind,attacker,defender));
    }
    private static void flushContacts(double now){
        while(!contacts.isEmpty()){
            var contact=contacts.removeFirst();
            if(now-contact.time>5||now-contact.time< -1)continue;
            Vec3 p=contact.point;
            int attacker=contact.attacker,defender=contact.defender;
            Vec3 best=null;
            double distance=.38*.38;
            for(var a:new WorldBlade[]{blades.get(attacker),rearBlades.get(attacker),offBlades.get(attacker)})
                for(var b:new WorldBlade[]{blades.get(defender),rearBlades.get(defender),offBlades.get(defender)}){
                    if(a==null||b==null||!BladeFxMath.contactSamples(now,a.time,b.time))continue;
                    var closest=BladeFxMath.closest(point(a.root),point(a.tip),point(b.root),point(b.tip));
                    Vec3 mid=vec(closest.midpoint());
                    if(closest.distanceSquared()<distance&&mid.distanceToSqr(p)<1.65*1.65){
                        distance=closest.distanceSquared();best=mid;
                    }
                }
            if(best!=null)p=best;
            emit(p,now,contact.kind,null);
        }
    }
    private static void emit(Vec3 p,double now,int kind,Vec3 normal){
        if(bursts.size()>=36)bursts.removeFirst();
        Random random=new Random(Double.doubleToLongBits(p.x+p.z*13)^++burstSerial);
        int count=switch(kind){case CLASH->26;case GUARD->18;case HIT->14;default->7;};
        double scale=switch(kind){case CLASH->.82;case GUARD->.68;case HIT->.58;default->.42;};
        var sparks=new ArrayList<Spark>(count);
        for(int i=0;i<count;i++){
            Vec3 v=new Vec3(random.nextGaussian(),random.nextGaussian()+.35,random.nextGaussian()).normalize();
            if(normal!=null){
                // Reflect inward directions and bias the spray out of the contacted surface.
                double dot=v.dot(normal);
                if(dot<0)v=v.subtract(normal.scale(2*dot));
                v=v.add(normal.scale(.28)).normalize();
            }
            v=v.scale((.075+random.nextDouble()*.19)*scale);
            sparks.add(new Spark(v,3.8+random.nextDouble()*(kind==SURFACE?4.5:7.8),
                    (.012+random.nextDouble()*.018)*scale,.24+random.nextDouble()*.72,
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
        rearBlades.values().removeIf(b->Math.abs(now-b.time)>4);
        offBlades.values().removeIf(b->Math.abs(now-b.time)>4);
        bursts.removeIf(b->now-b.time>12||now-b.time< -1);
        flushContacts(now);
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
            double life=burst.kind==CLASH?4.6:burst.kind==GUARD?3.2:burst.kind==SURFACE?1.1:2.4;
            if(age<life){
                double k=BladeFxMath.fade(age,life);
                if(burst.kind==CLASH){
                    // Brief white-hot contact flash with a fast expanding halo; no lingering lightning scribble.
                    double pulse=Math.max(0,1-age/1.35);
                    double ring=.16+age*.24;
                    ellipse(out,p,ring,ring*.72,0xff8a32,(int)(205*k));
                    ellipse(out,p,ring*.72,ring*.52,0xffffd0,(int)(185*k));
                    ellipse(out,p,.22+.12*pulse,.22+.12*pulse,0xffffff,(int)(255*pulse));
                    ellipse(out,p,.085+.055*pulse,.085+.055*pulse,0xfff7df,(int)(255*pulse));
                    double ray=.30+.30*pulse;
                    int rayAlpha=(int)(220*pulse);
                    ellipse(out,p,ray,.018,0xffffff,rayAlpha);
                    ellipse(out,p,.018,ray,0xffffff,rayAlpha);
                    ellipse(out,p,ray*.70,.012,0xffe6ae,(int)(150*pulse));
                    ellipse(out,p,.012,ray*.70,0xffe6ae,(int)(150*pulse));
                }else{
                    double size=scale*(.52+.48*k);
                    ellipse(out,p,.76*size,.76*size,0xff7d27,(int)(185*k));
                    ellipse(out,p,.40*size,.40*size,0xffd48a,(int)(215*k));
                    ellipse(out,p,.16*size,.16*size,0xffffff,(int)(245*k));
                    if(burst.kind==GUARD){
                        ellipse(out,p,.92*size,.035*size,0xfff2d3,(int)(180*k));
                        ellipse(out,p,.03*size,.58*size,0xfff2d3,(int)(160*k));
                    }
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

