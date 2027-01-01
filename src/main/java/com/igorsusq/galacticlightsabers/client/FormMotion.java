package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.combat.CombatForm;
import static com.igorsusq.galacticlightsabers.client.CombatPose.*;

/** Original pose offsets and twelve hand-authored procedural attack paths per form. */
final class FormMotion {
    private FormMotion() {}

    private static Stance pose(float p, float y, float r, float bp, float by, float br, float torso) {
        return new Stance(new Angles(p,y,r),new Angles(bp,by,br),torso);
    }

    static Stance ready(CombatForm f) {
        return switch (f) {
            case SHII_CHO -> pose(0,0,3,0,0,0,0);
            case MAKASHI -> pose(-9,33,15,20,20,-28,24);
            case SORESU -> pose(-25,-22,-9,-18,-9,36,-13);
            case ATARU -> pose(22,33,12,-9,19,-38,25);
            case SHIEN -> pose(-12,34,8,2,-5,-35,19);
            case DJEM_SO -> pose(-37,1,-7,-37,0,10,3);
            case NIMAN -> pose(24,-11,-5,28,-6,-10,-8);
            case JUYO -> pose(13,42,18,-16,20,-31,30);
            case VAAPAD -> pose(-18,-31,-16,6,-18,32,-24);
            case JAR_KAI -> pose(-11,18,18,12,16,-14,12);
            case STAFF -> pose(4,-25,8,32,28,15,-18);
            case TERAS_KASI -> pose(-18,10,9,16,8,-8,6);
        };
    }

    static Stance guard(CombatForm f) {
        return switch(f) {
            case SHII_CHO -> pose(-17,-8,4,-3,0,12,0);
            case MAKASHI -> pose(-24,17,14,9,15,-26,18);
            case SORESU -> pose(-33,-17,-8,-17,-7,42,-8);
            case ATARU -> pose(-6,23,10,-16,12,-15,14);
            case SHIEN -> pose(-12,29,8,-14,-13,-33,17);
            case DJEM_SO -> pose(-38,0,-8,-30,0,22,0);
            case NIMAN -> pose(5,-16,-4,18,8,-10,-9);
            case JUYO -> pose(-2,33,17,-20,17,-18,22);
            case VAAPAD -> pose(-18,-29,-16,-8,-12,32,-19);
            case JAR_KAI -> pose(-27,13,16,-4,-22,18,8);
            case STAFF -> pose(-17,28,7,49,42,-8,12);
            case TERAS_KASI -> pose(-30,-4,12,8,7,-17,9);
        };
    }

    record Reaction(float side,float lift){}
    /** Distinct visual responses: compact cover, wrist redirection or broad sweeping deflection. */
    static Reaction reaction(CombatForm form,boolean parry,int line) {
        float sign=(line%2==0?1:-1),height=(line%4<2?1:-1);
        float lateral,vertical;
        switch(form){
            case SHII_CHO -> {lateral=parry?.92F:.70F;vertical=parry?.64F:.40F;}
            case MAKASHI -> {lateral=parry?.68F:.45F;vertical=parry?.36F:.20F;}
            case SORESU -> {lateral=parry?.60F:.34F;vertical=parry?.42F:.25F;}
            case ATARU -> {lateral=parry?1F:.75F;vertical=parry?.82F:.48F;}
            case SHIEN -> {lateral=parry?1F:.66F;vertical=parry?.44F:.36F;}
            case DJEM_SO -> {lateral=parry?.80F:.59F;vertical=parry?.88F:.60F;}
            case NIMAN -> {lateral=parry?.78F:.52F;vertical=parry?.53F:.34F;}
            case JUYO -> {lateral=parry?1F:.82F;vertical=parry?.74F:.53F;}
            case VAAPAD -> {lateral=parry?.96F:.71F;vertical=parry?.69F:.46F;sign=-sign;}
            case JAR_KAI -> {lateral=parry?1.06F:.57F;vertical=parry?.57F:.38F;}
            case STAFF -> {lateral=parry?1.30F:.48F;vertical=parry?.82F:.35F;sign=-sign;}
            case TERAS_KASI -> {lateral=parry?.83F:.58F;vertical=parry?.47F:.33F;}
            default -> throw new IllegalStateException();
        }
        // A parry cuts across the blow. A block yields inward and settles back into cover.
        return new Reaction(sign*lateral,height*vertical);
    }

