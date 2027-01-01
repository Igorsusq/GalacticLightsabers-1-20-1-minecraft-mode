package com.igorsusq.galacticlightsabers.combat;

/** Scalar cone geometry, independent of Minecraft so it can be regression-tested. */
public final class ForceConeRules {
    private static final double COS20=Math.cos(Math.toRadians(20));
    public static final double PUSH_HALF_ANGLE=30, PUSH_REACH=5, RADIAL_REACH=8, SPEED=.5, RADIAL_HALF_HEIGHT=2.5;
    public static final double DASH_DISTANCE=5, PULL_STOP=3, PULL_REACH=8;
    private static final double COS_PUSH=Math.cos(Math.toRadians(PUSH_HALF_ANGLE));
    public static double pushStrength(double distance,double alignment){
        if(!Double.isFinite(distance)||!Double.isFinite(alignment)||distance<=0||distance>PUSH_REACH||alignment+1e-9<COS_PUSH)return 0;
        return 1.65-.1*distance;
    }
    public static double radialStrength(double distance,double vertical){
        if(!Double.isFinite(vertical)||Math.abs(vertical)>RADIAL_HALF_HEIGHT)return 0;
        return distance>0&&distance<=RADIAL_REACH?1.65-.1*distance:0;
    }
    public static double pullDistance(double distance){
        return Double.isFinite(distance)&&distance<=PULL_REACH?Math.max(0,distance-PULL_STOP):0;
    }
    /** Normalized geometric decay. The final tick consumes the full remainder. */
    public static double motionFraction(int ticksLeft){
        return .5/(1-Math.pow(.5,ticksLeft));
    }
    public static int movementSteps(double distance){
        return Math.max(1,(int)Math.ceil(Math.max(0,distance)/.20));
    }
    private ForceConeRules(){}
    public static boolean contains(double distanceSquared,double forwardProjection,double reach){
        return Double.isFinite(distanceSquared)&&Double.isFinite(forwardProjection)
                && distanceSquared>1e-8 && distanceSquared<=reach*reach
                && forwardProjection>0 && forwardProjection+1e-9>=Math.sqrt(distanceSquared)*COS20;
    }
}
