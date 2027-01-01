package com.igorsusq.galacticlightsabers.combat;

public class GuardTest {
    public static void main(String[] args) {
        assert GuardRules.bindRange(4,15,100)&&!GuardRules.bindRange(4,14,100);
        assert !GuardRules.bindRange(0,100,100)&&!GuardRules.bindRange(10,100,100);
        assert GuardRules.pressure(2)==0&&GuardRules.pressure(15)==0;
        assert GuardRules.pressure(9)>GuardRules.pressure(5);
        assert GuardRules.outcome(100,0,100,0)==0;
        assert GuardRules.outcome(60,GuardRules.pressure(9),90,0)==1;
        for(int a=0;a<=100;a++)for(int b=0;b<=100;b++){
            int x=GuardRules.outcome(a,22,b,17);
            assert x==-GuardRules.outcome(b,17,a,22);
        }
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
        assert GuardRules.pushStrength(1,1)>GuardRules.pushStrength(5,1);
        assert GuardRules.pushStrength(5,1)>0;
        assert GuardRules.pushStrength(5.01,1)==0;
        assert GuardRules.pushStrength(4,.80)==0;
        assert GuardRules.pushStrength(4,.97)>0;
        assert GuardRules.pushStrength(4,-1)==0;
        assert GuardRules.boostPush(0)==0;
        assert GuardRules.boostPush(GuardRules.pushStrength(5.01,1))==0;
        assert GuardRules.boostPush(GuardRules.pushStrength(4,.80))==0;
        for(int d=1;d<=5;d++) {
            double base=GuardRules.pushStrength(d,1);
            assert Math.abs(GuardRules.boostPush(base)-base-.30)<1e-9;
        }
        // Six air ticks and a grounded tail approximate typical extra movement.
        // Real movement depends on resistance, terrain and collision.
        double extra=.30, distance=0;
        for(int tick=0;tick<6;tick++){distance+=extra;extra*=.91;}
        distance+=extra/(1-.546);
        assert distance>=1.5 && distance<=2;
        assert Math.abs(GuardRules.boostPush(.95)-1.25)<1e-9;
        assert GuardRules.reducedDamage(10,25)==0;
        assert GuardRules.reducedDamage(10,0)==8;
        assert GuardRules.success(1,.90F);
        assert GuardRules.success(0,.299F) && !GuardRules.success(0,.30F);
        assert GuardRules.recover(0,true)==0 && GuardRules.recover(0,false)==4 && GuardRules.recover(99,false)==100;
        System.out.println("Guard sector, 4-tick window, 20-tick cooldown and blocked damage OK");
    }
}


