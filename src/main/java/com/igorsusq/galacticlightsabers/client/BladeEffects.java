package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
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
    private record Sample(Vec3 root,Vec3 tip,double time,ItemDisplayContext view){}
    private record Burst(Vec3 point,double time,boolean strong,long seed){}
    private static final Map<ItemStack,Deque<Sample>> history=new WeakHashMap<>();
    private static final Deque<Burst> bursts=new ArrayDeque<>();
    private static java.lang.ref.WeakReference<Object> world=new java.lang.ref.WeakReference<>(null);
    private static double clock(Minecraft mc){
        if(world.get()!=mc.level){world=new java.lang.ref.WeakReference<>(mc.level);history.clear();bursts.clear();}
        return mc.level.getGameTime()+(double)mc.getFrameTime();
    }
    private static Vec3 vec(Vector3f p){return new Vec3(p.x,p.y,p.z);}
    private static Vec3 rotate(Vec3 p,boolean inverse){
        var q=Minecraft.getInstance().gameRenderer.getMainCamera().rotation();
        Vector3f v=new Vector3f((float)p.x,(float)p.y,(float)p.z);
        return vec(inverse?q.transformInverse(v):q.transform(v));
    }
    private static void vertex(VertexConsumer out,Vec3 p,int rgb,int a,float u,float v){
        out.vertex(p.x,p.y,p.z).color(rgb>>16&255,rgb>>8&255,rgb&255,a).uv(u,v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xf000f0).normal(0,0,1).endVertex();
    }
    // Full UVs produce a soft ellipse. A central strip gives the blade a continuous halo.
    private static void strip(VertexConsumer out,Vec3 a,Vec3 b,Vec3 w,int rgb,int alpha,float edge){
        vertex(out,a.subtract(w),rgb,alpha,0,edge);
        vertex(out,b.subtract(w),rgb,alpha,0,1-edge);
        vertex(out,b.add(w),rgb,alpha,1,1-edge);
        vertex(out,a.add(w),rgb,alpha,1,edge);
    }
    private static void ellipse(VertexConsumer out,Vec3 p,double x,double y,int rgb,int a){
        strip(out,p.add(0,-y,0),p.add(0,y,0),new Vec3(x,0,0),rgb,a,0);
    }
    public static void draw(ItemStack stack,LightsaberItem saber,ItemDisplayContext view,Matrix4f pose,MultiBufferSource buffers){
        var mc=Minecraft.getInstance();
        if(mc.level==null)return;
        double now=clock(mc);
        float length=LightsaberItem.getBladeProgress(stack,mc.level.getGameTime(),mc.getFrameTime());
        if(length<.05f){history.remove(stack);return;}
        int rgb=switch(saber.getColor()){
            case BLUE->0x269cff; case GREEN->0x38ff76; case RED->0xff263b; case PURPLE->0xc34aff;
        };
        Vec3 a=vec(pose.transformPosition(new Vector3f(0,-.5f,0)));
        Vec3 b=vec(pose.transformPosition(new Vector3f(0,-.5f+1.98f*length,0)));
        if(a.lengthSqr()>64*64)return;
        Vec3 axis=b.subtract(a), side=axis.cross(a).normalize();
        if(side.lengthSqr()<.01)side=new Vec3(1,0,0);
        var out=buffers.getBuffer(GLOW);
        double width=view.firstPerson()?.135:.22;
        strip(out,a,b,side.scale(width),rgb,86,.5f);
        strip(out,a,b,side.scale(width*.48),rgb,106,.5f);
        ellipse(out,b,width*.88,width*.88,rgb,90);
        if(length<.98f){history.remove(stack);return;}
        boolean first=view.firstPerson();
        Vec3 camera=mc.gameRenderer.getMainCamera().getPosition();
        // Keep first-person sweeps in hand space and third-person sweeps fixed in the world.
        Sample current=new Sample(first?a:rotate(a,false).add(camera),first?b:rotate(b,false).add(camera),now,view);
        var samples=history.computeIfAbsent(stack,k->new ArrayDeque<>());
        Sample last=samples.peekFirst();
        if(last!=null && (last.view!=view || now<last.time || now-last.time>1.8
                || last.root.distanceToSqr(current.root)>2.25))samples.clear();
        while(!samples.isEmpty() && now-samples.getLast().time>2.65)samples.removeLast();
        Vec3 root=a, tip=b;
        double time=now;
        for(var s:samples){
            Vec3 r=first?s.root:rotate(s.root.subtract(camera),true);
            Vec3 t=first?s.tip:rotate(s.tip.subtract(camera),true);
            double dt=Math.max(.015,time-s.time);
            double speed=tip.subtract(root).subtract(t.subtract(r)).length()/dt;
            double power=Math.min(1,Math.max(0,(speed-.075)*2.1));
            int head=(int)(146*power*Math.pow(1-(now-time)/2.65,1.5));
            int tail=(int)(146*power*Math.pow(1-(now-s.time)/2.65,1.5));
            if(head>2){
                vertex(out,root,rgb,head/14,.5f,.5f);
                vertex(out,tip,rgb,head,.5f,.5f);
                vertex(out,t,rgb,tail,.5f,.5f);
                vertex(out,r,rgb,tail/14,.5f,.5f);
            }
            root=r; tip=t; time=s.time;
        }
        if(samples.isEmpty()||now-samples.getFirst().time>=.095)samples.addFirst(current);
    }

    public static void contact(double x,double y,double z,boolean strong){
        var mc=Minecraft.getInstance();
        if(mc.level==null)return;
        double time=clock(mc);
        if(bursts.size()>=24)bursts.removeFirst();
        bursts.addLast(new Burst(new Vec3(x,y,z),time,strong,Double.doubleToLongBits(x+z*13)^mc.level.getGameTime()));
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent event){
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)return;
        var mc=Minecraft.getInstance();
        if(mc.level==null)return;
        double now=clock(mc);
        bursts.removeIf(b->now-b.time>10 || now-b.time< -1);
        if(bursts.isEmpty())return;
        var buffers=mc.renderBuffers().bufferSource();
        var out=buffers.getBuffer(GLOW);
        var matrix=event.getPoseStack().last().pose();
        for(Burst burst:bursts){
            Vec3 point=burst.point.subtract(event.getCamera().getPosition());
            if(point.lengthSqr()>48*48)continue;
            double age=Math.max(0,now-burst.time), scale=burst.strong?1:.66;
            Vec3 p=vec(matrix.transformPosition(point.toVector3f()));
            if(age<3.2){
                double k=scale*(1-age/3.2);
                ellipse(out,p,.88*k,.88*k,0xff8844,(int)(197*k));
                ellipse(out,p,1.26*k,.075*k,0xffedbc,(int)(240*k));
                ellipse(out,p,.32*k,.32*k,0xffffff,255);
            }
            Random random=new Random(burst.seed);
            for(int i=0;i<(burst.strong?30:15);i++){
                double life=4+random.nextDouble()*6;
                Vec3 velocity=new Vec3(random.nextGaussian(),random.nextGaussian()+.45,random.nextGaussian())
                        .normalize().scale((.09+random.nextDouble()*.21)*scale);
                if(age>=life)continue;
                double before=Math.max(0,age-.85);
                Vec3 start=vec(matrix.transformPosition(point.add(velocity.scale(before)).add(0,-.014*before*before,0).toVector3f()));
                Vec3 end=vec(matrix.transformPosition(point.add(velocity.scale(age)).add(0,-.014*age*age,0).toVector3f()));
                Vec3 w=new Vec3(start.y-end.y,end.x-start.x,0).normalize();
                int opacity=(int)(255*(1-age/life));
                strip(out,start,end,w.scale(.033),0xff6321,opacity,0);
                strip(out,start,end,w.scale(.012),0xffedaa,opacity,.5f);
            }
        }
        buffers.endBatch(GLOW);
    }
}
