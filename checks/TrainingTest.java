package com.igorsusq.galacticlightsabers.entity;

import java.util.EnumSet;
import static com.igorsusq.galacticlightsabers.entity.TrainingPlan.Action.*;

public class TrainingTest {
    public static void main(String[] args) {
        var plan = new TrainingPlan();
        assert plan.decide(1,8,true,false,false,false,.6F)==APPROACH;
        assert plan.decide(2,2,false,false,false,false,.6F)==APPROACH;
        assert plan.decide(3,1,true,false,false,false,.6F)==RETREAT;
        var seen=EnumSet.noneOf(TrainingPlan.Action.class);
        int start=0, attacks=0, hits=0;
        for(int tick=4;tick<600;tick++) {
            var a=plan.decide(tick,2.1,true,true,false,false,.8F);
            seen.add(a);
            if(a==WINDUP) {
                start=tick;
                assert plan.cut()==(attacks++%12)+1;
            }
            if(a==HIT) {
                assert tick-start==(plan.cut()%3==0?3:2);
                hits++;
            }
        }
        assert hits>=20 && hits<=attacks && seen.contains(GUARD) && seen.contains(SIDESTEP);
        plan = new TrainingPlan();
        assert plan.decide(13,2,true,false,false,false,.9F)==WINDUP;
        assert plan.decide(16,3.8,true,false,false,false,.9F)==WAIT;
        assert plan.decide(40,2,true,false,false,false,.9F)==WINDUP;
        plan.stagger(41);
        assert plan.decide(43,2,true,false,false,false,.9F)!=HIT;
        assert plan.decide(55,2,true,true,false,false,.2F)==GUARD;
        plan=new TrainingPlan();
        assert plan.decide(2,6,true,false,false,true,.2F)==GUARD;
        assert plan.decide(15,2,true,true,false,false,.2F)==SIDESTEP;
        assert plan.decide(16,2,true,true,false,false,.2F)==WINDUP;
        System.out.println("Trainer: 12 strikes, guard, movement, missed hits and stagger OK");
    }
}

