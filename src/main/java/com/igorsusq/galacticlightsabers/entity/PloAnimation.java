package com.igorsusq.galacticlightsabers.entity;

import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.core.object.PlayState;

/** A visual controller, driven by existing replicated combat state.
 * It never triggers a hit, spends stamina, or changes movement. */
final class PloAnimation {
    private static final String PREFIX = "animation.plo_koon.";
    private static final RawAnimation IDLE = loop("idle"), WALK = loop("walk"),
            READY = loop("ready"), READY_WALK=loop("ready_walk"), GUARD = loop("guard"), PUSH = loop("push"),
            GUARD_WALK=loop("guard_walk"), AIRBORNE=loop("airborne"),
            STAGGER=RawAnimation.begin().thenPlay(PREFIX+"stagger");
    private static final RawAnimation[] CUTS = new RawAnimation[12];
    static { for (int i=0;i<CUTS.length;i++) CUTS[i]=RawAnimation.begin().thenPlayAndHold(PREFIX+"cut_"+(i+1)); }
    private static RawAnimation loop(String name){return RawAnimation.begin().thenLoop(PREFIX+name);}
    static void register(PloKoon npc, AnimatableManager.ControllerRegistrar controllers){
        // A separate state per entity avoids one NPC's action resetting another's.
        controllers.add(new AnimationController<>(npc,"body",1,new PloAnimation()::select));
    }
    private int lastHurt;
    private int lastEvent = Integer.MIN_VALUE;
    private PlayState select(AnimationState<PloKoon> state){
        PloKoon npc=state.getAnimatable();
        int cut=npc.strike();
        boolean justHit=npc.hurtTime>lastHurt;
        lastHurt=npc.hurtTime;
        var controller=state.getController();
        if(cut>0&&cut<=CUTS.length&&npc.strikeAge()<npc.combatForm().duration(cut)&&!npc.isUsingItem()&&!npc.pushing()){
            if(lastEvent!=npc.attackEvent()) {
                // A stale event must not replay a whole strike in one frame.
                if(npc.strikeAge()>npc.combatForm().impact(cut)){
                    controller.setAnimationSpeed(1);
                    return state.setAndContinue(READY);
                }
                controller.forceAnimationReset();
                // All authored cuts are 10 ticks long. Late observers get the remaining time.
                controller.setAnimationSpeed(Math.min(2.2,10.0/Math.max(1,npc.combatForm().duration(cut)-npc.strikeAge())));
            }
            lastEvent=npc.attackEvent();
            return state.setAndContinue(CUTS[cut-1]);
        }
        lastEvent=npc.attackEvent();
        controller.setAnimationSpeed(1);
        if(npc.pushing())return state.setAndContinue(PUSH);
        if(npc.isUsingItem())return state.setAndContinue(state.isMoving()?GUARD_WALK:GUARD);
        if(npc.saberDrawn()&&npc.hurtTime>2){
            if(justHit)controller.forceAnimationReset();
            return state.setAndContinue(STAGGER);
        }
        if(!npc.onGround()&&!npc.isInWater()&&npc.saberDrawn())return state.setAndContinue(AIRBORNE);
        if(state.isMoving())return state.setAndContinue(npc.saberDrawn()?READY_WALK:WALK);
        return state.setAndContinue(npc.saberDrawn()?READY:IDLE);
    }
}
