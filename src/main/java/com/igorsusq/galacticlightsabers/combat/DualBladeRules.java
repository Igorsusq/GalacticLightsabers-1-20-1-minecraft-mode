package com.igorsusq.galacticlightsabers.combat;
public final class DualBladeRules {
    private DualBladeRules(){}
    public static boolean offhandLeads(int cut){return cut>0&&cut%2==0;}
    public static boolean cross(int cut){return cut>0&&cut%3==0;}
    public static float drive(int cut,boolean offhand){
        if(cut<=0||cross(cut))return 1;
        return offhand==offhandLeads(cut)?1:.36F;
    }
}
