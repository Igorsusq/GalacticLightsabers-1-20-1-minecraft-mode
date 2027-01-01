package com.igorsusq.galacticlightsabers.entity;

import com.igorsusq.galacticlightsabers.combat.CombatForm;
import static com.igorsusq.galacticlightsabers.entity.TrainingPlan.Action.*;

public class TrainingFormsTest {
    public static void main(String[] args) {
        for(var form:CombatForm.values()) {
            var clock=new com.igorsusq.galacticlightsabers.combat.StrikeClock();
            int start=0;
            for(int cut=1;cut<=12;cut++) {
                assert clock.begin(start,form)==cut;
                for(int i=0;i<form.duration(cut);i++) {
                    assert clock.begin(start+i,form)==0;
                    assert clock.consume(start+i)==(i==form.impact(cut));
                    assert !clock.consume(start+i);
                }
                start+=form.duration(cut);
            }
            assert clock.begin(start,form)==1;
            clock.cancel();
            assert !clock.consume(start+form.impact(1));
            assert clock.begin(start+form.duration(1)-1,form)==0;
            assert clock.begin(start+form.duration(1),form)==1;
            clock=new com.igorsusq.galacticlightsabers.combat.StrikeClock();
            for(int i=0;i<5;i++) assert clock.begin(30*i,form)==1+3*(i%4);
            clock.parry(121);
            assert clock.begin(121,form)==0;
            assert clock.begin(132,form)==8;
            assert clock.begin(144,form)==9;
            clock.parry(145);
            assert clock.begin(165,form)==10;
            var counter=new TrainingPlan(form);
            assert counter.decide(100,2,true,true,false,false,.01F)==GUARD;
            counter.parry(101);
            assert counter.decide(102,2,true,true,false,false,.01F)==GUARD;
            assert counter.decide(105,2,true,true,false,false,.01F)==WINDUP;
            assert counter.cut()==7;
            for(int j=1;j<=form.impact(7);j++)
                assert counter.decide(105+j,2,true,true,false,false,.01F)==(j==form.impact(7)?HIT:WAIT);
            var recovery=new TrainingPlan(form);
            assert recovery.decide(100,2,true,false,false,false,.99F)==WINDUP;
            for(int i=1;i<form.duration(1);i++)
                assert recovery.decide(100+i,2,true,false,false,true,.99F)==(i==form.impact(1)?HIT:WAIT);
            var tactics=new TrainingPlan(form);
            assert tactics.decide(35,3,true,false,true,false,.99F,-1,100,false,true)==PUSH_START;
            for(int t=36;t<=42;t++) {
                var a=tactics.decide(t,3,true,false,true,false,.99F,2,100,false,true);
                assert a==(t==39?PUSH_HIT:PUSH_HOLD) : a;
            }
            assert tactics.decide(43,3,true,false,true,false,.99F,2,100,false,true)==WAIT;
            assert tactics.decide(44,8,true,false,false,false,.99F,2,100,false,true)==GUARD;
            assert tactics.decide(45,8,true,false,false,false,.01F,4,75,true,true)==WAIT;
            assert tactics.decide(46,8,true,false,false,false,.01F,3,75,false,true)==GUARD;
            assert tactics.decide(47,8,true,false,false,false,.01F,2,0,true,true)==GUARD;
            assert tactics.decide(48,4,true,false,true,false,.99F,-1,100,false,true)!=PUSH_START;
            assert tactics.decide(70,8,true,false,false,false,.01F,8,0,true,true)==RETREAT;
            for(int t=71;t<82;t++)assert tactics.decide(t,8,true,false,false,false,.99F,1,16,true,true)==RETREAT;
            assert tactics.decide(82,8,true,false,false,false,.99F,1,48,false,true)==GUARD;
            assert tactics.decide(155,3,true,false,true,false,.99F,-1,100,false,true)==PUSH_START;
            tactics.stagger(156);
            assert !tactics.pushing();
            assert tactics.decide(159,3,true,false,true,false,.99F,-1,100,false,true)!=PUSH_HIT;
            var noOverlap=new TrainingPlan(form);
            assert noOverlap.decide(100,2,true,false,false,false,.99F,-1,100,false,true)==WINDUP;
            for(int i=1;i<form.duration(1);i++){
                var a=noOverlap.decide(100+i,2,true,false,true,false,.99F,2,100,false,true);
                assert a==(i==form.impact(1)?HIT:WAIT);
            }
            var plan=new TrainingPlan(form);
            int windup=-1, consecutive=0, guard=0, hits=0;
            for(int t=0;t<1200;t++) {
                var action=plan.decide(t,2.1,true,true,false,false,.96F);
                if(action==WINDUP) {
                    assert windup<0;
                    windup=t;
                    assert ++consecutive<=form.burst();
                } else if(action==HIT) {
                    assert windup>=0 && t-windup==form.impact(plan.cut());
                    assert form.impact(plan.cut())<form.duration(plan.cut());
                    hits++;
                    windup=-1;
                } else if(action==GUARD) {
                    consecutive=0;
                    guard++;
                }
            }
            assert hits>10 && guard>0;
            plan=new TrainingPlan(form);
            assert plan.decide(100,2,true,false,false,false,.99F)==WINDUP;
            plan.stagger(101);
            for(int t=102;t<112;t++) assert plan.decide(t,2,true,false,false,false,.99F)!=HIT;
        }
        System.out.println("All trainer forms: contact, attack recovery, lightning guard/rearm, depleted retreat and push cooldown OK");
    }
}
