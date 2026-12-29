package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.combat.CombatForm;

/** Continuous shared pose for first person, PlayerAnimator and humanoid NPCs. */
final class CombatPose {
    static final int IDLE = 0, OUTWARD = 1, RETURN = 2, HIGH = 3, BLOCK = 4;
    private static final int RESET_AFTER = 24;
    private int sinceSwing = RESET_AFTER + 1, lastSwing = -1, cut;
    private boolean blocking;
    private float oldGuard, guard, oldGrip, grip, oldRecoil, recoil, pendingImpact;
    private int carryAge = 2;
    private Arc carry = Arc.REST;
    private CombatForm form = CombatForm.SHII_CHO, attackForm = form;
    private Stance before = FormMotion.ready(form), stance = before;

    void setForm(CombatForm next) { form = next == null ? CombatForm.SHII_CHO : next; }
    void guardImpact(boolean parry) { pendingImpact = Math.max(pendingImpact, parry ? 1F : .55F); }

    record Arc(float side, float lift, float reach, float wrist, float overhead) {
        static final Arc REST = new Arc(0,0,0,0,0);
        Arc plus(Arc other, float weight) {
            return new Arc(side + other.side * weight, lift + other.lift * weight,
                    reach + other.reach * weight, wrist + other.wrist * weight,
                    overhead + other.overhead * weight);
        }
    }

    void tick(boolean raised, int swing) { tick(raised, swing, true, 0); }

    /** forcedCut 1..3 = server attack event, -1 = cancel, 0 = ordinary swing sampling. */
    void tick(boolean raised, int swing, boolean freeHand, int forcedCut) {
        boolean cancel = forcedCut < 0;
        boolean start = !raised && !cancel && (forcedCut > 0 ||
                (swing >= 0 && (lastSwing < 0 || swing < lastSwing)));
        if (start && forcedCut == 0 && !blocking && sinceSwing + 1 < attackForm.duration(cut)) start = false;
        if (start || cancel || (raised && !blocking)) {
            carry = arc(1);
            carryAge = 0;
        } else if (carryAge < 2) carryAge++;

        oldGrip = grip;
        grip = approach(grip, freeHand && !form.oneHanded(), 1F/3);
        oldGuard = guard;
        guard = approach(guard, raised, .5F);
        oldRecoil = recoil;
        recoil = raised ? Math.max(Math.max(0, recoil-.29F), pendingImpact) : Math.max(0, recoil-.5F);
        pendingImpact = 0;
        before = stance;
        stance = stance.toward((raised ? FormMotion.guard(form) : FormMotion.ready(form)), .36F);

        if (raised || cancel) {
            cut = 0;
            sinceSwing = RESET_AFTER + 1;
        } else {
            if (sinceSwing <= RESET_AFTER) sinceSwing++;
            if (start) {
                cut = forcedCut > 0 ? forcedCut : (sinceSwing > RESET_AFTER ? OUTWARD : cut % 3 + 1);
                attackForm = form;
                sinceSwing = 0;
            }
        }
        blocking = raised;
        lastSwing = swing;
    }

    private static float approach(float value, boolean up, float step) {
        return Math.max(0, Math.min(1, value + (up ? step : -step)));
    }
    static float smooth(float t) {
        t = Math.max(0, Math.min(1, t));
        return t*t*(3-2*t);
    }
    static float envelope(float time, float start, float apex, float end) {
        return smooth(time < apex ? (time-start)/(apex-start) : (end-time)/(end-apex));
    }
    int clip() { return blocking ? BLOCK : (sinceSwing < attackForm.duration(cut) ? cut : IDLE); }
    static int duration(int clip) { return CombatForm.SHII_CHO.duration(clip); }
    float guard(float partial) { return smooth(oldGuard + partial * (guard - oldGuard)); }
    float grip(float partial) { return smooth(oldGrip + partial * (grip - oldGrip)); }
    float recoil(float partial) { return oldRecoil + smooth(partial)*(recoil-oldRecoil); }
    Stance stance(float partial) { return before.toward(stance, smooth(partial)); }
    float progress(float partial) { return Math.min(1, (sinceSwing + partial) / attackForm.duration(cut)); }
    boolean started() { return sinceSwing == 0; }

    Arc arc(float partial) {
        if (blocking || clip()==IDLE)
            return carryAge >= 2 ? Arc.REST : Arc.REST.plus(carry, 1-smooth((carryAge+partial)/2));
        float t = progress(partial);
        float contact = (float)attackForm.impact(cut)/attackForm.duration(cut);
        return FormMotion.attack(attackForm, cut, t, contact)
                .plus(carry, 1-smooth(t/.20F));
    }

    private static float shoulder(float pitch) {
        double reach = Math.max(5.5, 10 * Math.abs(Math.sin(Math.toRadians(pitch))));
        return (float)Math.toDegrees(Math.asin(4.55/reach));
    }

    record Angles(float pitch, float yaw, float roll) {
        Angles toward(Angles b, float t) {
            return new Angles(pitch+(b.pitch-pitch)*t, yaw+(b.yaw-yaw)*t, roll+(b.roll-roll)*t);
        }
    }
    /** Form-specific offsets from the neutral hilt grip. */
    record Stance(Angles arm, Angles blade, float torso) {
        Stance toward(Stance b, float t) {
            return new Stance(arm.toward(b.arm,t), blade.toward(b.blade,t), torso+(b.torso-torso)*t);
        }
    }
    record Frame(Angles main, Angles support, Angles blade, float grip, float turn, float lean) {}
    Frame frame(float partial, float age) {
        Arc a = arc(partial);
        Stance s = stance(partial);
        float g = guard(partial), h = grip(partial), r = recoil(partial);
        float breath = (float)Math.sin(age*Math.PI/21) * (1-a.reach);
        float pitch = -55 -13*h -12*g -19*a.reach -42*a.lift + s.arm.pitch + 1.75F*breath + 9*r;
        float turn = a.side*(38-19*h) - 5*g + s.arm.yaw;
        float yaw = -8 + h*(8-shoulder(pitch)) + turn;
        var main = new Angles(pitch, yaw, (1-h)*(7+9*a.side)+s.arm.roll);
        var support = new Angles(pitch+9, shoulder(pitch+9)+turn, 0);
        var blade = new Angles(-6*g + 37*a.overhead -17*a.reach + s.blade.pitch + 13*r,
                s.blade.yaw + 8*r, 9*h + 30*g -55*a.wrist + s.blade.roll - 19*r);
        return new Frame(main, support, blade, h, a.side*18 + s.torso + 6*a.overhead, 12*a.reach - 5*a.lift);
    }
}
