package com.igorsusq.galacticlightsabers.combat;
public final class FactionTest {
    public static void main(String[] args){
        for(int a=-1;a<=3;a++)for(int b=-1;b<=3;b++){
            boolean expected=a==1&&b==2||a==2&&b==1;
            assert FactionRules.hostile(a,b)==expected;
            assert FactionRules.hostile(a,b)==FactionRules.hostile(b,a);
        }
        assert CombatForm.effective(CombatForm.TERAS_KASI,false,true)==CombatForm.TERAS_KASI;
        System.out.println("Faction hostility symmetry, neutral/same-side safety and Teras Kasi selection OK");
    }
}
