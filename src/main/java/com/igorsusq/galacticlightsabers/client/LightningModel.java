package com.igorsusq.galacticlightsabers.client;
import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Volumetric six-sided plasma mesh over the preserved tapered, animated halo. */
final class LightningModel {
    static final RenderType TYPE=RenderType.entityTranslucentEmissive(new ResourceLocation(GalacticLightsabers.MOD_ID,"textures/effect/force_arc.png"));
    private static final int SIDES=6;
    static final RenderType CORE=RenderType.entityTranslucentEmissive(new ResourceLocation(GalacticLightsabers.MOD_ID,"textures/effect/force_core.png"));
    static void draw(PoseStack pose,VertexConsumer out,VertexConsumer core,Vec3 start,Vec3 end,long seed,double time,boolean charge){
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
            double bend=charge?.045:Math.min(.32,.08+start.distanceTo(goal)*.025);
            points[i]=start.lerp(goal,t).add(side.scale(noise(seed,i*2,time)*bend*envelope))
                    .add(up.scale(noise(seed,i*2+1,time)*bend*envelope));
        }
        ribbon(pose,out,points,charge?.065:.095,.032,200);
        tube(pose,core,points,charge?.015:.026,.008,235);
        if(charge)return;
        // A finer companion filament follows the main arc without duplicating a solid tube.
        Vec3[] filament=new Vec3[n+1];
        for(int i=0;i<=n;i++){
            double t=(double)i/n, e=Math.sin(Math.PI*t);
            filament[i]=points[i].add(side.scale(noise(seed+164,i,time)*.20*e))
                    .add(up.scale(noise(seed+311,i,time)*.14*e));
        }
        ribbon(pose,out,filament,.048,.009,150);
        tube(pose,core,filament,.013,.003,205);
        for(int i=2;i<n-2;i+=3){
            int count=Math.min(5,n-i);
            Vec3[] fork=new Vec3[count+1];
            Vec3 origin=points[i];
            double reach=.40+.40*Math.abs(noise(seed+471,i,time*.5));
            Vec3 drift=side.scale(noise(seed+17,i,time)*reach).add(up.scale(noise(seed+77,i,time)*reach));
            for(int j=0;j<=count;j++){
                double t=(double)j/count;
                fork[j]=origin.lerp(points[Math.min(n,i+count)],t*.7).add(drift.scale(t))
                        .add(up.scale(noise(seed+93,i*7+j,time)*.09*Math.sin(Math.PI*t)));
            }
            ribbon(pose,out,fork,.049,.004,165);
            tube(pose,core,fork,.014,.0015,215);
            if(count>=3){
                int split=count/2;
                Vec3 subStart=fork[split];
                Vec3 subEnd=subStart.add(axis.scale(.20+.32*Math.abs(noise(seed+45,i,time))))
                        .add(side.scale(noise(seed+901,i,time)*.48))
                        .add(up.scale(noise(seed+902,i,time)*.40));
                Vec3[] twig=new Vec3[4];
                for(int j=0;j<4;j++){
                    double t=j/3.0;
                    twig[j]=subStart.lerp(subEnd,t).add(up.scale(noise(seed+903,i*4+j,time)*.07*Math.sin(Math.PI*t)));
                }
                ribbon(pose,out,twig,.023,.001,125);
                tube(pose,core,twig,.006,.001,170);
            }
        }
    }
    // Each segment is a real hexagonal mesh, independent of the viewing direction.
    private static void tube(PoseStack pose,VertexConsumer out,Vec3[] path,double width,double tip,int alpha){
        if(out==null)return;
        Vec3[][] rings=new Vec3[path.length][SIDES];
        for(int i=0;i<path.length;i++){
            Vec3 tangent=path[Math.min(path.length-1,i+1)].subtract(path[Math.max(0,i-1)]).normalize();
            if(tangent.lengthSqr()<1e-8)tangent=new Vec3(0,0,1);
            Vec3 u=tangent.cross(new Vec3(0,1,0)).normalize();
            if(u.lengthSqr()<1e-8)u=tangent.cross(new Vec3(1,0,0)).normalize();
            Vec3 v=tangent.cross(u).normalize();
            double t=i/(double)(path.length-1), r=width+(tip-width)*t;
            for(int j=0;j<SIDES;j++){
                double angle=j*Math.PI*2/SIDES;
                rings[i][j]=path[i].add(u.scale(Math.cos(angle)*r)).add(v.scale(Math.sin(angle)*r));
            }
        }
        for(int i=0;i<rings.length-1;i++)for(int j=0;j<SIDES;j++){
            int k=(j+1)%SIDES;
            vertex(pose,out,rings[i][j],0,0,alpha);
            vertex(pose,out,rings[i+1][j],0,1,alpha);
            vertex(pose,out,rings[i+1][k],1,1,alpha);
            vertex(pose,out,rings[i][k],1,0,alpha);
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
        if(v==null)return;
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
