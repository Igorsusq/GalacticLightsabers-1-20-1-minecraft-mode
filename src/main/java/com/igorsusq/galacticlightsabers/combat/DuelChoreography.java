package com.igorsusq.galacticlightsabers.combat;

/** Small, deterministic rules used by the server's movement and contact clock. */
public final class DuelChoreography {
    private DuelChoreography(){}
    private static final int[] BALANCED={1,2,7,8,4,5,10,11,3,6,9,12};
    private static final int[] STAFF={4,5,10,11,1,2,7,8,6,9,3,12};
    private static final int[] FAST={7,2,10,5,1,8,4,11,3,6,9,12};
    private static final int[] HEAVY={3,8,6,7,12,1,9,2,4,5,10,11};
    private static final int[] KASI={3,6,9,12};
    public static int nextCut(CombatForm form,int previous,int serial,boolean riposte){
        if(riposte&&form!=CombatForm.TERAS_KASI)return CombatForm.riposte(previous);
        int[] pattern=switch(form){
            case STAFF->STAFF;
            case JUYO,VAAPAD,JAR_KAI,ATARU->FAST;
            case DJEM_SO->HEAVY;
            case TERAS_KASI->KASI;
            default->BALANCED;
        };
        int i=Math.floorMod(serial,pattern.length);
        if(pattern[i]==previous)i=(i+1)%pattern.length;
        return pattern[i];
    }
    public static boolean bladeContact(CombatForm form,int cut,int elapsed){
        if(form==CombatForm.TERAS_KASI||cut<1||cut>CombatForm.CUTS||elapsed<0)return false;
        int impact=form.impact(cut);
        // A clash requires overlapping blade contact, not merely an entire attack animation.
        return elapsed>=Math.max(0,impact-2)&&elapsed<=Math.min(form.duration(cut)-1,impact+2);
    }
    public record Step(float forward,float lateral){}
    public static Step footwork(double distance,int stamina,int direction,boolean defensive){
        float side=direction<0?-1:1;
        if(distance<1.6)return new Step(-.55F,side*.28F);
        if(distance>3.1)return new Step(.52F,side*.20F);
        if(stamina<25)return new Step(-.44F,side*.46F);
        return new Step(defensive?-.18F:.08F,side*(defensive?.42F:.57F));
    }
    public static boolean lunge(int elapsed,int impact,double distance){
        return elapsed>=0&&elapsed<impact&&distance>=2.1&&distance<=3.35;
    }
}
