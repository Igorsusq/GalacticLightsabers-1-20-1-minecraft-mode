package com.igorsusq.galacticlightsabers.client;

/** Local graphics preferences. No combat state or server packets. */
public enum TrailStyle {
    CLASSIC(3.8,178,.28, .76),
    EPIC(3.8,178,.28,.76),
    RAZOR(1.7,218,.75,.94),
    CINEMATIC(5.2,140,.18,.72),
    OFF(0,0,0,0);

    final double life,inner,edge;
    final int opacity;
    TrailStyle(double life,int opacity,double inner,double edge){
        this.life=life;this.opacity=opacity;this.inner=inner;this.edge=edge;
    }
    public TrailStyle next(){return values()[(ordinal()+1)%values().length];}
    public boolean nativeEpic(){return this==EPIC;}
    int alpha(double age,double speed){
        if(!Double.isFinite(speed)||age<0||age>=life)return 0;
        return (int)(opacity*BladeFxMath.sweep(speed)*BladeFxMath.fade(age,life));
    }
}
