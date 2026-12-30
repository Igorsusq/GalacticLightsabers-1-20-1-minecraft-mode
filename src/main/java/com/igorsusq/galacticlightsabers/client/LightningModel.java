package com.igorsusq.galacticlightsabers.client;
import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Continuous tapered filament with interpolated, animated branches and no separate floating sprite. */
final class LightningModel {
    static final RenderType TYPE=RenderType.entityTranslucentEmissive(new ResourceLocation(GalacticLightsabers.MOD_ID,"textures/effect/force_arc.png"));
    static void draw(PoseStack pose,VertexConsumer out,Vec3 start,Vec3 end,long seed,double time,boolean charge){
        Vec3 delta=end.subtract(start);
        if(delta.lengthSqr()<1e-6) return;
        Vec3 axis=delta.normalize();
        Vec3 side=axis.cross(new Vec3(0,1,0)).normalize();
        if(side.lengthSqr()<1e-6)side=axis.cross(new Vec3(1,0,0)).normalize();
        Vec3 up=axis.cross(side).normalize();
        Vec3 goal=charge?start.add(axis.scale(.28)).add(side.scale(noise(seed,0,time)*.13)):end;
        int n=charge?5:Math.max(7,Math.min(38,(int)(start.distanceTo(goal)*4)));
        Vec3[] points=new Vec3[n+1];
        for(int i=0;i<=n;i++){
            double t=(double)i/n, envelope=Math.sin(Math.PI*t);
            double bend=charge?.08:.18;
            points[i]=start.lerp(goal,t).add(side.scale(noise(seed,i*2,time)*bend*envelope))
                    .add(up.scale(noise(seed,i*2+1,time)*bend*envelope));
        }
        ribbon(pose,out,points,charge?.035:.052,.015,255);
        if(charge)return;
        // A finer companion filament follows the main arc without duplicating a solid tube.
        Vec3[] filament=new Vec3[n+1];
        for(int i=0;i<=n;i++){
            double t=(double)i/n, e=Math.sin(Math.PI*t);
            filament[i]=points[i].add(side.scale(noise(seed+164,i,time)*.20*e))
                    .add(up.scale(noise(seed+311,i,time)*.14*e));
        }
        ribbon(pose,out,filament,.023,.009,180);
        for(int i=3;i<n-2;i+=5){
            int count=Math.min(5,n-i);
            Vec3[] fork=new Vec3[count+1];
            Vec3 origin=points[i];
            Vec3 drift=side.scale(noise(seed+17,i,time)*.48).add(up.scale(noise(seed+77,i,time)*.38));
            for(int j=0;j<=count;j++){
                double t=(double)j/count;
                fork[j]=origin.lerp(points[Math.min(n,i+count)],t*.7).add(drift.scale(t))
                        .add(up.scale(noise(seed+93,i*7+j,time)*.09*Math.sin(Math.PI*t)));
            }
            ribbon(pose,out,fork,.028,.002,185);
        }
    }
    private static double noise(long seed,int index,double time){
        long frame=(long)Math.floor(time);double f=time-frame;f=f*f*(3-2*f);
        return hash(seed,index,frame)*(1-f)+hash(seed,index,frame+1)*f;
    }
    private static double hash(long seed,int index,long time){
        long x=seed+0x9E3779B97F4A7C15L*(index+1L)+0xBF58476D1CE4E5B9L*time;
        x=(x^(x>>>30))*0xBF58476D1CE4E5B9L;
        x=(x^(x>>>27))*0x94D049BB133111EBL; x^=x>>>31;
        return ((x>>>11)*0x1.0p-53)*2-1;
    }
    private static void ribbon(PoseStack p,VertexConsumer v,Vec3[] path,double width,double tip,int alpha){
        Vec3[] normals=new Vec3[path.length];
        for(int i=0;i<path.length;i++){
            Vec3 tangent=path[Math.min(path.length-1,i+1)].subtract(path[Math.max(0,i-1)]);
            Vec3 normal=tangent.cross(path[i]).normalize();
            if(normal.lengthSqr()<1e-6)normal=tangent.cross(new Vec3(0,1,0)).normalize();
            if(normal.lengthSqr()<1e-6)normal=new Vec3(1,0,0);
            double t=(double)i/(path.length-1);
            normals[i]=normal.scale(width+(tip-width)*t);
        }
        for(int i=0;i<path.length-1;i++){
            Vec3 a=path[i],b=path[i+1],an=normals[i],bn=normals[i+1];
            vertex(p,v,a.add(an),0,0,alpha);vertex(p,v,b.add(bn),0,1,alpha);
            vertex(p,v,b.subtract(bn),1,1,alpha);vertex(p,v,a.subtract(an),1,0,alpha);
        }
    }
    private static void vertex(PoseStack p,VertexConsumer v,Vec3 x,float u,float t,int alpha){
        v.vertex(p.last().pose(),(float)x.x,(float)x.y,(float)x.z).color(255,255,255,alpha).uv(u,t)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xf000f0).normal(p.last().normal(),0,1,0).endVertex();
    }
}
