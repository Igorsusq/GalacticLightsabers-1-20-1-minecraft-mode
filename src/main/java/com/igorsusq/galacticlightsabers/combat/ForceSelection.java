package com.igorsusq.galacticlightsabers.combat;

/** Shared, side-independent ability selection; the server remains authoritative. */
public final class ForceSelection {
    public static final int NONE=0, JEDI=1, SITH=2, PUSH=1, LIGHTNING=2, TELEKINESIS=3, SABER_THROW=4, DASH=5, PULL=6, RADIAL_PUSH=7, STASIS=8, BARRIER=9, HEAL=10, CHOKE=11, SUPER_JUMP=12, MAX_ABILITY=SUPER_JUMP;
    public static final int SELECT_PUSH=4, SELECT_LIGHTNING=5, SELECT_TELEKINESIS=6, CANCEL=7, SELECT_SABER_THROW=8, SELECT_DASH=9, SELECT_PULL=10, SELECT_RADIAL_PUSH=11, SELECT_STASIS=12, SELECT_BARRIER=13, SELECT_HEAL=14, SELECT_CHOKE=15, SELECT_SUPER_JUMP=16;
    private ForceSelection(){}

    public static final int STASIS_TICKS=60, BARRIER_TICKS=80, CHOKE_TICKS=60, JUMP_PROTECTION_TICKS=160;
    public static final float BARRIER_MULTIPLIER=.5F, HEAL_AMOUNT=6F, CHOKE_DAMAGE=2F;
    public static final double JUMP_VELOCITY=1.6929823269141338, RESTRAINT_REACH=8;
    public static int cooldown(int ability){
        return switch(ability){case STASIS->120;case BARRIER,CHOKE->140;case HEAL->160;case SUPER_JUMP->100;default->80;};
    }
    public static boolean freeOffhand(int ability){return ability!=DASH&&ability!=BARRIER&&ability!=HEAL&&ability!=SUPER_JUMP&&ability!=SABER_THROW;}
    public static int mode(int ability){return switch(ability){
        case LIGHTNING->0;case PUSH->1;case TELEKINESIS->2;case SABER_THROW->3;default->ability-1;
    };}
    public static int abilityForMode(int mode){return switch(mode){
        case 0->LIGHTNING;case 1->PUSH;case 2->TELEKINESIS;case 3->SABER_THROW;default->mode+1;
    };}
    public static int side(int value){return value==JEDI||value==SITH?value:NONE;}
    public static boolean available(int side,int ability){
        return side(side)!=NONE&&(ability==PUSH||ability==TELEKINESIS||ability==SABER_THROW||ability==DASH||ability==PULL||ability==RADIAL_PUSH||ability==STASIS||ability==BARRIER||ability==SUPER_JUMP||side==JEDI&&ability==HEAL||side==SITH&&(ability==LIGHTNING||ability==CHOKE));
    }
    /** -1 denotes a legacy save, before alignment and selected ability were separate. */
    public static int resolve(int side,int stored){
        if(side(side)==NONE)return NONE;
        if(stored==-1)return side==SITH?LIGHTNING:PUSH;
        return available(side,stored)?stored:PUSH;
    }
    public static int fromCommand(int command){
        return command==SELECT_PUSH?PUSH:command==SELECT_LIGHTNING?LIGHTNING:command==SELECT_TELEKINESIS?TELEKINESIS:command==SELECT_SABER_THROW?SABER_THROW:command==SELECT_DASH?DASH:command==SELECT_PULL?PULL:command==SELECT_RADIAL_PUSH?RADIAL_PUSH:command>=SELECT_STASIS&&command<=SELECT_SUPER_JUMP?command-4:NONE;
    }
    public static int command(int ability){
        if(ability==PUSH)return SELECT_PUSH;
        if(ability==LIGHTNING)return SELECT_LIGHTNING;
        if(ability==TELEKINESIS)return SELECT_TELEKINESIS;
        if(ability==SABER_THROW)return SELECT_SABER_THROW;
        if(ability==DASH)return SELECT_DASH;
        if(ability==PULL)return SELECT_PULL;
        if(ability==RADIAL_PUSH)return SELECT_RADIAL_PUSH;
        if(ability>=STASIS&&ability<=SUPER_JUMP)return ability+4;
        throw new IllegalArgumentException("Invalid Force ability");
    }
}

