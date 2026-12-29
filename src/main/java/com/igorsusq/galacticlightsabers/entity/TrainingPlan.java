package com.igorsusq.galacticlightsabers.entity;

/** Server decision clock. A swing is telegraphed before its one possible hit. */
final class TrainingPlan {
    enum Action { WAIT, APPROACH, SIDESTEP, RETREAT, GUARD, WINDUP, HIT }
    private boolean lastMoveGuard;
    private int nextMove = 12, impact = -1, guardUntil, cut, attacks;
    int cut() { return cut; }
    void stagger(int tick) {
        impact = -1;
        guardUntil = 0;
        nextMove = tick + 12;
    }
    Action decide(int t, double distance, boolean visible, boolean charging,
                  boolean blocking, boolean incomingArrow, float chance) {
        if (impact >= 0) {
            if (t < impact) return Action.WAIT;
            impact = -1;
            return visible && distance <= 3 ? Action.HIT : Action.WAIT;
        }
        if (t < guardUntil) return Action.GUARD;
        if (!visible || distance > 2.85 && !incomingArrow) return Action.APPROACH;
        if (t < nextMove && !incomingArrow) return distance < 1.55 ? Action.RETREAT : Action.SIDESTEP;
        // A forced guard after two attacks prevents a permanent attack loop.
        if (incomingArrow || attacks >= 2 || !lastMoveGuard && !blocking && charging && chance < .53F) {
            lastMoveGuard = true;
            guardUntil = t + (incomingArrow ? 12 : 7);
            nextMove = guardUntil + 2;
            attacks = 0;
            return Action.GUARD;
        }
        if (distance < 1.25) return Action.RETREAT;
        cut = cut % 3 + 1;
        lastMoveGuard = false;
        attacks++;
        impact = t + (cut == 3 ? 4 : 3);
        nextMove = t + 15 + (int)(chance*7);
        return Action.WINDUP;
    }
}
