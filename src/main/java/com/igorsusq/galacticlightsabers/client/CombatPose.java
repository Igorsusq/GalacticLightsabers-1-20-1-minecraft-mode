package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.combat.CombatForm;

/** Curves are evaluated at render time. No easing stops at the centre of a cut. */
final class CombatPose {
    static final int IDLE = 0, OUTWARD = 1, RETURN = 2, HIGH = 3, BLOCK = 4;
    private static final int RESET_AFTER = 24;
    private int sinceSwing = RESET_AFTER + 1, lastSwing = -1, cut;
    private boolean blocking;
    private float oldGuard, guard, oldGrip, grip;
    private int carryAge = 2;
    private Arc carry = Arc.REST;
    private CombatForm form = CombatForm.SHII_CHO;
    void setForm(CombatForm form) { this.form = form == null ? CombatForm.SHII_CHO : form; }

    record Arc(float side, float lift, float reach, float wrist, float overhead) {
        static final Arc REST = new Arc(0,0,0,0,0);
        Arc plus(Arc other, float weight) {
            return new Arc(side + other.side * weight, lift + other.lift * weight,
                    reach + other.reach * weight, wrist + other.wrist * weight,
                    overhead + other.overhead * weight);
        }
    }

    void tick(boolean raised, int swing) { tick(raised, swing, true, 0); }

    void tick(boolean raised, int swing, boolean freeHand, int forcedCut) {
        boolean start = !raised && (forcedCut != 0 || (swing >= 0 && (lastSwing < 0 || swing < lastSwing)));
        if (start || (raised && !blocking)) {
            carry = arc(1);
            carryAge = 0;
        } else if (carryAge < 2) carryAge++;
        oldGrip = grip;
        grip = approach(grip, freeHand, 1F/3);
        oldGuard = guard;
        guard = approach(guard, raised, .5F);
        if (raised) {
            cut = 0;
            sinceSwing = RESET_AFTER + 1;
        } else {
            if (sinceSwing <= RESET_AFTER) sinceSwing++;
            if (start) {
                cut = forcedCut != 0 ? forcedCut : (sinceSwing > RESET_AFTER ? OUTWARD : cut % 3 + 1);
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
    private static float envelope(float time, float start, float apex, float end) {
        return smooth(time < apex ? (time-start)/(apex-start) : (end-time)/(end-apex));
    }
    int clip() { return blocking ? BLOCK : (sinceSwing < duration(cut) ? cut : IDLE); }
    static int duration(int clip) { return clip == HIGH ? 9 : 8; }
    float guard(float partial) { return smooth(oldGuard + partial * (guard - oldGuard)); }
    float grip(float partial) { return smooth(oldGrip + partial * (grip - oldGrip)); }
    float progress(float partial) { return Math.min(1, (sinceSwing + partial) / duration(cut)); }
    boolean started() { return sinceSwing == 0; }

    Arc arc(float partial) {
        if (blocking || clip()==IDLE)
            return carryAge >= 2 ? Arc.REST : Arc.REST.plus(carry, 1-smooth((carryAge+partial)/2));
        float t = progress(partial)*8;
        float reach = envelope(t, 0, 3.25F, 8);
        float wind = envelope(t, 0, 1.65F, 4.25F);
        float through = envelope(t, 1.65F, 4.25F, 8);
        float wrist = envelope(t, 0, 1.95F, 4.65F) - envelope(t, 1.95F, 4.65F, 8);
        int dir = cut == RETURN ? -1 : 1;
        float width = switch(form) {
            case SHII_CHO -> 1.45F;
            case MAKASHI -> .48F;
            case SORESU -> .32F;
            case ATARU -> 1.8F;
            case SHIEN -> 1.35F;
            case DJEM_SO -> .85F;
            case NIMAN -> 1.0F;
            case JUYO, VAAPAD -> 1.65F;
        };
        float lift = switch(form) {
            case ATARU -> 1.7F;
            case MAKASHI, SORESU -> .25F;
            case DJEM_SO -> 1.2F;
            case JUYO, VAAPAD -> 1.4F;
            default -> 1.0F;
        };
        Arc arc = cut == HIGH
                ? new Arc(.12F * wind * width, 1.32F*wind*lift - .72F*through, reach, 0, wrist)
                : new Arc(dir*(wind-through)*width, ((dir==1 ? .65F : .36F)*wind
                        - (dir==1 ? .40F : .12F)*through)*lift, reach, dir*wrist, 0);
        return arc.plus(carry, 1-smooth(t/1.65F));
    }

    private static float shoulder(float pitch) {
        double reach = Math.max(5.5, 10 * Math.abs(Math.sin(Math.toRadians(pitch))));
        return (float)Math.toDegrees(Math.asin(4.55/reach));
    }

    record Angles(float pitch, float yaw, float roll) {}
    record Frame(Angles main, Angles support, Angles blade, float grip, float turn) {}
    Frame frame(float partial, float age) {
        Arc a = arc(partial);
        float g = guard(partial), h = grip(partial);
        float breath = (float)Math.sin(age*Math.PI/21) * (1-a.reach);
        float pitch = -55 - 13*h - 16*g - 19*a.reach - 45*a.lift + 1.75F*breath;
        float turn = a.side * (38-19*h) - 7*g;
        // The horizontal reach shortens overhead. Turn each shoulder inward to
        // keep both wrists at the hilt throughout the overhead arc.
        float yaw = -8 + h * (8 - shoulder(pitch)) + turn;
        var main = new Angles(pitch, yaw, (1-h)*(7+9*a.side));
        var support = new Angles(pitch+9, shoulder(pitch+9)+turn, 0);
        var blade = new Angles(-6*g + 29*a.overhead - 12*a.reach,
                0, 9*h + 38*g - 46*a.wrist);
        return new Frame(main, support, blade, h, a.side * 10);
    }
}
