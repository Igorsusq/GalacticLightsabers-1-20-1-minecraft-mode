package com.igorsusq.galacticlightsabers.client;
import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

final class LightningModel {
    static final RenderType TYPE=RenderType.entityTranslucentEmissive(new ResourceLocation(GalacticLightsabers.MOD_ID,"textures/effect/force_arc.png"));
    static final RenderType CORE=RenderType.entityTranslucentEmissive(new ResourceLocation(GalacticLightsabers.MOD_ID,"textures/effect/force_core.png"));
    private static final int SIDES=5;
    static void draw(PoseStack pose,VertexConsumer out,VertexConsumer core,Vec3 start,Vec3 end,long seed,double time,boolean charge,double energy){
        Vec3 delta=end.subtract(start);
        if(delta.lengthSqr()<1e-6)return;
        Vec3 axis=delta.normalize(),side=axis.cross(new Vec3(0,1,0)).normalize();
        if(side.lengthSqr()<1e-6)side=axis.cross(new Vec3(1,0,0)).normalize();
        Vec3 up=axis.cross(side).normalize();
        Vec3 goal=charge?start.add(axis.scale(.31)).add(side.scale(LightningStyle.noise(seed,0,time)*.13)):end;
        double distance=start.distanceTo(goal);
        int n=charge?5:Math.max(8,Math.min(46,(int)(distance*5)));
        Vec3[] points=new Vec3[n+1];
        for(int i=0;i<=n;i++){
            double t=i/(double)n,e=Math.pow(Math.sin(Math.PI*t),.65), drift=time*.22;
            double bend=charge?.05:Math.min(.48,.12+distance*.043);
            double broad=LightningStyle.spatial(seed,t*distance*1.2-drift,time*.75);
            double detail=LightningStyle.noise(seed,i*2,time*1.85-t*2.7);
            double vertical=LightningStyle.spatial(seed+101,t*distance*1.35-drift,time*.9);
            points[i]=start.lerp(goal,t).add(side.scale((broad*.86+detail*.32)*bend*e))
                    .add(up.scale((vertical*.82+LightningStyle.noise(seed+7,i*2+1,time*1.65-t*2)*.34)*bend*e));
        }
        double width=(charge?.09:.115)*Math.sqrt(energy);
        ribbon(pose,out,points,width,.038, (int)(145*energy),seed,time);
        tube(pose,core,points,(charge?.015:.030)*Math.sqrt(energy),.009,(int)(225*energy),seed,time);
        if(charge)return;
        // Intermittent fine side channel; never another equally bright solid beam.
        if(energy>.46){
            Vec3[] filament=new Vec3[n+1];
            for(int i=0;i<=n;i++){
                double t=i/(double)n,e=Math.sin(Math.PI*t);
                filament[i]=points[i].add(side.scale(LightningStyle.spatial(seed+164,t*distance*2,time*1.4)*.26*e))
                        .add(up.scale(LightningStyle.spatial(seed+311,t*distance*1.8,time*1.7)*.21*e));
            }
            ribbon(pose,out,filament,.038,.007,(int)(94*energy),seed+9,time);
            tube(pose,core,filament,.009,.002,(int)(155*energy),seed+9,time);
        }
        int spacing=energy>.6?4:6;
        for(int i=2;i<n-2;i+=spacing){
            double life=.5+.5*LightningStyle.noise(seed+471,i,time*1.45);
            if(life<.19)continue;
            int count=Math.min(5,n-i);
            Vec3[] fork=new Vec3[count+1];
            Vec3 origin=points[i];
            double reach=.22+.47*life;
            Vec3 drift=side.scale(LightningStyle.noise(seed+17,i,time)*reach)
                    .add(up.scale(LightningStyle.noise(seed+77,i,time)*reach));
            for(int j=0;j<=count;j++){
                double t=j/(double)count;
                fork[j]=origin.lerp(points[Math.min(n,i+count)],t*.8).add(drift.scale(t))
                        .add(up.scale(LightningStyle.noise(seed+93,i*7+j,time*1.8)*.08*Math.sin(Math.PI*t)));
            }
            ribbon(pose,out,fork,.034,.002,(int)(103*energy*life),seed+i,time);
            tube(pose,core,fork,.010,.001,(int)(185*energy*life),seed+i,time);
        }
    }
    private static double radius(double width,double tip,double t,long seed,double time){
        return (width+(tip-width)*t)*LightningStyle.pulse(seed,t,time);
    }
    private static void tube(PoseStack pose,VertexConsumer out,Vec3[] path,double width,double tip,int alpha,long seed,double time){
        if(out==null)return;
        Vec3[][] rings=new Vec3[path.length][SIDES];
        for(int i=0;i<path.length;i++){
            Vec3 tangent=path[Math.min(path.length-1,i+1)].subtract(path[Math.max(0,i-1)]).normalize();
            if(tangent.lengthSqr()<1e-8)tangent=new Vec3(0,0,1);
            Vec3 u=tangent.cross(new Vec3(0,1,0)).normalize();
            if(u.lengthSqr()<1e-8)u=tangent.cross(new Vec3(1,0,0)).normalize();
            Vec3 v=tangent.cross(u).normalize();
            double t=i/(double)(path.length-1),r=radius(width,tip,t,seed,time);
            for(int j=0;j<SIDES;j++){
                double angle=j*Math.PI*2/SIDES;
                rings[i][j]=path[i].add(u.scale(Math.cos(angle)*r)).add(v.scale(Math.sin(angle)*r));
            }
        }
        for(int i=0;i<rings.length-1;i++)for(int j=0;j<SIDES;j++){
            int k=(j+1)%SIDES;
            int a=(int)Math.min(255,alpha*LightningStyle.pulse(seed,i/(double)(rings.length-1),time));
            vertex(pose,out,rings[i][j],0,0,a,0xcce3ff);
            vertex(pose,out,rings[i+1][j],0,1,a,0xcce3ff);
            vertex(pose,out,rings[i+1][k],1,1,a,0xcce3ff);
            vertex(pose,out,rings[i][k],1,0,a,0xcce3ff);
        }
    }
    private static void ribbon(PoseStack p,VertexConsumer v,Vec3[] path,double width,double tip,int alpha,long seed,double time){
        if(v==null)return;
        Vec3[] normals=new Vec3[path.length];
        for(int i=0;i<path.length;i++){
            Vec3 tangent=path[Math.min(path.length-1,i+1)].subtract(path[Math.max(0,i-1)]);
            Vec3 normal=tangent.cross(path[i]).normalize();
            if(normal.lengthSqr()<1e-6)normal=tangent.cross(new Vec3(0,1,0)).normalize();
            if(normal.lengthSqr()<1e-6)normal=new Vec3(1,0,0);
            normals[i]=normal.scale(radius(width,tip,i/(double)(path.length-1),seed,time));
        }
        for(int i=0;i<path.length-1;i++){
            Vec3 a=path[i],b=path[i+1],an=normals[i],bn=normals[i+1];
            int opacity=(int)Math.min(255,alpha*LightningStyle.pulse(seed,i/(double)(path.length-1),time));
            vertex(p,v,a.add(an),0,0,opacity,LightningStyle.COLOR);
            vertex(p,v,b.add(bn),0,1,opacity,LightningStyle.COLOR);
            vertex(p,v,b.subtract(bn),1,1,opacity,LightningStyle.COLOR);
            vertex(p,v,a.subtract(an),1,0,opacity,LightningStyle.COLOR);
        }
    }
    private static void vertex(PoseStack p,VertexConsumer v,Vec3 x,float u,float t,int alpha,int rgb){
        v.vertex(p.last().pose(),(float)x.x,(float)x.y,(float)x.z).color(rgb>>16&255,rgb>>8&255,rgb&255,alpha)
                .uv(u,t).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xf000f0).normal(p.last().normal(),0,1,0).endVertex();
    }
}
