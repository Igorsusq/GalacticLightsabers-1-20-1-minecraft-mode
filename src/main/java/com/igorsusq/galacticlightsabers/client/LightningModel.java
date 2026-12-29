package com.igorsusq.galacticlightsabers.client;
import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import java.util.Random;

/** Camera-facing, textured ribbon mesh with a white filament and violet falloff. */
final class LightningModel {
    static final RenderType TYPE=RenderType.entityTranslucent(new ResourceLocation(GalacticLightsabers.MOD_ID,"textures/effect/force_arc.png"));
    static void draw(PoseStack pose,VertexConsumer out,Vec3 start,Vec3 end,long seed,boolean charge){
        Random rng=new Random(seed);
        for(int j=0;j<3;j++){
            Vec3 goal=charge?start.add(noise(rng,.16)):end;
            int n=charge?4:Math.max(5,(int)(start.distanceTo(goal)*3));
            Vec3 a=start;
            for(int i=1;i<=n;i++){
                double t=(double)i/n;
                Vec3 b=start.lerp(goal,t).add(noise(rng,(charge?.05:.07+.045*j)*Math.sin(Math.PI*t)));
                segment(pose,out,a,b,j==0?.075:.04);
                if(!charge && j==0 && i%5==2 && i+3<n){
                    Vec3 fork=b;
                    for(int k=1;k<=3;k++){
                        Vec3 next=b.lerp(start.lerp(goal,(i+3.)/n),k/3.).add(noise(rng,.13*k));
                        segment(pose,out,fork,next,.04-.009*k);fork=next;
                    }
                }
                a=b;
            }
        }
    }
    private static Vec3 noise(Random r,double size){
        return new Vec3(r.nextDouble()-.5,r.nextDouble()-.5,r.nextDouble()-.5).scale(2*size);
    }
    private static void segment(PoseStack p,VertexConsumer v,Vec3 a,Vec3 b,double w){
        Vec3 normal=b.subtract(a).cross(a).normalize().scale(w);
        vertex(p,v,a.add(normal),0,0);vertex(p,v,b.add(normal),0,1);
        vertex(p,v,b.subtract(normal),1,1);vertex(p,v,a.subtract(normal),1,0);
    }
    private static void vertex(PoseStack p,VertexConsumer v,Vec3 x,float u,float t){
        v.vertex(p.last().pose(),(float)x.x,(float)x.y,(float)x.z).color(255,255,255,255).uv(u,t)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xf000f0).normal(p.last().normal(),0,1,0).endVertex();
    }
}
