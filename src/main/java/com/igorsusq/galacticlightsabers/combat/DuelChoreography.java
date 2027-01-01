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
    /** Faction fighters retain their own rhythm, rather than choosing an identical random form. */
    public enum FighterStyle {
        JEDI, STAFF, SITH;
        public CombatForm guard(boolean rear){
            return switch(this){case JEDI->CombatForm.SORESU;case STAFF->rear?CombatForm.STAFF:CombatForm.JUYO;case SITH->CombatForm.MAKASHI;};
        }
        public CombatForm attack(boolean rear,double distance,float variation){
            return switch(this){
                case JEDI->variation<.38F?CombatForm.SHIEN:CombatForm.DJEM_SO;
                case STAFF->distance<2.1&&variation<.24F?CombatForm.TERAS_KASI:rear?CombatForm.STAFF:CombatForm.JUYO;
                case SITH->variation<.22F?CombatForm.MAKASHI:CombatForm.VAAPAD;
            };
        }
        public float guardChance(boolean incoming){return incoming?switch(this){case JEDI->.86F;case STAFF->.63F;case SITH->.74F;}
                :switch(this){case JEDI->.39F;case STAFF->.19F;case SITH->.26F;};}
        public float orbitSpeed(){return switch(this){case JEDI->.86F;case STAFF->1.08F;case SITH->.72F;};}
    }
    public static boolean bladeContact(CombatForm form,int cut,int elapsed){
        if(form==CombatForm.TERAS_KASI||cut<1||cut>CombatForm.CUTS||elapsed<0)return false;
        int impact=form.impact(cut);
        // A clash requires overlapping blade contact, not merely an entire attack animation.
        return elapsed>=Math.max(0,impact-2)&&elapsed<=Math.min(form.duration(cut)-1,impact+2);
    }
    /** Separate nearby allies sharing the same attack lane. A fighter already
     * striking keeps priority. Ties at rest are broken by entity id. */
    public static boolean yieldLane(double dot,double ownDistance,double otherDistance,
                                    boolean otherAttacking,int ownId,int otherId){
        return yieldLane(dot,ownDistance,otherDistance,otherAttacking,ownId,otherId,0);
    }
    /** The target's shared world clock alternates tied allies; an ongoing strike keeps priority. */
    public static boolean yieldLane(double dot,double ownDistance,double otherDistance,
                                    boolean otherAttacking,int ownId,int otherId,long gameTick){
        if(ownDistance<.01||otherDistance<.01||otherDistance>3.5||dot<=.50*ownDistance*otherDistance)return false;
        if(otherAttacking||otherDistance<ownDistance-.20)return true;
        if(Math.abs(ownDistance-otherDistance)>.20)return false;
        boolean lowFirst=(Math.floorDiv(gameTick,20)&1L)==0;
        return lowFirst?otherId<ownId:otherId>ownId;
    }
    public record Step(float forward,float lateral){
        public static final Step STOP=new Step(0,0);
        public Step toward(Step goal,float rate){
            return new Step(approach(forward,goal.forward,rate),approach(lateral,goal.lateral,rate));
        }
    }
    private static float approach(float a,float b,float limit){return a+Math.max(-limit,Math.min(limit,b-a));}
    private static float unit(double a){return (float)Math.max(0,Math.min(1,a));}
    public static Step footwork(double distance,int stamina,int direction,boolean defensive){
        float side=direction<0?-1:1;
        float close=unit((2.25-distance)/.75),far=unit((distance-2.65)/.75);
        float tired=unit((30-stamina)/15.0);
        float advance=defensive?-.15F:.10F;
        float forward=advance*(1-close)*(1-far)-.55F*close+.52F*far;
        forward=forward*(1-tired*(1-far))-.44F*tired*(1-far);
        float lateral=(defensive?.42F:.53F)*(1-close)*(1-far)+.25F*close+.20F*far;
        return new Step(forward,side*lateral);
    }
    public static Step attackStep(int elapsed,int impact,int duration,double distance,int direction){
        float side=direction<0?-1:1;
        if(elapsed<0||elapsed>=duration)return Step.STOP;
        if(lunge(elapsed,impact,distance)){
            float build=unit((elapsed+1)/(double)Math.max(1,impact));
            return new Step(.42F*build,side*.07F);
        }
        if(elapsed>=impact){
            float recover=unit((elapsed-impact)/(double)Math.max(1,duration-impact));
            return new Step(distance<1.9?-.32F*recover:0,side*.20F*recover);
        }
        return new Step(0,side*.08F);
    }
    /** Keep recovery time for heavy cuts, while successive light cuts can flow together. */
    public static int recovery(CombatForm form,int chain,boolean riposte,int variation){
        if(riposte)return 2;
        if(chain<form.burst())return switch(form){
            case JUYO,VAAPAD,JAR_KAI -> 2;
            case DJEM_SO,SORESU -> 5;
            default -> 3;
        };
        return (form==CombatForm.JUYO||form==CombatForm.VAAPAD?5:7)+Math.floorMod(variation,4);
    }
    public static float turningRate(boolean attacking,boolean guarding){return attacking?12:guarding?16:21;}
    public static boolean lunge(int elapsed,int impact,double distance){
        return elapsed>=0&&elapsed<impact&&distance>=2.1&&distance<=3.35;
    }
}
