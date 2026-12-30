package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.combat.CombatForm;
import java.util.HashSet;
import java.util.Random;

public class FormsTest {
    public static void main(String[] args) {
        assert CombatForm.effective(CombatForm.JAR_KAI,true,false)==CombatForm.JAR_KAI;
        assert CombatForm.effective(CombatForm.JAR_KAI,false,false)==CombatForm.MAKASHI;
        assert CombatForm.effective(CombatForm.SHII_CHO,false,true)==CombatForm.STAFF;
        var ready = new HashSet<CombatPose.Stance>();
        var guards = new HashSet<CombatPose.Stance>();
        for (var form : CombatForm.values()) {
            assert ready.add(FormMotion.ready(form));
            assert guards.add(FormMotion.guard(form));
            for (int cut=1; cut<=12; cut++) {
                float contact = (float)form.impact(cut)/form.duration(cut);
                float previous=0;
                for(int phase=0;phase<=100;phase++){
                    float warped=FormMotion.tempo(form,phase/100F,contact);
                    assert warped>=previous-1e-6&&warped<=1.00001F;previous=warped;
                }
                assert Math.abs(FormMotion.tempo(form,contact,contact)-contact)<.00001;
                assert FormMotion.attack(form,cut,0,contact).equals(CombatPose.Arc.REST)
                        || close(FormMotion.attack(form,cut,0,contact),CombatPose.Arc.REST);
                assert close(FormMotion.attack(form,cut,1,contact),CombatPose.Arc.REST);
                assert FormMotion.attack(form,cut,contact,contact).reach() > .4F;
            }
        }
        // Every form offers a different trajectory for each of the twelve strikes.
        var paths = new HashSet<String>();
        for(int cut=1;cut<=12;cut++) {
            for(var form: CombatForm.values()) for(int variant=0;variant<3;variant++) {
                var path = new StringBuilder();
                for(int i=1;i<12;i++)
                    path.append(FormMotion.attack(form,cut,i/12F,(float)form.impact(cut)/form.duration(cut),variant));
                assert paths.add(path.toString());
            }
        }
        var poses=new HashSet<String>();
        for(var form:CombatForm.values()){
            var f=SaberRig.solve(CombatPose.Arc.REST,FormMotion.ready(form),
                    form.oneHanded()?0:1,0,0,0,0,0);
            assert poses.add(f.main().toString()+f.axis()+f.turn());
            float contact=(float)form.impact(1)/form.duration(1);
            var wind=SaberRig.solve(FormMotion.attack(form,1,contact*.48F,contact,1),
                    FormMotion.ready(form),form.oneHanded()?0:1,0,0,0,0,0);
            var finish=SaberRig.solve(FormMotion.attack(form,1,contact+(1-contact)*.56F,contact,1),
                    FormMotion.ready(form),form.oneHanded()?0:1,0,0,0,0,0);
            assert wind.hand().sub(finish.hand()).length()>.15 : form;
        }
        var styles=new HashSet<String>();
        for(var form:CombatForm.values())for(boolean parry:new boolean[]{false,true}){
            String signature=FormMotion.reaction(form,parry,0).toString();
            assert styles.add(signature):form;
        }
        var reactions=new HashSet<String>();
        for(int side:new int[]{-1,1}) for(int height:new int[]{-1,1}){
            var f=SaberRig.solve(CombatPose.Arc.REST,FormMotion.guard(CombatForm.SHII_CHO),
                    1,1,1,0,0,0,side,height*.65F);
            assert reactions.add(f.axis().toString());
        }
        var p = new CombatPose();
        p.setForm(CombatForm.MAKASHI);
        for(int i=0;i<10;i++) p.tick(false,-1);
        assert p.grip(1)==0;
        p.tick(false,0);
        for(int i=1;i<=2;i++) p.tick(false,i);
        assert p.arc(0).reach()>.99F && Math.abs(p.arc(0).side())<.15F;
        p.tick(false,-1,true,-1);
        assert p.clip()==CombatPose.IDLE;
        p.tick(true,-1);
        p.guardImpact(true);
        p.tick(true,-1);
        assert p.recoil(1)==1F;
        for(int i=0;i<5;i++) p.tick(true,-1);
        assert p.recoil(1)==0;
        p.tick(false,-1);
        p.guardImpact(true);
        p.tick(false,-1);
        assert p.recoil(1)==1F;
        for(int i=0;i<4;i++) p.tick(false,-1);
        assert p.recoil(1)==0;
        var staffBlock=new CombatPose();
        var staffParry=new CombatPose();
        for(var staff:new CombatPose[]{staffBlock,staffParry}){
            staff.setForm(CombatForm.STAFF);staff.setStaff(true);
            for(int i=0;i<16;i++)staff.tick(true,-1);
        }
        var rest=staffBlock.frame(1,0);
        staffBlock.guardImpact(false);staffParry.guardImpact(true);
        staffBlock.tick(true,-1);staffParry.tick(true,-1);
        var block=staffBlock.frame(1,0);var parry=staffParry.frame(1,0);
        assert block.axis().sub(rest.axis()).length()>.1;
        assert parry.axis().sub(block.axis()).length()>.15;
        for(int i=0;i<6;i++){staffBlock.tick(true,-1);staffParry.tick(true,-1);}
        assert staffBlock.recoil(1)==0&&staffParry.recoil(1)==0;
        var rng = new Random(17);
        var forms = CombatForm.values();
        for(int tick=0;tick<20000;tick++){
            var prev=p.frame(1,tick);
            if(rng.nextInt(8)==0) p.setForm(forms[rng.nextInt(forms.length)]);
            if(rng.nextInt(9)==0) p.guardImpact(rng.nextBoolean());
            int forced=rng.nextInt(6)==0 ? rng.nextInt(14)-1 : 0;
            p.tick(rng.nextInt(5)==0,-1,rng.nextBoolean(),forced);
            var now=p.frame(0,tick);
            check(prev.main(),now.main()); check(prev.blade(),now.blade());
            check(prev.support(),now.support());
            assert Math.abs(prev.turn()-now.turn())<.001 && Math.abs(prev.grip()-now.grip())<.001;
            for(int j=0;j<=4;j++) {
                var frame=p.frame(j/4F,tick+j/4F);
                var feet=p.feet(j/4F);
                assert Float.isFinite(feet.main().pitch()+feet.support().roll());
                for(var angle:new CombatPose.Angles[]{frame.main(),frame.support(),frame.blade()})
                    assert Float.isFinite(angle.pitch()+angle.yaw()+angle.roll());
            }
        }
        System.out.println("12 unique weapon profiles, 432 attack paths, guard reactions, cancellation and 20000 mixed ticks OK");
    }
    static boolean close(CombatPose.Arc a, CombatPose.Arc b) {
        return Math.abs(a.side()-b.side())<.001 && Math.abs(a.lift()-b.lift())<.001
                && Math.abs(a.reach()-b.reach())<.001 && Math.abs(a.wrist()-b.wrist())<.001
                && Math.abs(a.overhead()-b.overhead())<.001;
    }
    static void check(CombatPose.Angles a,CombatPose.Angles b){
        assert Math.abs(a.pitch()-b.pitch())<.001 && Math.abs(a.yaw()-b.yaw())<.001
            && Math.abs(a.roll()-b.roll())<.001 : a+" "+b;
    }
}

