package com.igorsusq.galacticlightsabers.entity;

import com.igorsusq.galacticlightsabers.combat.CombatForm;

/** Server decision clock. A swing is telegraphed before its one possible hit. */
final class TrainingPlan {
    enum Action { WAIT, APPROACH, SIDESTEP, RETREAT, GUARD, WINDUP, HIT }
    private boolean lastMoveGuard;
    private int counterUntil;
    private int recoverUntil, nextMove = 12, impact = -1, guardUntil, cut, attacks;
    private final CombatForm form;
    TrainingPlan() { this(CombatForm.SHII_CHO); }
    TrainingPlan(CombatForm form) { this.form = form; }
    int cut() { return cut; }
    void parry(int tick) {
        if (impact >= 0 || tick >= guardUntil) return;
        guardUntil = Math.min(guardUntil,tick+3);
        nextMove = Math.max(recoverUntil,tick+4);
        counterUntil = tick+20;
    }
    void stagger(int tick) {
        counterUntil = 0;
        impact = -1;
        guardUntil = 0;
        recoverUntil = 0;
        nextMove = tick + 12;
    }
    Action decide(int t, double distance, boolean visible, boolean charging,
                  boolean blocking, boolean incomingArrow, float chance) {
        if (impact >= 0) {
            if (t < impact) return Action.WAIT;
            impact = -1;
            return visible && distance <= 3 ? Action.HIT : Action.WAIT;
        }
        if (t < recoverUntil) return Action.WAIT;
        if (t < guardUntil) return Action.GUARD;
        if (!visible || distance > 2.85 && !incomingArrow) return Action.APPROACH;
        if (t < nextMove && !incomingArrow) return distance < 1.55 ? Action.RETREAT : Action.SIDESTEP;
        // A forced guard between bursts prevents a permanent attack loop.
        if (incomingArrow || attacks >= form.burst() || !lastMoveGuard && !blocking && charging && chance < form.guardChance()) {
            lastMoveGuard = true;
            guardUntil = t + (incomingArrow ? 12 : form.guardTicks());
            nextMove = guardUntil + 2;
            attacks = 0;
            return Action.GUARD;
        }
        if (distance < 1.25) return Action.RETREAT;
        cut = t < counterUntil ? CombatForm.riposte(cut) : cut % CombatForm.CUTS + 1;
        counterUntil = 0;
        lastMoveGuard = false;
        attacks++;
        impact = t + form.impact(cut);
        recoverUntil = t + form.duration(cut);
        nextMove = t + form.interval() + (int)(chance*7);
        return Action.WINDUP;
    }
}

