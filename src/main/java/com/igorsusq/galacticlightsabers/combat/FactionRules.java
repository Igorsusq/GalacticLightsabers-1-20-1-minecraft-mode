package com.igorsusq.galacticlightsabers.combat;

/** Same-side and unaligned entities are neutral; opposite aligned factions are enemies. */
public final class FactionRules {
    private FactionRules(){}
    public static boolean hostile(int a,int b){return (a==1&&b==2)||(a==2&&b==1);}
}
