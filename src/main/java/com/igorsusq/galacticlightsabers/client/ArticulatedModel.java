package com.igorsusq.galacticlightsabers.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import java.util.WeakHashMap;

/**
 * Render the original 64x64 skin on a continuous, segmented limb. The end
 * rings stay in the vanilla hand/foot position, so held items and IK agree.
 * Only explicitly registered combat limbs are replaced; armor is untouched.
 */
public final class ArticulatedModel {
    private static final WeakHashMap<ModelPart,Limb> LIMBS=new WeakHashMap<>();
    private record Limb(float x,float y,float width,float inflate,int u,int v,
                        boolean mirror,boolean arm,float bendX,float bendZ,float wrist) {}
    private ArticulatedModel(){}

    static void clear(PlayerModel<?> m){
        for(ModelPart p:new ModelPart[]{m.rightArm,m.leftArm,m.rightSleeve,m.leftSleeve,
                m.rightLeg,m.leftLeg,m.rightPants,m.leftPants}) LIMBS.remove(p);
    }
    static void configure(PlayerModel<?> m,CombatPose.Frame f,CombatPose.Footwork feet,CombatPose.JointStyle style,
                          int sign,boolean slim,float weight,float support,float plant){
        clear(m);
        if(weight<=.001f)return;
        // Express the elbow positions in the corresponding original arm frame.
        var main=f.elbowMain().sub(f.shoulder()).undo(f.main());
        var other=f.elbowSupport().add(f.shoulder()).undo(f.support());
        float mx=(float)(main.x()+.5)*sign,mz=(float)main.z();
        float sx=(float)(other.x()-.5)*sign,sz=(float)other.z();
        float armW=slim?3:4;
        arm(m,sign==1,armW,mx*weight*style.elbow(),mz*weight*style.elbow(),(f.blade().roll()*.012f*style.wrist()+f.turn()*.005f*style.followThrough())*sign*weight);
        if(support>.001f)arm(m,sign!=1,armW,sx*weight*support*style.elbow(),sz*weight*support*style.elbow(),-f.blade().roll()*.008f*style.wrist()*sign*weight*support);
        float mainKnee=(.75f+Math.abs(feet.main().pitch())*.070f)*plant*style.knee();
        float otherKnee=(.65f+Math.abs(feet.support().pitch())*.070f)*plant*style.knee();
        leg(m,sign==1,mainKnee,feet.main().roll()*.018f*sign*plant);
        leg(m,sign!=1,otherKnee,feet.support().roll()*.018f*sign*plant);
    }
    private static float clamp(float a,float max){return Math.max(-max,Math.min(max,a));}
    private static void arm(PlayerModel<?> m,boolean right,float w,float bx,float bz,float wrist){
        float x=right?1-w:-1;
        Limb a=new Limb(x,-2,w,0,right?40:32,right?16:48,!right,true,
                clamp(bx,2.4f),clamp(bz,2.4f),clamp(wrist,.45f));
        ModelPart p=right?m.rightArm:m.leftArm,s=right?m.rightSleeve:m.leftSleeve;
        LIMBS.put(p,a);
        LIMBS.put(s,new Limb(x,-2,w,.25f,right?40:48,right?32:48,!right,true,a.bendX,a.bendZ,a.wrist));
    }
    private static void leg(PlayerModel<?> m,boolean right,float knee,float lateral){
        Limb a=new Limb(-2,0,4,0,right?0:16,right?16:48,!right,false,
                clamp(lateral,.55f),-clamp(knee,2.0f),0);
        LIMBS.put(right?m.rightLeg:m.leftLeg,a);
        LIMBS.put(right?m.rightPants:m.leftPants,new Limb(-2,0,4,.25f,0,right?32:48,!right,false,a.bendX,a.bendZ,0));
    }
    /** Called at the ModelPart render entry; returns true only for substituted limbs. */
    public static boolean render(ModelPart part,PoseStack stack,VertexConsumer out,int light,int overlay,
                                 float r,float g,float b,float a){
        Limb l=LIMBS.get(part);
        if(l==null||!part.visible||part.skipDraw)return false;
        stack.pushPose();
        try{
            part.translateAndRotate(stack);
            var pose=stack.last();
            float[] rings=l.arm?new float[]{0,3,6,7.5f,9,10.5f,12}:new float[]{0,3,6,9,12};
            float[][][] p=new float[rings.length][][];
            for(int i=0;i<rings.length;i++)p[i]=ring(l,rings[i]);
            float w=l.width, u=l.u, v=l.v, d=4;
            // Each side uses its original skin strip. Split UVs at the joint rings.
            float[] starts={u+d,u+d+w,u+d+w+d,u};
            float[] widths={w,d,w,d};
            for(int j=0;j<rings.length-1;j++)for(int k=0;k<4;k++){
                int next=(k+1)%4;
                int side=l.mirror?(k==1?3:k==3?1:k):k;
                float lo=starts[side],hi=lo+widths[side];
                if(l.mirror){float tmp=lo;lo=hi;hi=tmp;}
                quad(out,pose,p[j][k],p[j+1][k],p[j+1][next],p[j][next],
                    lo,v+d+rings[j],hi,v+d+rings[j+1],light,overlay,r,g,b,a);
            }
            // Top and bottom keep the same texture rectangles as the vanilla cuboid.
            quad(out,pose,p[0][3],p[0][0],p[0][1],p[0][2],u+d,v,u+d+w,v+d,light,overlay,r,g,b,a);
            int last=p.length-1;
            quad(out,pose,p[last][0],p[last][3],p[last][2],p[last][1],u+d+w,v,u+d+2*w,v+d,light,overlay,r,g,b,a);
        }finally{stack.popPose();}
        return true;
    }
    private static float[][] ring(Limb l,float t){
        float bend=t<=6?t/6:(12-t)/6;
        float wristWeight=l.arm?Math.max(0,(t-9)/3):0;
        float x=l.bendX*bend,z=l.bendZ*bend;
        float y=l.y+t+(t==0?-l.inflate:t==12?l.inflate:0);
        float half=l.width*.5f+l.inflate, depth=2+l.inflate;
        float center=l.x+l.width*.5f+x;
        // The middle rings follow the upper/lower bone direction. The outer
        // ends preserve the vanilla attachment positions. Wrist twist is
        // centred on the hand, not on the shoulder or the held item.
        float slope=t==0||t==6||t==12?0:t<6?1f/6:-1f/6;
        float angle=l.wrist*wristWeight;
        float c=(float)Math.cos(angle),s=(float)Math.sin(angle);
        float[][] corners={{-half,-depth},{half,-depth},{half,depth},{-half,depth}};
        float[][] result=new float[4][3];
        for(int i=0;i<4;i++){
            float dx=c*corners[i][0]+s*corners[i][1],dz=-s*corners[i][0]+c*corners[i][1];
            result[i]=new float[]{center+dx,y-slope*(l.bendX*dx+l.bendZ*dz),z+dz};
        }
        return result;
    }
    private static void quad(VertexConsumer out,PoseStack.Pose pose,float[] p0,float[] p1,float[] p2,float[] p3,
                             float u0,float v0,float u1,float v1,int light,int overlay,float r,float g,float b,float a){
        float ax=p1[0]-p0[0],ay=p1[1]-p0[1],az=p1[2]-p0[2];
        float bx=p2[0]-p0[0],by=p2[1]-p0[1],bz=p2[2]-p0[2];
        float nx=ay*bz-az*by,ny=az*bx-ax*bz,nz=ax*by-ay*bx;
        float len=(float)Math.sqrt(nx*nx+ny*ny+nz*nz);
        if(len<.00001f)return;
        float[][] ps={p0,p1,p2,p3};
        float[] us={u0,u0,u1,u1},vs={v0,v1,v1,v0};
        for(int i=0;i<4;i++){float[] p=ps[i];
            out.vertex(pose.pose(),p[0]/16,p[1]/16,p[2]/16).color(r,g,b,a)
                .uv(us[i]/64,vs[i]/64).overlayCoords(overlay).uv2(light)
                .normal(pose.normal(),nx/len,ny/len,nz/len).endVertex();
        }
    }
}
