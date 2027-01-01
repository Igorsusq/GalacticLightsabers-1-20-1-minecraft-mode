package com.igorsusq.galacticlightsabers.combat;

/** Stable network IDs and bounded motion for the optional tactical actions. */
public final class TechniqueRules {
    public static final int NONE=0, FEINT=1, LEFT=2, RIGHT=3, BACK=4, LEAP=5, OFFHAND=6;
    private TechniqueRules(){}
    public static boolean valid(int kind){return kind>=FEINT&&kind<=LEAP;}
    public static int duration(int kind){return kind==FEINT?7:kind==LEAP?15:valid(kind)?10:0;}
    public static int cost(int kind){return kind==FEINT?7:kind==LEAP?24:valid(kind)?15:0;}
    public static int cooldown(int kind){return kind==FEINT?18:kind==LEAP?48:valid(kind)?30:0;}
    public static int side(int kind){return kind==LEFT?-1:kind==RIGHT?1:0;}
    public static float motion(int kind,float elapsed){
        int duration=duration(kind);
        if(duration==0||elapsed<0||elapsed>=duration)return 0;
        float t=elapsed/duration;
        return (float)Math.sin(Math.PI*t);
    }
    public static boolean canLeap(CombatForm form){return form==CombatForm.ATARU;}
}