    /** Form-specific acceleration toward contact, smooth follow-through into recovery.
     * The server contact and both endpoints are fixed. */
    static float tempo(CombatForm form,float t,float contact){
        float drive=switch(form){
            case SHII_CHO -> .32F;case MAKASHI -> .43F;case SORESU -> .16F;
            case ATARU -> .54F;case SHIEN -> .37F;case DJEM_SO -> .53F;
            case NIMAN -> .20F;case JUYO -> .60F;case VAAPAD -> .49F;case JAR_KAI -> .46F;case STAFF -> .39F;case TERAS_KASI -> .44F;
        };
        if(t<=contact){
            float q=Math.max(0,Math.min(1,t/contact));
            return contact*(q-drive*q*(1-q));
        }
        float q=Math.max(0,Math.min(1,(t-contact)/(1-contact)));
        return contact+(1-contact)*(q+drive*q*(1-q));
    }
    static Arc attack(CombatForm form, int cut, float t, float contact) {
        return timedAttack(form,cut,tempo(form,t,contact),contact);
    }
    private static Arc timedAttack(CombatForm form,int cut,float t,float contact){
        // Centre each cut on its server tick without slowing the sweep through the target.
        float span = Math.min(.18F, contact*.52F);
        float focus = envelope(t, contact-span, contact, contact+span);
        Arc a = path(form,cut,t,contact,span);
        float stroke = smooth(t/(contact-span))*smooth((1-t)/(1-contact-span));
        if (focus == 0) return new Arc(a.side(),a.lift(),a.reach(),a.wrist(),a.overhead(),0,stroke);
        Arc mid = path(form,cut,contact,contact,span);
        return new Arc(a.side()-mid.side()*focus, a.lift()-mid.lift()*focus, a.reach(),
                a.wrist()-mid.wrist()*focus, a.overhead()-mid.overhead()*focus, focus, stroke);
    }

    /** Three visual attack lines per server cut; the contact tick never moves. */
    static Arc attack(CombatForm form,int cut,float t,float contact,int variant) {
        t=tempo(form,t,contact);
        Arc base=timedAttack(form,cut,t,contact);
        if(variant%3==0)return base;
        float direction=cut%2==0?-1:1;
        float weight=form==CombatForm.MAKASHI||form==CombatForm.SORESU?.62F:1F;
        float pre=envelope(t,0,contact*.48F,contact);
        float post=envelope(t,contact,contact+(1-contact)*.56F,1);
        float side=(variant%3==1?1:-1)*direction*weight;
        Arc extra=variant%3==1
                ?new Arc(.62F*side*(pre-post),.72F*weight*pre-.50F*weight*post,0,.54F*side*(pre-post),.45F*pre,0,0)
                :new Arc(-.53F*side*pre+.76F*side*post,-.57F*weight*pre+.55F*weight*post,0,-.7F*side*pre+.39F*side*post,-.38F*pre,0,0);
        return base.plus(extra,1);
    }

