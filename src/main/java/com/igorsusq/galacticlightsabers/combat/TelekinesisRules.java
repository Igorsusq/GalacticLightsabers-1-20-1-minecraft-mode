package com.igorsusq.galacticlightsabers.combat;

/** Shared deterministic limits and compact offsets; no Minecraft dependencies. */
public final class TelekinesisRules {
    public static final int MAX_BLOCKS=7, MAX_HOLD=240, MAX_FLIGHT=28, GATHER_TICKS=14;
    public static final double REACH=12, SPEED=1.35, RADIUS=1.08;
    private static final double[][] OFFSETS={
        {0,0,0},{.53,.08,.08},{-.51,-.08,-.06},{.05,.51,-.08},
        {-.04,-.48,.06},{.10,.04,.48},{-.08,.06,-.49}
    };
    public static double offset(int i,int axis){return OFFSETS[i][axis];}
    public static float damage(int count){return count<=0?0:4+Math.min(MAX_BLOCKS,count);}
    public static double gather(double age,int index){
        double t=Math.max(0,Math.min(1,(age-index*.65)/GATHER_TICKS));
        return t*t*(3-2*t);
    }
    public static int steps(double distance){return Math.max(1,(int)Math.ceil(distance/.27));}
    private TelekinesisRules(){}
}
