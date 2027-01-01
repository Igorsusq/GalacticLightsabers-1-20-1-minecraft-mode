package com.igorsusq.galacticlightsabers.entity;

import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.core.object.PlayState;

/** A visual-only test controller, driven by existing replicated combat state.
 * It never triggers a hit, spends stamina, or changes movement. */
final class PloAnimation {
    private static final String PREFIX = "animation.plo_koon.";
    private static final RawAnimation IDLE = loop("idle"), WALK = loop("walk"),
            READY = loop("ready"), READY_WALK=loop("ready_walk"), GUARD = loop("guard"), PUSH = loop("push");
    private static final RawAnimation[] CUTS = new RawAnimation[12];
    static { for (int i=0;i<CUTS.length;i++) CUTS[i]=RawAnimation.begin().thenPlayAndHold(PREFIX+"cut_"+(i+1)); }
    private static RawAnimation loop(String name){return RawAnimation.begin().thenLoop(PREFIX+name);}
    static void register(PloKoon npc, AnimatableManager.ControllerRegistrar controllers){
        // A separate state per entity avoids one NPC's action resetting another's.
        controllers.add(new AnimationController<>(npc,"body",2,new PloAnimation()::select));
    }
    private int lastEvent = Integer.MIN_VALUE;
    private PlayState select(AnimationState<PloKoon> state){
        PloKoon npc=state.getAnimatable();
        int cut=npc.strike();
        var controller=state.getController();
        if(cut>0&&cut<=CUTS.length&&npc.strikeAge()<npc.combatForm().duration(cut)&&!npc.isUsingItem()&&!npc.pushing()){
            if(lastEvent!=npc.attackEvent()) {
                controller.forceAnimationReset();
                // All authored cuts are 10 ticks long. Late observers get the remaining time.
                controller.setAnimationSpeed(10.0/Math.max(1,npc.combatForm().duration(cut)-npc.strikeAge()));
            }
            lastEvent=npc.attackEvent();
            return state.setAndContinue(CUTS[cut-1]);
        }
        lastEvent=npc.attackEvent();
        controller.setAnimationSpeed(1);
        if(npc.pushing())return state.setAndContinue(PUSH);
        if(npc.isUsingItem())return state.setAndContinue(GUARD);
        if(state.isMoving())return state.setAndContinue(npc.saberDrawn()?READY_WALK:WALK);
        return state.setAndContinue(npc.saberDrawn()?READY:IDLE);
    }
}
