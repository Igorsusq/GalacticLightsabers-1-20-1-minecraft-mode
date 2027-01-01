package com.igorsusq.galacticlightsabers.combat;

/** Stable network IDs and bounded motion for the optional tactical actions. */
public final class TechniqueRules {
    public static final int NONE=0, FEINT=1, LEFT=2, RIGHT=3, BACK=4, LEAP=5, OFFHAND=6, FLIP=7, FORWARD=8, SPECIAL=9;
    private TechniqueRules(){}
    public static boolean aimedReflection(float roll){return roll>=0 && roll<.70F;}
    public static int bindPressure(int previous,int a,int b,int bonusA,int bonusB){
        return Math.max(-36,Math.min(36,previous+(a-b)/15+(bonusA-bonusB)/8));
    }
    public static double attackScale(double horizontal){
        return horizontal > 0 ? Math.min(.035, .012 / horizontal) : 0;
    }
    public static int specialCost(CombatForm form, boolean counter){
        if(counter)return 12;
        return switch(form){
            case STAFF, DJEM_SO, JAR_KAI, TERAS_KASI -> 34;
            case MAKASHI, VAAPAD, ATARU -> 28;
            default -> 22;
        };
    }
    public static int specialCooldown(CombatForm form, boolean counter){
        return counter ? 24 : specialCost(form,false)*2;
    }
    public static boolean riposteWindow(long elapsed){return elapsed>=0&&elapsed<14;}
    public static boolean valid(int kind){return kind>=FEINT&&kind<=LEAP||kind==FLIP||kind==FORWARD;}
    public static int duration(int kind){return kind==FEINT?7:isLeap(kind)?18:valid(kind)?14:0;}
    public static int cost(int kind){return kind==FEINT?7:kind==FLIP?28:kind==LEAP?24:valid(kind)?15:0;}
    public static int cooldown(int kind){return kind==FEINT?18:isLeap(kind)?48:valid(kind)?30:0;}
    public static boolean isLeap(int kind){return kind==LEAP||kind==FLIP;}
    // A regular leap accepts one attack on the ascent; a flip does not.
    public static boolean aerialWindow(int kind,int elapsed){return kind==LEAP&&elapsed>=3&&elapsed<=10;}
    public static boolean landingWindow(int kind,int elapsed){
        int end=duration(FLIP);
        return kind==FLIP&&elapsed>=end&&elapsed<end+8;
    }
    public static float flipAngle(float elapsed){
        return 360*smooth((elapsed-3)/12F);
    }
    public static int side(int kind){return kind==LEFT?-1:kind==RIGHT?1:0;}
    public static float motion(int kind,float elapsed){
        int duration=duration(kind);
        if(duration==0||elapsed<0||elapsed>=duration)return 0;
        float t=elapsed/duration;
        float wave=(float)Math.sin(Math.PI*t);
        return wave*wave;
    }
    /** Smooth acceleration and braking, in blocks/tick. No impulse on the first or last tick. */
    public static double speed(int kind,float elapsed){
        if(kind!=LEFT&&kind!=RIGHT&&kind!=BACK&&!isLeap(kind))return 0;
        float w=motion(kind,elapsed);
        if(isLeap(kind)){
            float t=elapsed/duration(kind);
            // Fast takeoff then a long, controlled brake; keep normal evades unchanged.
            return (kind==FLIP?.52:.61)*smooth(t/.19F)*smooth((1-t)/.55F);
        }
        return (kind==BACK?.25:.28)*w;
    }

    private static float smooth(float t){
        t=Math.max(0,Math.min(1,t));return t*t*(3-2*t);
    }
    /** Tuck at takeoff/apex and a separate compression on landing. */
    public static float leapTuck(float elapsed){
        float t=elapsed/duration(LEAP);
        return smooth(t/.20F)*smooth((.82F-t)/.34F);
    }
    public static float leapLanding(float elapsed){
        float t=elapsed/duration(LEAP);
        return smooth((t-.68F)/.17F)*smooth((1-t)/.15F);
    }
    public static double leapLift(){return .66;}
    /** One action per Z press. Accept a direction already held or arriving within three ticks. */
    public static final class EvadeInput {
        private boolean held, pending;
        private int remaining;
        public void reset(){suppress(false);}
        public void suppress(boolean down){held=down;pending=false;remaining=0;}
        public int tick(boolean down,boolean clicked,boolean left,boolean right,boolean forward,boolean ataru){
            boolean pressed=(!held&&down)||(!held&&clicked);
            held=down;
            if(pressed&&!pending){pending=true;remaining=3;}
            if(!pending)return NONE;
            int direction=left!=right?(left?LEFT:RIGHT):forward?(ataru?LEAP:FORWARD):NONE;
            if(direction!=NONE){pending=false;return direction;}
            if(remaining--==0){pending=false;return BACK;}
            return NONE;
        }
    }

    public static boolean canLeap(CombatForm form){return form==CombatForm.ATARU;}
}