    private static Arc path(CombatForm form, int cut, float t, float contact, float span) {
        // Windup peaks before server contact; the follow-through peaks just after it.
        float w = envelope(t, 0, contact-span, contact+span);
        float f = envelope(t, contact-span, contact+span, 1);
        float v = envelope(t, 0, contact, 1);
        // Offset shoulder preparation and wrist recovery from the blade sweep.
        // Both offsets vanish at contact and at the clip boundaries.
        float load=envelope(t,0,contact*.38F,contact);
        float release=envelope(t,contact,contact+(1-contact)*.42F,1);
        w+=.12F*load*(1-w);
        f+=.14F*release*(1-f);
        float e = w-f;
        if (form == CombatForm.ATARU || form == CombatForm.VAAPAD)
            e += .52F * envelope(t, contact+span, contact+span+(1-contact-span)*.52F, 1);
        float q = envelope(t, 0, contact*.33F, contact*.78F);
        if(form==CombatForm.STAFF){
            Arc line=staffPath(cut,t,contact,w,f,v,q);
            float lead=(cut%2==0?-1:1);
            return new Arc(.78F*line.side(),.84F*line.lift(),line.reach(),
                    .68F*line.wrist()+lead*(.26F*load-.38F*release),
                    .76F*line.overhead());
        }
        if (cut >= 7) return finish(form,cut,t,contact,w,f,v,q);
        if (cut >= 4) return secondPhrase(form, cut, t, contact, w, f, v, q);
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
            case JAR_KAI -> switch(cut){
                case OUTWARD -> new Arc(1.30F*e,.48F*w-.22F*f,1.05F*v,.82F*e,.18F*w);
                case RETURN -> new Arc(-1.44F*e,.32F*w+.30F*f,v,-.94F*e,-.24F*w);
                default -> new Arc(.68F*e,1.11F*w-.70F*f,.98F*v,.54F*e,.72F*w);
            };
            case TERAS_KASI -> switch(cut){
                case OUTWARD -> new Arc(.91F*e,.27F*w-.34F*f,1.08F*v,.38F*e,.08F*w);
                case RETURN -> new Arc(-.98F*e,.45F*w-.35F*f,1.04F*v,-.51F*e,.13F*w);
                default -> new Arc(.38F*e,.95F*w-.64F*f,1.11F*v,.34F*e,.54F*w);
            };
            case STAFF -> switch(cut){
                case OUTWARD -> new Arc(1.64F*e,.31F*w+.25F*f,.94F*v,1.64F*e,.28F*w);
                case RETURN -> new Arc(-1.66F*e,.65F*w-.38F*f,v,-1.62F*e,-.36F*w);
                default -> new Arc(.67F*e,1.42F*w-.68F*f,1.01F*v,1.13F*e,.86F*w);
            };
            case VAAPAD -> switch(cut) {
                case OUTWARD -> new Arc(-1.35F*w+1.15F*f, .7F*w-.34F*f, .92F*v, -1.2F*e, .25F*e);
                case RETURN -> new Arc(.92F*w-1.45F*f, 1.18F*w-.48F*f, v, 1.15F*e, .48F*e);
                default -> new Arc(-.8F*w+.9F*f, .42F*w+.62F*f, v, -.9F*e, .9F*e);
            };
        };
    }

    private static Arc staffPath(int cut,float t,float contact,float w,float f,float v,float q){
        float e=w-f;
        float r=envelope(t,contact,contact+(1-contact)*.58F,1);
        return switch(cut){
            case 1 -> new Arc(1.82F*e,.28F*w-.23F*f,v,1.52F*e+.44F*r,.12F*w);
            case 2 -> new Arc(-1.88F*e,-.18F*w+.36F*f,v,-1.62F*e-.42F*r,-.20F*w);
            case 3 -> new Arc(.56F*w-.98F*f,1.55F*w-.97F*f,v,.96F*e,1.25F*e);
            case 4 -> new Arc(-1.58F*w+1.25F*f,-.72F*w+.80F*f,.98F*v,-1.45F*e-.65F*r,-.56F*e);
            case 5 -> new Arc(1.42F*w-1.65F*f,1.02F*w-.48F*f,v,1.28F*e+.90F*r,.60F*e);
            case 6 -> new Arc(-.48F*w+.83F*f,1.62F*w-.92F*f,1.07F*v,-1.34F*e-.55F*r,1.48F*w);
            case 7 -> new Arc(1.54F*e-.74F*q,-.48F*w+.65F*f,v,1.27F*e-.94F*r,-.46F*w);
            case 8 -> new Arc(-1.52F*e+.68F*q,.84F*w-.62F*f,v,-1.34F*e+.80F*r,.52F*w);
            case 9 -> new Arc(.28F*w-.64F*f+.52F*q,-1.15F*w+.91F*f,1.12F*v,.74F*e-.78F*r,-.78F*e);
            case 10 -> new Arc(-1.32F*w+1.72F*f,1.20F*w+.46F*f,v,-1.40F*e-.72F*r,1.02F*e);
            case 11 -> new Arc(1.68F*w-1.41F*f,-.98F*w-.46F*f,v,1.46F*e+.91F*r,-.76F*e);
            default -> new Arc(-.86F*w+1.11F*f+.62F*q,1.48F*w-.82F*f,1.06F*v,-1.25F*e+.65F*r,1.28F*e);
        };
    }

    // q loads the opposite shoulder. The wrist rolls back after the only hit.
    private static Arc secondPhrase(CombatForm form, int cut, float t, float contact,
                                    float w, float f, float v, float q) {
        float a = w-f;
        float r = envelope(t, contact, contact+.58F*(1-contact), 1);
        float snap = envelope(t, contact*.52F, contact, contact+.7F*(1-contact));
        return switch (form) {
            case SHII_CHO -> switch (cut) {
                case 4 -> new Arc(-1.35F*a,-.58F*w+.85F*f,v,-a+.38F*r,-.32F*a);
                case 5 -> new Arc(1.48F*a,.35F*q-.5F*f,v,1.15F*a-.44F*r,.2F*q);
                default -> new Arc(-.64F*a,1.47F*w-.58F*f,v,-.55F*a,1.24F*a);
            };
            case MAKASHI -> switch (cut) {
                case 4 -> new Arc(.56F*q-.24F*a,-.38F*w+.25F*f,snap,.65F*q-.4F*r,0);
                case 5 -> new Arc(-.76F*a,.44F*w-.18F*f,.78F*v,-.8F*a+.34F*r,.22F*a);
                default -> new Arc(-.48F*q+.12F*f,.3F*q-.22F*w,1.18F*snap,.64F*r-.34F*q,-.3F*a);
            };
            case SORESU -> switch (cut) {
                case 4 -> new Arc(-.52F*a,.56F*w,.64F*v,-.86F*a-.55F*r,.36F*a);
                case 5 -> new Arc(.48F*a,-.23F*w+.36F*f,.66F*snap,.64F*a-.42F*r,-.22F*a);
                default -> new Arc(.32F*q-.26F*a,.68F*w-.3F*f,.8F*v,.85F*q-.5F*r,.55F*a);
            };
            case ATARU -> switch (cut) {
                case 4 -> new Arc(-1.54F*a,.86F*w+.68F*f,v,-1.34F*a-.96F*r,.85F*a);
                case 5 -> new Arc(1.48F*a,-.76F*w+1.18F*f,v,1.26F*a+.9F*r,-.72F*a);
                default -> new Arc(1.16F*a-.52F*q,1.55F*w-.64F*f,1.1F*v,1.12F*a+.78F*r,1.22F*a);
            };
            case SHIEN -> switch (cut) {
                case 4 -> new Arc(-1.18F*a,-.46F*w+.72F*f,.86F*v,1.12F*a+.5F*r,-.45F*a);
                case 5 -> new Arc(.84F*a,.64F*w+.23F*f,.92F*snap,-1.25F*a-.74F*r,.32F*a);
                default -> new Arc(-.96F*a+.34F*q,1.1F*w-.59F*f,v,1.18F*a+.62F*r,.85F*a);
            };
            case DJEM_SO -> switch (cut) {
                case 4 -> new Arc(-1.26F*a,.68F*w-.45F*f,v,-.95F*a,.46F*a);
                case 5 -> new Arc(1.04F*a,-.5F*w+.92F*f,v,.78F*a,-.76F*a);
                default -> new Arc(.52F*a-.45F*q,1.56F*w-.94F*f,1.15F*snap,.28F*a,1.36F*a);
            };
            case NIMAN -> switch (cut) {
                case 4 -> new Arc(.86F*a,-.38F*w+.64F*f,.88F*v,.72F*a+.56F*r,-.35F*a);
                case 5 -> new Arc(-.54F*q+.12F*f,.48F*q-.2F*w,snap,-.8F*q+.46F*r,.14F*a);
                default -> new Arc(-.95F*a,.86F*w-.44F*f,.94F*v,-.82F*a-.52F*r,.72F*a);
            };
            case JUYO -> switch (cut) {
                case 4 -> new Arc(-1.48F*a,1.02F*w-.8F*f,v,-1.28F*a-.48F*r,.46F*a);
                case 5 -> new Arc(1.59F*a,-.6F*w+.86F*f,snap,1.16F*a+.68F*r,-.52F*a);
                default -> new Arc(-1.18F*a+.48F*q,1.29F*w-.84F*f,1.12F*v,-1.08F*a,1.02F*a);
            };
            case JAR_KAI -> switch(cut){
                case 4 -> new Arc(-1.38F*a,.61F*w-.25F*f,v,-.86F*a-.44F*r,.21F*q);
                case 5 -> new Arc(1.38F*a,-.42F*w+.76F*f,snap,.93F*a+.64F*r,-.42F*a);
                default -> new Arc(-.74F*a+.27F*q,1.23F*w-.58F*f,1.08F*v,-.76F*a,.92F*a);
            };
            case TERAS_KASI -> switch(cut){
                case 4 -> new Arc(-1.04F*a,.40F*w-.32F*f,v,-.54F*a,.19F*q);
                case 5 -> new Arc(.92F*a,-.48F*w+.64F*f,snap,.59F*a,-.31F*a);
                default -> new Arc(-.72F*a+.15F*q,1.15F*w-.56F*f,1.15F*v,-.41F*a,.71F*a);
            };
            case STAFF -> switch(cut){
                case 4 -> new Arc(-1.61F*a,.71F*w-.32F*f,.92F*v,-1.48F*a-.72F*r,.49F*a);
                case 5 -> new Arc(1.54F*a,-.48F*w+.86F*f,snap,1.53F*a+.78F*r,-.58F*a);
                default -> new Arc(.78F*a-.37F*q,1.38F*w-.83F*f,1.03F*v,1.26F*a+.66F*r,1.17F*a);
            };
            case VAAPAD -> switch (cut) {
                case 4 -> new Arc(1.46F*a,-.62F*w+.98F*f,v,1.28F*a+1.17F*r,-.63F*a);
                case 5 -> new Arc(-1.42F*a,.86F*w+.54F*f,.95F*v,-1.36F*a-1.08F*r,.68F*a);
                default -> new Arc(1.32F*a-.62F*q,1.17F*w-.64F*f,1.06F*snap,1.25F*a+.94F*r,1.08F*a);
            };
        };
    }

    // Two more three-beat phrases. Width, high line, point extension, rotation
    // and feint are independent so the styles keep their own silhouettes.
    private record Style(float width, float high, float drive, float roll, float feint) {}
    private static final Style CLASSIC = new Style(1.27F,.85F,.92F,.76F,.32F);
    private static final Style DUEL = new Style(.53F,.43F,1.15F,.62F,.88F);
    private static final Style SHELL = new Style(.61F,.58F,.72F,.86F,.36F);
    private static final Style WHEEL = new Style(1.42F,1.24F,1.04F,1.32F,.74F);
    private static final Style DEFLECT = new Style(1.08F,.84F,.88F,-1.06F,.58F);
    private static final Style POWER = new Style(.96F,1.46F,1.13F,.65F,.20F);
    private static final Style FLOW = new Style(.82F,.78F,.95F,.8F,.65F);
    private static final Style RUSH = new Style(1.47F,1.06F,1.12F,1.08F,.46F);
    private static final Style REVERSE = new Style(1.32F,1.12F,1.04F,-1.25F,.96F);

    private static Arc finish(CombatForm form, int cut, float t, float contact,
                              float w, float f, float v, float q) {
        Style s = switch(form) {
            case SHII_CHO -> CLASSIC;
            case MAKASHI -> DUEL;
            case SORESU -> SHELL;
            case ATARU -> WHEEL;
            case SHIEN -> DEFLECT;
            case DJEM_SO -> POWER;
            case NIMAN -> FLOW;
            case JUYO -> RUSH;
            case VAAPAD -> REVERSE;
            case JAR_KAI -> new Style(1.36F,.91F,1.06F,.98F,.69F);
            case STAFF -> new Style(1.60F,1.21F,.99F,1.52F,.54F);
            case TERAS_KASI -> new Style(1.02F,.93F,1.12F,.52F,.61F);
        };
        float a=w-f, x=s.width*a, h=s.high*a, twist=s.roll*a;
        float bait=q*s.feint;
        float close=envelope(t,contact+.12F,contact+.60F*(1-contact),1);
        float lunge=envelope(t,contact*.48F,contact,contact+.8F*(1-contact))*s.drive;
        float reach=s.drive*v;
        return switch(cut) {
            // Inside riposte, outside riposte, rising point through centre.
            case 7 -> new Arc(x-.76F*bait,-.58F*h+.33F*close,lunge,twist-.68F*close,-.45F*h);
            case 8 -> new Arc(-x+.52F*bait,.54F*h+.5F*close,reach,-twist+.82F*close,.42F*h);
            case 9 -> new Arc(.32F*x-.87F*bait,-.78F*h+.25F*bait,lunge,.65F*twist-.52F*close,-.81F*h);
            // High reverse sweep, low draw cut, closing diagonal and wrist recovery.
            case 10 -> new Arc(-1.06F*x,.72F*s.high*(w+f)-.6F*bait,reach,-.84F*twist-.68F*close,.56F*a);
            case 11 -> new Arc(.94F*x-.72F*bait,-.46F*s.high*(w+f)+.68F*bait,lunge,1.1F*twist+.72F*close,-.32F*a);
            default -> new Arc(-.64F*x+.94F*bait,1.06F*h+.48F*close,reach,-.92F*twist+.82F*close,.94F*h);
        };
    }
}
