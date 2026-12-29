package com.igorsusq.galacticlightsabers.combat;

public class GuardTest {
    public static void main(String[] args) {
        for (int yaw = -360; yaw <= 360; yaw += 30) {
            for (int offset=-180;offset<=180;offset++) {
                if (Math.abs(offset)==60) continue;
                double direction=Math.toRadians(yaw+offset);
                assert GuardRules.inFront(yaw,-Math.sin(direction),Math.cos(direction)) == (Math.abs(offset)<60);
            }
        }
        assert !GuardRules.inFront(0,0,0);
        for(int t=0;t<10;t++) assert GuardRules.canParry(t,50,null)==(t<4);
        assert !GuardRules.canParry(1,69,50L);
        assert GuardRules.canParry(0,70,50L);
        assert GuardRules.pushStrength(1,1)>GuardRules.pushStrength(8,1);
        assert GuardRules.pushStrength(8,1)>0;
        assert GuardRules.pushStrength(8.01,1)==0;
        assert GuardRules.pushStrength(4,.80)==0;
        assert GuardRules.pushStrength(4,.83)>0;
        assert GuardRules.pushStrength(4,-1)==0;
        assert GuardRules.reducedDamage(10)==3.5F;
        System.out.println("Guard sector, 4-tick window, 20-tick cooldown and blocked damage OK");
    }
}

