package com.igorsusq.galacticlightsabers.combat;

/** Bounded deterministic flight rules, shared with the client animation. */
public final class SaberThrowRules {
    public static final int OUTBOUND_TICKS=14, MAX_TICKS=45, COOLDOWN=80;
    public static final double SPEED=1.05, RETURN_SPEED=1.55, REACH=14.7, CATCH_RADIUS=.85;
    private SaberThrowRules(){}
    public static boolean returnNow(int age,double traveled,boolean obstructed){
        return obstructed||age>=OUTBOUND_TICKS||traveled>=REACH;
    }
    public static int steps(double distance){return Math.max(1,Math.min(16,(int)Math.ceil(distance/.18)));}
    public static float damage(int blades,boolean returning){
        return (blades<=0?0F:blades==1?7F:9F)*(returning?.65F:1F);
    }
    public static float damage(boolean staff,boolean returning){return damage(staff?2:1,returning);}
    public static double impactRadius(int blades){
        return blades<=0?0:blades==1?.76:.92;
    }
    public static float spin(float age,boolean returning){return age*42F+(returning?8F:0);}
}
