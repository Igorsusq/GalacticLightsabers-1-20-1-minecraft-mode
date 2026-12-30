package com.igorsusq.galacticlightsabers.combat;

/** Shared, side-independent ability selection; the server remains authoritative. */
public final class ForceSelection {
    public static final int NONE=0, JEDI=1, SITH=2, PUSH=1, LIGHTNING=2, TELEKINESIS=3, SABER_THROW=4, DASH=5, PULL=6, RADIAL_PUSH=7, MAX_ABILITY=RADIAL_PUSH;
    public static final int SELECT_PUSH=4, SELECT_LIGHTNING=5, SELECT_TELEKINESIS=6, CANCEL=7, SELECT_SABER_THROW=8, SELECT_DASH=9, SELECT_PULL=10, SELECT_RADIAL_PUSH=11;
    private ForceSelection(){}

    public static int side(int value){return value==JEDI||value==SITH?value:NONE;}
    public static boolean available(int side,int ability){
        return side(side)!=NONE&&(ability==PUSH||ability==TELEKINESIS||ability==SABER_THROW||ability==DASH||ability==PULL||ability==RADIAL_PUSH||side==SITH&&ability==LIGHTNING);
    }
    /** -1 denotes a legacy save, before alignment and selected ability were separate. */
    public static int resolve(int side,int stored){
        if(side(side)==NONE)return NONE;
        if(stored==-1)return side==SITH?LIGHTNING:PUSH;
        return available(side,stored)?stored:PUSH;
    }
    public static int fromCommand(int command){
        return command==SELECT_PUSH?PUSH:command==SELECT_LIGHTNING?LIGHTNING:command==SELECT_TELEKINESIS?TELEKINESIS:command==SELECT_SABER_THROW?SABER_THROW:command==SELECT_DASH?DASH:command==SELECT_PULL?PULL:command==SELECT_RADIAL_PUSH?RADIAL_PUSH:NONE;
    }
    public static int command(int ability){
        if(ability==PUSH)return SELECT_PUSH;
        if(ability==LIGHTNING)return SELECT_LIGHTNING;
        if(ability==TELEKINESIS)return SELECT_TELEKINESIS;
        if(ability==SABER_THROW)return SELECT_SABER_THROW;
        if(ability==DASH)return SELECT_DASH;
        if(ability==PULL)return SELECT_PULL;
        if(ability==RADIAL_PUSH)return SELECT_RADIAL_PUSH;
        throw new IllegalArgumentException("Invalid Force ability");
    }
}

