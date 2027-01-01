package com.igorsusq.galacticlightsabers.combat;
public class SaberThrowTest{
    public static void main(String[] args){
        assert !SaberThrowRules.returnNow(1,1,false);
        assert SaberThrowRules.returnNow(1,1,true);
        assert SaberThrowRules.returnNow(SaberThrowRules.OUTBOUND_TICKS,1,false);
        assert SaberThrowRules.returnNow(1,SaberThrowRules.REACH,false);
        assert SaberThrowRules.MAX_TICKS>SaberThrowRules.OUTBOUND_TICKS;
        assert SaberThrowRules.steps(SaberThrowRules.RETURN_SPEED)>=8;
        assert SaberThrowRules.steps(100)==16;
        assert SaberThrowRules.damage(true,false)>SaberThrowRules.damage(false,false);
        assert SaberThrowRules.damage(0,false)==0;
        assert SaberThrowRules.damage(0,true)==0;
        assert SaberThrowRules.damage(1,false)==7F;
        assert SaberThrowRules.damage(2,false)==9F;
        assert SaberThrowRules.damage(1,true)<SaberThrowRules.damage(2,true);
        assert SaberThrowRules.impactRadius(0)==0;
        assert SaberThrowRules.impactRadius(2)>SaberThrowRules.impactRadius(1);
        assert SaberThrowRules.damage(false,true)<SaberThrowRules.damage(false,false);
        assert GuardRules.cost(CombatForm.STAFF)<GuardRules.cost(CombatForm.SHII_CHO);
        assert GuardRules.canParry(CombatForm.JAR_KAI,4,50,null);
        assert !GuardRules.canParry(CombatForm.SHII_CHO,4,50,null);
        System.out.println("Saber throw range, return, collision steps, cooldown, dual/staff guard OK");
    }
}
