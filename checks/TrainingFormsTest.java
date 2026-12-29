package com.igorsusq.galacticlightsabers.entity;

import com.igorsusq.galacticlightsabers.combat.CombatForm;
import static com.igorsusq.galacticlightsabers.entity.TrainingPlan.Action.*;

public class TrainingFormsTest {
    public static void main(String[] args) {
        for(var form:CombatForm.values()) {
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
        System.out.println("All trainer forms: contact, guard cadence, attack limit and stagger OK");
    }
}
