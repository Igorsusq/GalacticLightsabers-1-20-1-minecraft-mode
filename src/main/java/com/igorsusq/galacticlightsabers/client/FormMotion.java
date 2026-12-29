package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.combat.CombatForm;
import static com.igorsusq.galacticlightsabers.client.CombatPose.*;

/** Original pose offsets and three hand-authored procedural attack paths per form. */
final class FormMotion {
    private FormMotion() {}

    private static Stance pose(float p, float y, float r, float bp, float by, float br, float torso) {
        return new Stance(new Angles(p,y,r),new Angles(bp,by,br),torso);
    }

    static Stance ready(CombatForm f) {
        return switch (f) {
            case SHII_CHO -> pose(0,0,0,0,0,0,0);
            case MAKASHI -> pose(-18,8,7,-24,8,-12,14);
            case SORESU -> pose(-7,-12,0,12,0,30,-5);
            case ATARU -> pose(9,20,0,-12,6,-34,18);
            case SHIEN -> pose(-9,18,0,8,-12,-25,10);
            case DJEM_SO -> pose(-29,0,0,-27,0,7,0);
            case NIMAN -> pose(10,-6,0,20,0,-9,-3);
            case JUYO -> pose(3,28,0,-20,-9,-18,22);
            case VAAPAD -> pose(-15,-18,0,0,14,24,-15);
        };
    }

    static Stance guard(CombatForm f) {
        return switch(f) {
            case SHII_CHO -> pose(-3,-8,0,0,0,8,0);
            case MAKASHI -> pose(-22,5,5,-12,-12,-17,10);
            case SORESU -> pose(-10,-5,0,8,0,14,0);
            case ATARU -> pose(-12,10,0,-8,8,18,7);
            case SHIEN -> pose(-4,15,0,-8,-18,35,12);
            case DJEM_SO -> pose(-20,0,0,-18,0,20,0);
            case NIMAN -> pose(4,-9,0,18,8,-6,-5);
            case JUYO -> pose(6,19,0,-18,-8,4,14);
            case VAAPAD -> pose(-10,-22,0,-6,15,30,-13);
        };
    }

    static Arc attack(CombatForm form, int cut, float t, float contact) {
        // Windup peaks before server contact; the follow-through peaks just after it.
        float span = Math.min(.18F, contact*.52F);
        float w = envelope(t, 0, contact-span, contact+span);
        float f = envelope(t, contact-span, contact+span, 1);
        float v = envelope(t, 0, contact, 1);
        float e = w-f;
        if (form == CombatForm.ATARU || form == CombatForm.VAAPAD)
            e += .52F * envelope(t, contact+span, contact+span+(1-contact-span)*.52F, 1);
        float q = envelope(t, 0, contact*.33F, contact*.78F);
        return switch(form) {
            case SHII_CHO -> switch(cut) {
                case OUTWARD -> new Arc(1.38F*(w-f), .16F*w-.09F*f, v, e, 0);
                case RETURN -> new Arc(-1.32F*(w-f), .62F*w-.48F*f, v, -e, 0);
                default -> new Arc(.12F*(w-f), 1.32F*w-.72F*f, v, 0, e);
            };
            case MAKASHI -> switch(cut) {
                case OUTWARD -> new Arc(.12F*w, -.12F*w, v, .13F*e, 0);
                case RETURN -> new Arc(-.46F*q+.28F*f, .23F*q, .88F*v, -.56F*e, 0);
                default -> new Arc(.19F*w-.25F*f, .62F*w-.14F*f, v, .36F*e, .48F*e);
            };
            case SORESU -> switch(cut) {
                case OUTWARD -> new Arc(.32F*(w-f), .2F*w, .48F*v, .72F*e, 0);
                case RETURN -> new Arc(-.42F*(w-f), .08F*w-.1F*f, .55F*v, -.68F*e, 0);
                default -> new Arc(.18F*w, .64F*w-.12F*f, .62F*v, .35F*e, .27F*e);
            };
            case ATARU -> switch(cut) {
                case OUTWARD -> new Arc(1.65F*(w-f), 1.05F*w-.28F*f, v, 1.3F*e, .35F*e);
                case RETURN -> new Arc(-1.72F*(w-f), -.55F*w+.88F*f, v, -1.15F*e, -.4F*e);
                default -> new Arc(-.72F*w+.65F*f, 1.6F*w-.85F*f, .9F*v, .65F*e, 1.1F*e);
            };
            case SHIEN -> switch(cut) {
                case OUTWARD -> new Arc(1.1F*(w-f), .9F*w-.32F*f, .72F*v, -.88F*e, .22F*e);
                case RETURN -> new Arc(-.95F*(w-f), .24F*w+.2F*f, .82F*v, .95F*e, 0);
                default -> new Arc(.65F*w-.9F*f, .7F*w-.58F*f, v, .9F*e, .65F*e);
            };
            case DJEM_SO -> switch(cut) {
                case OUTWARD -> new Arc(.7F*w-.85F*f, 1.45F*w-.75F*f, v, .25F*e, 1.08F*e);
                case RETURN -> new Arc(-1.08F*(w-f), 1.16F*w-.7F*f, v, -.7F*e, .5F*e);
                default -> new Arc(.08F*w, 1.7F*w-.78F*f, v, 0, 1.25F*e);
            };
            case NIMAN -> switch(cut) {
                case OUTWARD -> new Arc(.65F*w-.63F*f, .42F*w+.18F*f, .75F*v, .6F*e, 0);
                case RETURN -> new Arc(-.68F*w+.28F*f, .18F*w-.15F*f, .9F*v, -.6F*e, 0);
                default -> new Arc(.34F*w-.15F*f, .85F*w-.4F*f, .88F*v, .24F*e, .6F*e);
            };
            case JUYO -> switch(cut) {
                case OUTWARD -> new Arc(1.45F*(w-f), .72F*w-.55F*f, v, 1.1F*e, 0);
                case RETURN -> new Arc(-1.5F*(w-f), -.4F*w+.7F*f, .9F*v, -1.2F*e, .2F*e);
                default -> new Arc(1.05F*w-1.2F*f, 1.18F*w-.64F*f, v, .85F*e, .7F*e);
            };
            case VAAPAD -> switch(cut) {
                case OUTWARD -> new Arc(-1.35F*w+1.15F*f, .7F*w-.34F*f, .92F*v, -1.2F*e, .25F*e);
                case RETURN -> new Arc(.92F*w-1.45F*f, 1.18F*w-.48F*f, v, 1.15F*e, .48F*e);
                default -> new Arc(-.8F*w+.9F*f, .42F*w+.62F*f, v, -.9F*e, .9F*e);
            };
        };
    }
}
