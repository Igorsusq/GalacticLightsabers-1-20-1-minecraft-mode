package com.igorsusq.galacticlightsabers.combat;

/** Scalar cone geometry, independent of Minecraft so it can be regression-tested. */
public final class ForceConeRules {
    private static final double COS20=Math.cos(Math.toRadians(20));
    private ForceConeRules(){}
    public static boolean contains(double distanceSquared,double forwardProjection,double reach){
        return Double.isFinite(distanceSquared)&&Double.isFinite(forwardProjection)
                && distanceSquared>1e-8 && distanceSquared<=reach*reach
                && forwardProjection>0 && forwardProjection+1e-9>=Math.sqrt(distanceSquared)*COS20;
    }
}
