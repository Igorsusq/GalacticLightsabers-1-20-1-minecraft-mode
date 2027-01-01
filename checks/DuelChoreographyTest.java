package com.igorsusq.galacticlightsabers.combat;
public final class DuelChoreographyTest {
    public static void main(String[] args){
        for(var form:CombatForm.values()){
            int previous=0;
            java.util.Set<Integer> seen=new java.util.HashSet<>();
            for(int i=0;i<48;i++){
                int cut=DuelChoreography.nextCut(form,previous,i,false);
                assert cut>=1&&cut<=CombatForm.CUTS&&previous!=cut;
                assert form!=CombatForm.TERAS_KASI||cut%3==0;
                seen.add(cut);previous=cut;
                assert !DuelChoreography.bladeContact(form,cut,-1);
                assert !DuelChoreography.bladeContact(form,cut,form.duration(cut));
                assert DuelChoreography.bladeContact(form,cut,form.impact(cut))==(form!=CombatForm.TERAS_KASI);
            }
            assert seen.size()==(form==CombatForm.TERAS_KASI?4:12):form;
        }
        assert DuelChoreography.footwork(1.0,100,1,false).forward()<0;
        assert DuelChoreography.footwork(4,100,1,false).forward()>0;
        assert DuelChoreography.footwork(2.5,20,1,false).forward()<0;
        assert DuelChoreography.footwork(2.5,100,-1,false).lateral()<0;
        assert DuelChoreography.lunge(1,3,2.7)&&!DuelChoreography.lunge(3,3,2.7);
        var step=DuelChoreography.Step.STOP;
        for(int i=0;i<60;i++){
            var target=DuelChoreography.footwork(2.6,100,i<30?1:-1,false);
            var next=step.toward(target,.14F);
            assert Math.abs(next.forward()-step.forward())<=.141F;
            assert Math.abs(next.lateral()-step.lateral())<=.141F;
            step=next;
        }
        assert step.lateral()<0;
        for(double d=1.0;d<4;d+=.01){
            var a=DuelChoreography.footwork(d,100,1,false);
            var b=DuelChoreography.footwork(d+.01,100,1,false);
            assert Math.abs(a.forward()-b.forward())<.02;
            assert Math.abs(a.lateral()-b.lateral())<.02;
        }
        assert DuelChoreography.recovery(CombatForm.JUYO,1,false,0)<DuelChoreography.recovery(CombatForm.DJEM_SO,1,false,0);
        assert DuelChoreography.recovery(CombatForm.DJEM_SO,1,true,0)==2;
        assert DuelChoreography.attackStep(1,3,7,2.7,1).forward()>0;
        assert DuelChoreography.attackStep(6,3,7,1.4,1).forward()<0;
        assert DuelChoreography.turningRate(true,false)<DuelChoreography.turningRate(false,false);
        var jedi=DuelChoreography.FighterStyle.JEDI;
        var staff=DuelChoreography.FighterStyle.STAFF;
        var sith=DuelChoreography.FighterStyle.SITH;
        assert jedi.guard(false)==CombatForm.SORESU&&staff.guard(true)==CombatForm.STAFF&&sith.guard(false)==CombatForm.MAKASHI;
        assert staff.attack(true,2.8,.5F)==CombatForm.STAFF&&staff.attack(true,1.8,.1F)==CombatForm.TERAS_KASI;
        assert sith.attack(false,2.8,.5F)==CombatForm.VAAPAD&&sith.attack(false,2.8,.1F)==CombatForm.MAKASHI;
        assert jedi.guardChance(true)>staff.guardChance(true)&&staff.orbitSpeed()>sith.orbitSpeed();
        assert DuelChoreography.yieldLane(4,2,2,true,1,2);
        assert DuelChoreography.yieldLane(4,2,2,false,2,1);
        assert !DuelChoreography.yieldLane(4,2,2,false,1,2);
        assert !DuelChoreography.yieldLane(-4,2,2,true,1,2);
        assert !DuelChoreography.yieldLane(0,2,2,true,1,2);
        assert DuelChoreography.yieldLane(4,2,2,false,2,1,0);
        assert !DuelChoreography.yieldLane(4,2,2,false,2,1,20);
        assert DuelChoreography.yieldLane(4,2,2,false,1,2,20);
        assert DuelChoreography.yieldLane(4,2,2,true,1,2,0);
        assert !DuelChoreography.yieldLane(-4,2,2,true,1,2,20);
        System.out.println("Form-specific chains, contact timing and distance-aware footwork OK.");
    }
}
