package com.igorsusq.galacticlightsabers.client;

/** The age is measured in game ticks; each deposited point has its own birth time. */
final class HeatMath {
    static final int LIFE=180; // 9 seconds: scorch marks should fade during the duel, not remain for minutes.
    record Glow(double radius,int rgb,int alpha,int light){}
    static Glow at(double age){
        double t=Math.max(0,Math.min(1,age/LIFE));
        double remaining=1-t;
        double hot=Math.pow(remaining,2.1);
        int red=(int)(105+150*hot),green=(int)(12+226*Math.pow(remaining,3)),blue=(int)(5+114*Math.pow(remaining,5));
        return new Glow(.044*Math.pow(remaining,.82),(red<<16)|(green<<8)|blue,
                (int)Math.ceil(205*Math.pow(remaining,1.65)),(int)Math.round(4*hot));
    }
    static int steps(double distance,double spacing,int limit){
        return Math.max(1,Math.min(limit,(int)Math.ceil(distance/spacing)));
    }
    private HeatMath(){}
}
