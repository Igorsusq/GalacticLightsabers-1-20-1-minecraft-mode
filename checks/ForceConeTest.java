package com.igorsusq.galacticlightsabers.combat;
public final class ForceConeTest {
    private static boolean hit(double distance,double degrees){
        return ForceConeRules.contains(distance*distance,distance*Math.cos(Math.toRadians(degrees)),12);
    }
    private static void expect(boolean v,boolean want){if(v!=want)throw new AssertionError();}
    public static void main(String[] args){
        for(int d=1;d<=12;d++)for(int a=-180;a<=180;a++)expect(hit(d,a),Math.abs(a)<=20);
        expect(hit(12.01,0),false);expect(hit(0,0),false);expect(hit(12,20.01),false);
        expect(hit(12,19.99),true);expect(hit(3,180),false);
        for(int d=1;d<=8;d++)for(int a=-180;a<=180;a++){
            expect(ForceConeRules.pushStrength(d,Math.cos(Math.toRadians(a)))>0,Math.abs(a)<=15);
            expect(ForceConeRules.radialStrength(d,0)>0,true);
        }
        expect(ForceConeRules.pushStrength(8.01,1)>0,false);
        expect(ForceConeRules.radialStrength(5,2.51)>0,false);
        expect(ForceConeRules.radialStrength(5,-2.51)>0,false);
        expect(ForceConeRules.radialStrength(5,2.5)>0,true);
        assert ForceConeRules.DASH_DISTANCE==5;
        assert ForceConeRules.movementSteps(5)==25;
        assert ForceConeRules.pullDistance(1.9)==0;
        assert ForceConeRules.pullDistance(2)==0;
        assert ForceConeRules.pullDistance(2.1)>.09&&ForceConeRules.pullDistance(2.1)<.11;
        for(double distance=2;distance<=10;distance+=.25)assert Math.abs(distance-ForceConeRules.pullDistance(distance)-2)<1e-8;
        assert ForceConeRules.pullDistance(10.01)==0;
        System.out.println("Force: 40-degree lightning, 30-degree push, 360-degree radial push, 5-block dash, 2-block pull checks passed");
    }
}
