package com.igorsusq.galacticlightsabers.combat;

/** Shared, side-independent ability selection; the server remains authoritative. */
public final class ForceSelection {
    public static final int NONE=0, JEDI=1, SITH=2, PUSH=1, LIGHTNING=2, TELEKINESIS=3, SABER_THROW=4;
    public static final int SELECT_PUSH=4, SELECT_LIGHTNING=5, SELECT_TELEKINESIS=6, CANCEL=7, SELECT_SABER_THROW=8;
    private ForceSelection(){}

    public static int side(int value){return value==JEDI||value==SITH?value:NONE;}
    public static boolean available(int side,int ability){
        return side(side)!=NONE&&(ability==PUSH||ability==TELEKINESIS||ability==SABER_THROW||side==SITH&&ability==LIGHTNING);
    }
    /** -1 denotes a legacy save, before alignment and selected ability were separate. */
    public static int resolve(int side,int stored){
        if(side(side)==NONE)return NONE;
        if(stored==-1)return side==SITH?LIGHTNING:PUSH;
        return available(side,stored)?stored:PUSH;
    }
    public static int fromCommand(int command){
        return command==SELECT_PUSH?PUSH:command==SELECT_LIGHTNING?LIGHTNING:command==SELECT_TELEKINESIS?TELEKINESIS:command==SELECT_SABER_THROW?SABER_THROW:NONE;
    }
    public static int command(int ability){
        if(ability==PUSH)return SELECT_PUSH;
        if(ability==LIGHTNING)return SELECT_LIGHTNING;
        if(ability==TELEKINESIS)return SELECT_TELEKINESIS;
        if(ability==SABER_THROW)return SELECT_SABER_THROW;
        throw new IllegalArgumentException("Invalid Force ability");
    }
}

