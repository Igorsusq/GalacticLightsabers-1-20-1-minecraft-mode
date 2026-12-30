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
        System.out.println("Force cone: 4337 angle/range cases passed");
    }
}
