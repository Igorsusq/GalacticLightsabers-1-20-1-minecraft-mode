package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.combat.CombatForm;
import static com.igorsusq.galacticlightsabers.client.CombatPose.*;
import static com.igorsusq.galacticlightsabers.client.SaberRig.*;
import static java.lang.Math.*;

/** Reconstruct the hilt from item JSON, vanilla transforms and the actual arm angles.
 * The check deliberately does not use the inverse solver for this reconstruction. */
public class RigTest {
    private static Point mirror(Point p,int hand) { return new Point(hand*p.x(),p.y(),p.z()); }
    private static Angles mirror(Angles a,int hand) { return new Angles(a.pitch(),hand*a.yaw(),hand*a.roll()); }
    private static Point item(Frame f,int hand,double y) {
        return new Point(0,(y-8)*.7,0).rx(-10).add(new Point(0,9.7,-.5))
                .rotate(mirror(f.blade(),hand)).add(mirror(f.itemOffset(),hand))
                .add(new Point(hand,2,-10)).ry(180).rx(-90)
                .rotate(mirror(f.main(),hand)).add(mirror(f.shoulder(),hand));
    }
    private static void grips(Frame f,int hand) {
        assert abs(f.elbowMain().sub(f.shoulder()).length()-5.8)<.001;
        assert abs(f.elbowMain().sub(f.hand()).length()-5.8)<.001;
        Point supportHand=new Point(1,SECOND,0).rotate(f.support()).add(f.supportShoulder());
        assert abs(f.elbowSupport().sub(f.supportShoulder()).length()-5.8)<.001;
        assert abs(f.elbowSupport().sub(supportHand).length()-5.8)<.001;
        Point primary = new Point(-hand,9,0).rotate(mirror(f.main(),hand)).add(mirror(f.shoulder(),hand));
        assert primary.sub(item(f,hand,-5.3)).length()<.001 : f;
        assert primary.sub(mirror(f.hand(),hand)).length()<.001;
        if(f.grip()==1) {
            Point support = new Point(hand,8.6,0).rotate(mirror(f.support(),hand)).add(mirror(f.supportShoulder(),hand));
            assert support.sub(item(f,hand,-10.3)).length()<.001 : f;
        }
        Point tip = item(f,hand,31.8);
        assert tip.sub(primary).unit().sub(mirror(f.axis(),hand)).length()<.001;
        assert tip.z()<primary.z() && primary.z()<-3 : f;
    }
    private static Point staffItem(Frame f,int hand,double y) {
        return new Point(0,(y-8)*.7,0).rx(-10).add(new Point(0,.5314398194563417,1.1166645340791215))
                .rotate(mirror(f.blade(),hand)).add(mirror(f.itemOffset(),hand))
                .add(new Point(hand,2,-10)).ry(180).rx(-90)
                .rotate(mirror(f.main(),hand)).add(mirror(f.shoulder(),hand));
    }
    private static void staffGrips(Frame f,int hand){
        Point primary=new Point(-hand,9,0).rotate(mirror(f.main(),hand)).add(mirror(f.shoulder(),hand));
        Point support=new Point(hand,SECOND,0).rotate(mirror(f.support(),hand)).add(mirror(f.supportShoulder(),hand));
        assert primary.sub(staffItem(f,hand,10.5)).length()<.001:f;
        assert support.sub(staffItem(f,hand,5.5)).length()<.001:f;
        Point front=staffItem(f,hand,31.8),rear=staffItem(f,hand,-15.8);
        assert front.sub(primary).unit().sub(mirror(f.axis(),hand)).length()<.001;
        assert rear.sub(primary).unit().add(mirror(f.axis(),hand)).length()<.001;
        assert abs(front.sub(rear).length()-47.6*.7)<.001;
    }
    public static void main(String[] args) {
        for(float end:new float[]{11,12}){
            assert ArticulatedRig.bend(0,end)==0&&ArticulatedRig.bend(end,end)==0;
            assert ArticulatedRig.bend(6,end)==1&&ArticulatedRig.slope(6,end)==0;
            for(float t=0;t<=12;t+=.05f){
                float a=ArticulatedRig.bend(t,end);
                assert a>=0&&a<=1;
                float numerical=(ArticulatedRig.bend(t+.001f,end)-ArticulatedRig.bend(t-.001f,end))/.002f;
                assert abs(numerical-ArticulatedRig.slope(t,end))<.003;
            }
        }
        assert ArticulatedRig.twist(0)==0&&ArticulatedRig.twist(11)==1;
        System.out.println("Rounded joint hinges, wrist anchors and continuous tangents verified");
        for(var form:new CombatForm[]{CombatForm.STAFF,CombatForm.JUYO}){
            for(int cut=1;cut<=CombatForm.CUTS;cut++){
                float contact=(float)form.impact(cut)/form.duration(cut);
                for(int step=0;step<=60;step++){
                    float t=step/60F;
                    Frame f=solve(FormMotion.attack(form,cut,t,contact),FormMotion.ready(form),1,0,0,t,0,0,0,0,true);
                    staffGrips(f,1);staffGrips(f,-1);
                }
            }
        }
        System.out.println("Staff: both grips and opposite blade axes verified");

        var styles=new java.util.HashSet<JointStyle>();
        for(var form:CombatForm.values()){
            var state=new CombatPose();
            state.setForm(form);
            var style=state.joints(0);
            assert style.elbow()>0 && style.wrist()>0 && style.knee()>0 && style.followThrough()>0;
            assert styles.add(style):form;
        }
        assert styles.size()==CombatForm.values().length;
        var jump=new CombatPose();jump.setForm(CombatForm.ATARU);
        for(int i=0;i<5;i++)jump.tick(false,-1,true,0);
        jump.technique(5,0);var start=jump.feet(0);
        jump.technique(5,7);var apex=jump.feet(0);
        assert apex.main().pitch()<start.main().pitch()-45;
        assert apex.support().pitch()<start.support().pitch()-25;
        Frame aerial=jump.frame(0,0);
        assert jump.body(0,aerial).pitch()>aerial.lean()+15;
        jump.technique(5,18);
        assert abs(jump.feet(0).main().pitch()-start.main().pitch())<.01;
        for(var form:CombatForm.values())for(int cut=1;cut<=CombatForm.CUTS;cut++){
            float contact=(float)form.impact(cut)/form.duration(cut);
            var arc=FormMotion.attack(form,cut,contact,contact);
            var f=solve(arc,FormMotion.ready(form),form.oneHanded()?0:1,0,0,0,0,0,0,0,false,true);
            grips(f,1);grips(f,-1);
            assert f.shoulder().add(f.supportShoulder()).length()>.01;
        }
        for(float angle=-38;angle<=38;angle+=2){
            var chest=new Angles(angle,angle*.8F,-angle*.5F);
            for(float x:new float[]{-4.25F,4.25F})for(float z:new float[]{-2.25F,2.25F}){
                Point hip=new Point(x,12,z), shoulder=new Point(x,0,z);
                assert ArticulatedRig.spine(hip,chest,12).rotate(chest).sub(hip).length()<.00001;
                assert ArticulatedRig.spine(shoulder,chest,0).sub(shoulder).length()<.00001;
                for(float t=0;t<=12;t+=.25F){
                    Point l=ArticulatedRig.spine(new Point(x,t,z),chest,t);
                    Point r=ArticulatedRig.spine(new Point(-x,t,z),chest,t);
                    assert abs(l.sub(r).length()-2*abs(x))<.00001;
                }
            }
        }
        // Wound response propagates into the torso, not only the sword arm.
        var cleanPose=new CombatPose();var hurtPose=new CombatPose();var oppositePose=new CombatPose();
        cleanPose.setForm(CombatForm.SHIEN);hurtPose.setForm(CombatForm.SHIEN);oppositePose.setForm(CombatForm.SHIEN);
        for(int i=0;i<5;i++){cleanPose.tick(false,-1,true,0);hurtPose.tick(false,-1,true,0);oppositePose.tick(false,-1,true,0);}
        hurtPose.wound(1F);oppositePose.wound(-1F);
        for(int i=0;i<2;i++){cleanPose.tick(false,-1,true,0);hurtPose.tick(false,-1,true,0);oppositePose.tick(false,-1,true,0);}
        var cleanBody=cleanPose.body(0,cleanPose.frame(0,7));
        var hurtBody=hurtPose.body(0,hurtPose.frame(0,7));
        var oppositeBody=oppositePose.body(0,oppositePose.frame(0,7));
        float yawTorque=hurtBody.yaw()-cleanBody.yaw();
        float rollTorque=hurtBody.roll()-cleanBody.roll();
        float oppositeYaw=oppositeBody.yaw()-cleanBody.yaw();
        float oppositeRoll=oppositeBody.roll()-cleanBody.roll();
        var cleanFeet=cleanPose.feet(0);var hurtFeet=hurtPose.feet(0);var oppositeFeet=oppositePose.feet(0);
        float mainBrace=hurtFeet.main().yaw()-cleanFeet.main().yaw();
        float oppositeMainBrace=oppositeFeet.main().yaw()-cleanFeet.main().yaw();
        float supportBrace=hurtFeet.support().yaw()-cleanFeet.support().yaw();
        float oppositeSupportBrace=oppositeFeet.support().yaw()-cleanFeet.support().yaw();
        assert mainBrace*oppositeMainBrace<0 : hurtFeet;
        assert supportBrace*oppositeSupportBrace<0 : hurtFeet;
        System.out.println("impact delta yaw="+yawTorque+" roll="+rollTorque+" opposite yaw="+oppositeYaw+" roll="+oppositeRoll+" foot brace="+mainBrace+"/"+supportBrace);
        assert Math.abs(yawTorque)>.1F : hurtBody;
        assert Math.abs(rollTorque)>3 : hurtBody;
        assert yawTorque*oppositeYaw<0 : oppositeBody;
        assert rollTorque*oppositeRoll<0 : oppositeBody;
        for(int i=0;i<12;i++){hurtPose.tick(false,-1,true,0);oppositePose.tick(false,-1,true,0);}
        assert hurtPose.woundWeight(1)==0&&oppositePose.woundWeight(1)==0;
        System.out.println("Impact torque, mirrored hit direction and torso recovery verified");

        var duel=new CombatPose();duel.bind(true);
        for(int i=0;i<5;i++)duel.tick(false,-1,true,0);
        assert duel.pressure(1)==1;grips(duel.frame(1,5),1);
        duel.bind(false);duel.wound(-1);
        for(int i=0;i<11;i++){
            duel.tick(false,-1,true,0);
            if(i==1)assert duel.woundWeight(.6F)>.99F;
            grips(duel.frame(.5F,i),-1);
        }
        assert duel.pressure(1)==0&&duel.woundWeight(1)==0;
        System.out.println("Spine anchors, bind recovery and wound reaction OK");
        Point ankle=new Point(0,10,0),toe=new Point(0,12,-2);
        assert ArticulatedRig.ankle(ankle,10,15,-9).sub(ankle).length()<1e-6;
        assert ArticulatedRig.ankle(toe,8,15,-9).sub(toe).length()<1e-6;
        assert ArticulatedRig.ankle(toe,12,15,0).sub(ankle).rx(15).add(ankle).sub(toe).length()<1e-6;
        var staffPose=new CombatPose();
        staffPose.setForm(CombatForm.STAFF);
        staffPose.setStaff(true);
        for(int i=0;i<8;i++)staffPose.tick(false,-1,true,0);
        var readyStaff=staffPose.frame(1,8);
        assert staffItem(readyStaff,1,-15.8).z()<0 : readyStaff;
        for(int cut=1;cut<=CombatForm.CUTS;cut++){
            Arc previous=staffPose.arc(1);
            staffPose.tick(false,-1,true,cut);
            assert abs(previous.side()-staffPose.arc(0).side())<.0001;
            for(int i=0;i<=CombatForm.STAFF.impact(cut);i++){
                if(i>0)staffPose.tick(false,-1,true,0);
                for(float pt:new float[]{0,.25F,.5F,.75F,1}){
                    var pose=staffPose.frame(pt,i+pt);
                    staffGrips(pose,1);staffGrips(pose,-1);
                }
            }
            assert staffPose.arc(0).focus()>.999F;
        }
        System.out.println("Ankle pivot, staff clearance and chained contact verified");
        int count=0;
        double miss=0,back=-99;
        for(var form:CombatForm.values()) {
            int left=0,right=0;
            for(int cut=1;cut<=CombatForm.CUTS;cut++) {
                float contact=(float)form.impact(cut)/form.duration(cut);
                for(int variant=0;variant<3;variant++) for(int step=0;step<=60;step++) {
                    float t=step/60F;
                    Arc arc=FormMotion.attack(form,cut,t,contact,variant);
                    for(int h=0;h<=1;h++){
                        Frame frame=solve(arc,FormMotion.ready(form),h,0,0,t,0,0);
                        grips(frame,1); grips(frame,-1); count+=2;
                        Point butt=item(frame,1,-13).ry(-frame.turn());
                        back=max(back,butt.z());
                        if(h==1 && t<contact) {
                            if(item(frame,1,31.8).x()>7) left++;
                            if(item(frame,1,31.8).x()<-7) right++;
                        }
                    }
                }
                for(int yaw:new int[]{-30,0,30}) for(int pitch:new int[]{-30,0,30}) {
                    Frame f=solve(FormMotion.attack(form,cut,contact,contact),FormMotion.ready(form),
                            form.oneHanded()?0:1,0,0,0,yaw,pitch);
                    grips(f,1); grips(f,-1); count+=2;
                    Point centre=new Point(0,0,-29).rx(pitch).ry(yaw);
                    Point blade=item(f,1,31.8).sub(f.hand()).unit();
                    Point toCentre=centre.sub(f.hand());
                    miss=max(miss,toCentre.sub(blade.mul(toCentre.dot(blade))).length());
                }
            }
            assert left>0 && right>0 : form;
            for(boolean parry:new boolean[]{false,true})for(int line=0;line<4;line++){
                float r=parry?1F:.55F;
                var reaction=FormMotion.reaction(form,parry,line);
                Frame f=solve(Arc.REST,FormMotion.guard(form),form.oneHanded()?0:1,1,r,0,0,0,reaction.side()*r,reaction.lift()*r);
                grips(f,1); grips(f,-1); count+=2;
            }
        }
        System.out.println("Grip and blade checks: "+count+" samples, max aim offset "+miss+" px, rear limit "+back+" px");
        assert miss<.5;
        assert back< -1.95;
    }
}
