package com.igorsusq.galacticlightsabers.entity;

/** Ticked by the entity, even when its ranged goal is interrupted. */
public final class BlasterCycle {
    public static final int CAPACITY=15, RELOAD=36, INTERVAL=6;
    private int ammo=CAPACITY, delay, burst;
    public boolean ready(){return delay==0 && ammo>0;}
    public boolean reloading(){return ammo==0;}
    public void tick(){
        if(delay>0 && --delay==0 && ammo==0)ammo=CAPACITY;
    }
    public void fired(){
        if(!ready())throw new IllegalStateException("Blaster not ready");
        if(--ammo==0){delay=RELOAD;burst=0;}
        else if(++burst==3){delay=28;burst=0;}
        else delay=INTERVAL;
    }
}
