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
        System.out.println("Form-specific chains, contact timing and distance-aware footwork OK.");
    }
}
