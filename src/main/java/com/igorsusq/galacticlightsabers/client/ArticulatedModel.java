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
                m.rightLeg,m.leftLeg,m.rightPants,m.leftPants,m.body,m.jacket}) LIMBS.remove(p);
    }
    static void configure(PlayerModel<?> m,CombatPose.Frame f,CombatPose.Frame second,float dual,CombatPose.Footwork feet,CombatPose.JointStyle style,
                          int sign,boolean slim,float weight,float support,float plant){
        clear(m);
        if(weight<=.001f)return;
        if(!m.crouching&&!m.riding){
            LIMBS.put(m.body,new Limb(-4,0,8,0,16,16,false,false,0,0,0));
            LIMBS.put(m.jacket,new Limb(-4,0,8,.25F,16,32,false,false,0,0,0));
        }
        // Express the elbow positions in the corresponding original arm frame.
        var main=f.elbowMain().sub(f.shoulder()).undo(f.main());
        var other=f.elbowSupport().sub(f.supportShoulder()).undo(f.support());
        float mx=(float)(main.x()+.5)*sign,mz=(float)main.z();
        float sx=(float)(other.x()-.5)*sign,sz=(float)other.z();
        float armW=slim?3:4;
        arm(m,sign==1,armW,mx*weight*style.elbow(),mz*weight*style.elbow(),(f.blade().roll()*.012f*style.wrist()+f.turn()*.005f*style.followThrough())*sign*weight);
        float supportRoll=-f.blade().roll()*.006f+f.support().roll()*.004f;
        if(second!=null)supportRoll=supportRoll*(1-dual)-second.blade().roll()*.012f*dual;
        if(support>.001f)arm(m,sign!=1,armW,sx*weight*support*style.elbow(),sz*weight*support*style.elbow(),supportRoll*style.wrist()*sign*weight*support);
        float mainKnee=(.65f+Math.abs(feet.main().pitch())*.052f)*plant*style.knee()
                +walkKnee(sign==1?m.rightLeg:m.leftLeg)*(1-plant);
        float otherKnee=(.55f+Math.abs(feet.support().pitch())*.052f)*plant*style.knee()
                +walkKnee(sign==1?m.leftLeg:m.rightLeg)*(1-plant);
        leg(m,sign==1,mainKnee,feet.main().roll()*.018f*sign*plant);
        leg(m,sign!=1,otherKnee,feet.support().roll()*.018f*sign*plant);
    }
    private static float walkKnee(ModelPart leg){return Math.max(0,Math.min(1.6f,leg.xRot*1.6f));}
    static void walk(PlayerModel<?> m,boolean slim,float amount){
        if(amount<=.04f)return;
        float w=Math.min(1,amount*1.4f);
        leg(m,true,walkKnee(m.rightLeg)*w,0);
        leg(m,false,walkKnee(m.leftLeg)*w,0);
    }
    static Runnable firstPerson(PlayerModel<?> m,boolean right,boolean slim,float bend,float roll){
        ModelPart p=right?m.rightArm:m.leftArm,s=right?m.rightSleeve:m.leftSleeve;
        Limb old=LIMBS.get(p),oldSleeve=LIMBS.get(s);
        arm(m,right,slim?3:4,(right?1:-1)*.36f,-bend,roll);
        return ()->{if(old==null)LIMBS.remove(p);else LIMBS.put(p,old);
            if(oldSleeve==null)LIMBS.remove(s);else LIMBS.put(s,oldSleeve);};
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
            float[] rings=l.arm?new float[]{0,2,4,5,6,7,8,9.5f,11,12}:new float[]{0,2,4,5,6,7,8,9,10,11,12};
            float[][][] p=new float[rings.length][][];
            CombatPose.Angles chest=l.width==8?new CombatPose.Angles((float)Math.toDegrees(part.xRot),
                    (float)Math.toDegrees(part.yRot),(float)Math.toDegrees(part.zRot)):null;
            for(int i=0;i<rings.length;i++){
                p[i]=ring(l,rings[i]);
                if(!l.arm && chest==null && rings[i]>8.5F)for(float[] xyz:p[i]){
                    var v=ArticulatedRig.ankle(new SaberRig.Point(xyz[0],xyz[1],xyz[2]),rings[i],
                            (float)Math.toDegrees(part.xRot),(float)Math.toDegrees(part.zRot));
                    xyz[0]=(float)v.x();xyz[1]=(float)v.y();xyz[2]=(float)v.z();
                }
                if(chest!=null)for(float[] xyz:p[i]){
                    var v=ArticulatedRig.spine(new SaberRig.Point(xyz[0],xyz[1],xyz[2]),chest,rings[i]);
                    xyz[0]=(float)v.x();xyz[1]=(float)v.y();xyz[2]=(float)v.z();
                }
            }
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
        float end=l.arm?11:12;
        float bend=ArticulatedRig.bend(t,end);
        float wristWeight=l.arm?ArticulatedRig.twist(t):0;
        float x=l.bendX*bend,z=l.bendZ*bend;
        float y=l.y+t+(t==0?-l.inflate:t==12?l.inflate:0);
        float half=l.width*.5f+l.inflate, depth=2+l.inflate;
        float center=l.x+l.width*.5f+x;
        // The middle rings follow the upper/lower bone direction. The outer
        // ends preserve the vanilla attachment positions. Wrist twist is
        // centred on the hand, not on the shoulder or the held item.
        float slope=ArticulatedRig.slope(t,end);
        float sx=l.bendX*slope,sz=l.bendZ*slope;
        float length=(float)Math.sqrt(1+sx*sx+sz*sz);
        float angle=l.wrist*wristWeight;
        float c=(float)Math.cos(angle),s=(float)Math.sin(angle);
        float[][] corners={{-half,-depth},{half,-depth},{half,depth},{-half,depth}};
        float[][] result=new float[4][3];
        for(int i=0;i<4;i++){
            float dx=c*corners[i][0]+s*corners[i][1],dz=-s*corners[i][0]+c*corners[i][1];
            // Orthonormal cross section: rotate the ring to its tangent
            // instead of shearing it, avoiding pinched or enlarged joints.
            float dot=sx*dx+sz*dz;
            float correction=dot/(length*(length+1));
            result[i]=new float[]{center+dx-sx*correction,y-dot/length,z+dz-sz*correction};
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
