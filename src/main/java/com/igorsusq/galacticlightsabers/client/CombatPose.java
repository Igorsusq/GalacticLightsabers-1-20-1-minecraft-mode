package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.combat.CombatForm;

/** Continuous shared pose for first person, PlayerAnimator and humanoid NPCs. */
final class CombatPose {
    static final int IDLE = 0, OUTWARD = 1, RETURN = 2, HIGH = 3, BLOCK = CombatForm.CUTS + 1;
    private static final int RESET_AFTER = 24;
    private int sinceSwing = RESET_AFTER + 1, lastSwing = -1, cut, attackVariant, reactionSerial;
    private final int[] variants=new int[CombatForm.CUTS+1];
    private boolean blocking,dualRequested,staff;
    private boolean binding;
    private float oldBind,bindWeight,hitSide;
    private int hitAge=12;
    void bind(boolean active){binding=active;}
    float pressure(float partial){return smooth(oldBind+partial*(bindWeight-oldBind));}
    void wound(float lateral){hitAge=-1;hitSide=(float)Math.tanh(lateral*1.6);}
    float woundWeight(float partial){return envelope(hitAge+partial,0,1.6F,9);}
    private int technique,techniqueAge;
    void technique(int kind,int age){technique=kind;techniqueAge=age;}
    float techniqueWeight(float partial){return com.igorsusq.galacticlightsabers.combat.TechniqueRules.motion(technique,techniqueAge+partial);}
    int techniqueKind(){return technique;}
    float leapTuckWeight(float partial){return leapTuck(partial);}
    float leapLandingWeight(float partial){return leapLanding(partial);}
    private float leapTuck(float partial){
        return com.igorsusq.galacticlightsabers.combat.TechniqueRules.isLeap(technique)?com.igorsusq.galacticlightsabers.combat.TechniqueRules.leapTuck(techniqueAge+partial):0;
    }
    private float leapLanding(float partial){
        return com.igorsusq.galacticlightsabers.combat.TechniqueRules.isLeap(technique)?com.igorsusq.galacticlightsabers.combat.TechniqueRules.leapLanding(techniqueAge+partial):0;
    }
    /** Separate torso weight transfer; shoulders and weapons remain solved by the grip rig. */
    Angles body(float partial,Frame frame){
        Arc a=arc(partial);
        float side=(float)Math.tanh(a.side());
        float dodge=technique>=2&&technique<=4?techniqueWeight(partial):0;
        int direction=com.igorsusq.galacticlightsabers.combat.TechniqueRules.side(technique);
        float tuck=leapTuck(partial),land=leapLanding(partial);
        float roll=7*side*(1-.45F*guard(partial))+direction*15*dodge-5*tuck;
        float hit=woundWeight(partial);
        float brace=pressure(partial);
        float impact=recoil(partial);
        // A hit must travel through the torso, not just rotate the struck arm:
        // the ribs turn away from the incoming line while the pelvis/feet counter-steer.
        roll+=hitSide*hit*11;
        float counterTurn=-5.5F*(float)Math.tanh(a.side()*.72F+a.wrist()*.38F)*(1-.55F*brace);
        counterTurn-=hitSide*hit*10F;
        // The chest briefly folds under impact, then the recoil envelope restores the guard.
        float impactFold=hit*(8F+4F*Math.abs(hitSide))+impact*2.5F;
        float lean=3.5F*transfer(partial)+frame.lean()+9*brace-16*hit+17*tuck+15*land-8*(technique==4?dodge:0)-impactFold;
        return new Angles(lean,frame.turn()+counterTurn,
                Math.max(-20,Math.min(20,roll)));
    }
    private float oldDual,dual;
    void setDual(boolean value){dualRequested=value;}
    void setStaff(boolean value){staff=value;}
    float dualWeight(float pt){return smooth(oldDual+pt*(dual-oldDual));}
    private float oldFree, free;
    private float oldGuard, guard, oldGrip, grip, oldRecoil, recoil, pendingImpact;
    private float oldDeflect, deflect, oldLift, reactionLift, pendingDeflect, pendingLift;
    private int carryAge = 3, carryDuration = 3;
    private Arc carry = Arc.REST;
    private CombatForm form = CombatForm.SHII_CHO, attackForm = form;
    private Stance before = FormMotion.ready(form), stance = before;

    void setForm(CombatForm next) { form = next == null ? CombatForm.SHII_CHO : next; }
    void guardImpact(boolean parry) {
        float magnitude=parry?1F:.55F;
        if(magnitude<pendingImpact)return;
        pendingImpact=magnitude;
        var reaction=FormMotion.reaction(form,parry,reactionSerial++%4);
        pendingDeflect=reaction.side()*magnitude;
        pendingLift=reaction.lift()*magnitude;
    }

    record Arc(float side, float lift, float reach, float wrist, float overhead, float focus, float stroke) {
        Arc(float side, float lift, float reach, float wrist, float overhead) {
            this(side,lift,reach,wrist,overhead,0,0);
        }
        static final Arc REST = new Arc(0,0,0,0,0);
        Arc plus(Arc other, float weight) {
            return new Arc(side + other.side * weight, lift + other.lift * weight,
                    reach + other.reach * weight, wrist + other.wrist * weight,
                    overhead + other.overhead * weight, focus + other.focus * weight, stroke + other.stroke * weight);
        }
    }

    void tick(boolean raised, int swing) { tick(raised, swing, true, 0); }

    /** forcedCut 1..12 = server attack event, -1 = cancel, 0 = ordinary swing sampling. */
    void tick(boolean raised, int swing, boolean freeHand, int forcedCut) {
        oldBind=bindWeight;
        bindWeight=approach(bindWeight,binding,binding?.5F:.33334F);
        if(hitAge<12)hitAge++;
        boolean cancel = forcedCut < 0;
        boolean start = !raised && !cancel && (forcedCut > 0 ||
                (swing >= 0 && (lastSwing < 0 || swing < lastSwing)));
        if (start && forcedCut == 0 && !blocking && sinceSwing + 1 < attackForm.duration(cut)) start = false;
        if (start || cancel || (raised && !blocking)) {
            carry = baseArc(1);
            carryAge = 0;
            carryDuration = cancel ? 4 : raised ? 3 : 2;
        } else if (carryAge < carryDuration) carryAge++;

        oldDual=dual;dual=approach(dual,dualRequested,1F/3);
        oldFree = free;
        free = approach(free, freeHand, 1F/3);
        oldGrip = grip;
        grip = approach(grip, freeHand && (staff || !form.oneHanded()), 1F/3);
        oldGuard = guard;
        guard = approach(guard, raised, .5F);
        oldRecoil = recoil;
        recoil = Math.max(pendingImpact, Math.max(0, recoil-(raised ? .29F : .34F)));
        oldDeflect=deflect; oldLift=reactionLift;
        if(pendingImpact>0){
            deflect=pendingDeflect;
            reactionLift=pendingLift;
        }else{
            float k=oldRecoil>0?recoil/oldRecoil:0;
            deflect*=k; reactionLift*=k;
        }
        pendingImpact = 0;
        before = stance;
        stance = stance.toward((raised ? FormMotion.guard(form) : FormMotion.ready(form)), .36F);

        if (raised || cancel) {
            cut = 0;
            sinceSwing = RESET_AFTER + 1;
        } else {
            if (sinceSwing <= RESET_AFTER) sinceSwing++;
            if (start) {
                cut = forcedCut > 0 ? forcedCut : (sinceSwing > RESET_AFTER ? OUTWARD : cut % CombatForm.CUTS + 1);
                attackForm = form;
                attackVariant=variants[Math.max(0,Math.min(CombatForm.CUTS,cut))]++%3;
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
    float supportWeight(float partial) { return Math.max(dualWeight(partial),smooth(oldFree + partial * (free - oldFree))); }
    float grip(float partial) { return smooth(oldGrip + partial * (grip - oldGrip)); }
    float recoil(float partial) { return oldRecoil + smooth(partial)*(recoil-oldRecoil); }
    Stance stance(float partial) { return before.toward(stance, smooth(partial)); }
    float progress(float partial) { return Math.min(1, (sinceSwing + partial) / attackForm.duration(cut)); }
    boolean started() { return sinceSwing == 0; }
    /** Advance a newly observed NPC strike to the replicated server clock; never rewind a clip. */
    void synchronizeStrikeAge(int elapsed) {
        if(!blocking&&cut>0&&elapsed>=0)sinceSwing=Math.max(sinceSwing,Math.min(elapsed,attackForm.duration(cut)));
    }

    private Arc baseArc(float partial) {
        if (blocking || clip()==IDLE)
            return carryAge >= carryDuration ? Arc.REST : Arc.REST.plus(carry, 1-smooth((carryAge+partial)/carryDuration));
        float t = progress(partial);
        float contact = (float)attackForm.impact(cut)/attackForm.duration(cut);
        Arc next=FormMotion.attack(attackForm, cut, t, contact, attackVariant);
        if(carryAge>=carryDuration || carry.equals(Arc.REST))return next;
        // Interrupted strokes share one motion budget. Finish blending before impact.
        float mix=smooth(t/Math.min(contact*.72F, (float)carryDuration/attackForm.duration(cut)));
        return Arc.REST.plus(carry,1-mix).plus(next,mix);
    }

    Arc arc(float partial){
        Arc base=baseArc(partial);
        float dual=dualWeight(partial);
        if(dual>0&&clip()!=IDLE&&clip()!=BLOCK){
            float drive=1-dual*(1-com.igorsusq.galacticlightsabers.combat.DualBladeRules.drive(cut,false));
            base=Arc.REST.plus(base,drive);
        }
        float brace=pressure(partial);
        if(brace>0)base=Arc.REST.plus(base,1-brace).plus(new Arc(.20F,.20F,.48F,-.44F,.08F,0,.32F),brace);
        float hit=woundWeight(partial);
        if(hit>0)base=base.plus(new Arc(.40F*hitSide,-.31F,-.12F,.32F*hitSide,0),hit*(1-base.focus()));
        float w=techniqueWeight(partial);
        if(w<=0)return base;
        int direction=com.igorsusq.galacticlightsabers.combat.TechniqueRules.side(technique);
        if(technique==1)return base.plus(new Arc(.68F,.52F,.13F,.55F,.20F,0,.2F),w);
        if(com.igorsusq.galacticlightsabers.combat.TechniqueRules.isLeap(technique)){
            // At blade contact let the aimed cut lead instead of adding the jump's guard arc.
            float scale=1-.90F*base.focus();
            return base.plus(new Arc(.35F,.56F,.25F,.38F,.32F),leapTuck(partial)*scale)
                    .plus(new Arc(-.25F,-.42F,.08F,-.3F,0),leapLanding(partial)*scale);
        }
        return base.plus(new Arc(direction*.70F,technique==5?.85F:-.23F,-.15F,direction*.60F,.1F),w);
    }
    record JointStyle(float elbow,float wrist,float knee,float followThrough){}
    JointStyle joints(float partial){
        JointStyle base=switch(clip()==IDLE||blocking?form:attackForm){
            case SHII_CHO -> new JointStyle(.84F,.85F,.95F,.85F);
            case MAKASHI -> new JointStyle(.66F,1.30F,.65F,.70F);
            case SORESU -> new JointStyle(1.05F,.65F,1.10F,.60F);
            case ATARU -> new JointStyle(.85F,1.0F,1.35F,1.35F);
            case SHIEN -> new JointStyle(.92F,1.12F,.90F,1.05F);
            case DJEM_SO -> new JointStyle(1.12F,.80F,1.25F,1.10F);
            case NIMAN -> new JointStyle(.80F,.90F,.85F,.80F);
            case JUYO -> new JointStyle(.90F,1.18F,1.15F,1.40F);
            case VAAPAD -> new JointStyle(.95F,1.27F,1.05F,1.30F);
            case JAR_KAI -> new JointStyle(.77F,1.19F,.94F,1.16F);
            case STAFF -> new JointStyle(.94F,1.35F,1.19F,1.27F);
            case TERAS_KASI -> new JointStyle(1.13F,.71F,1.39F,1.08F);
        };
        Arc a=arc(partial);
        float drive=Math.min(1,Math.max(0,a.reach()));
        return new JointStyle(base.elbow*(1-.16F*drive+.12F*guard(partial)),
                base.wrist,base.knee*(1+.24F*pressure(partial)+.32F*woundWeight(partial)+.18F*drive+.38F*leapTuck(partial)+.3F*leapLanding(partial)),base.followThrough);
    }

    // Load the back leg before the weapon moves through centre, then settle
    // over the lead foot while the wrists finish the cut.
    private float transfer(float partial){
        if(blocking||clip()==IDLE)return 0;
        float t=progress(partial),c=(float)attackForm.impact(cut)/attackForm.duration(cut);
        return envelope(t,c*.38F,c+(1-c)*.13F,1)-.62F*envelope(t,0,c*.32F,c);
    }

    record Footwork(Angles main,Angles support){}
    Footwork feet(float partial){
        Arc a=arc(partial);
        float g=guard(partial),r=recoil(partial);
        float weight=switch(clip()==IDLE||blocking?form:attackForm){
            case SHII_CHO -> .82F;case MAKASHI -> .69F;case SORESU -> .45F;
            case ATARU -> 1.18F;case SHIEN -> .86F;case DJEM_SO -> 1.04F;
            case NIMAN -> .60F;case JUYO -> 1.12F;case VAAPAD -> 1.02F;case JAR_KAI -> .92F;case STAFF -> 1.10F;case TERAS_KASI -> 1.28F;
        };
        float step=transfer(partial)*weight*(1-pressure(partial));
        float lateral=(float)Math.tanh(a.side())*weight;
        // The pelvis counter-rotates against the shoulder line. Each hip drives
        // its own leg, while the independent hand/hilt solver keeps its anchors.
        float pelvis=(float)Math.tanh(a.side()-.45F*a.wrist())*weight;
        float hipTurn=8*pelvis*(1-.45F*g);
        float brace=pressure(partial),stumble=woundWeight(partial);
        float drive=Math.min(1,a.reach())*weight;
        float load=(float)Math.tanh(a.lift())*weight;
        // Pure animation: opposite-foot support and opening of the stance.
        float kick=(form==CombatForm.TERAS_KASI&&clip()!=IDLE&&clip()!=BLOCK&&cut%3==0)?48*drive:0;
        float move=technique==1?0:techniqueWeight(partial);
        float side=com.igorsusq.galacticlightsabers.combat.TechniqueRules.side(technique)*move;

        float tuck=leapTuck(partial),land=leapLanding(partial);
        if(technique==7)tuck=Math.min(1,tuck*1.22F);
        if(com.igorsusq.galacticlightsabers.combat.TechniqueRules.isLeap(technique))move=0;
        float impactSide=hitSide*stumble;
        // The struck-side foot braces while the opposite foot makes a small
        // counter-step. Mirroring the hit direction mirrors the recovery.
        return new Footwork(new Angles(-6*step-13*drive+5*load+5*g+7*r-kick-12*brace+14*stumble-66*tuck-22*land-12*move,
                        6*lateral-4*g+11*tuck-hipTurn+8*impactSide,
                        -5-4*g-4*lateral+22*side-7*tuck-5*stumble),
                new Angles(4*step+10*drive-4*load-5*g-5*r+11*brace-10*stumble-39*tuck+17*land+10*move,
                        -7*lateral+5*g-8*tuck-hipTurn-6*impactSide,
                        5+4*g-4*lateral+14*side+5*tuck+8*stumble));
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
    record Frame(Angles main, Angles support, Angles blade, float grip, float turn, float lean,
                 SaberRig.Point shoulder, SaberRig.Point supportShoulder, SaberRig.Point itemOffset, SaberRig.Point hand, SaberRig.Point axis,
                 SaberRig.Point elbowMain, SaberRig.Point elbowSupport) {}
    Frame frame(float partial, float age) {
        return frame(partial,age,0,0);
    }
    Frame frame(float partial, float age, float yaw, float pitch) {
        Frame main=SaberRig.solve(arc(partial), stance(partial), grip(partial), guard(partial), recoil(partial), age, yaw, pitch,
                oldDeflect+smooth(partial)*(deflect-oldDeflect), oldLift+smooth(partial)*(reactionLift-oldLift),staff,true);
        float mix=dualWeight(partial);
        if(mix<=0)return main;
        Frame second=offhandFrame(partial,age,yaw,pitch);
        Angles other=main.support.toward(new Angles(second.main.pitch,-second.main.yaw,-second.main.roll),mix);
        var opposite=new SaberRig.Point(-second.shoulder.x(),second.shoulder.y(),second.shoulder.z());
        var root=main.supportShoulder.mul(1-mix).add(opposite.mul(mix));
        var hand=new SaberRig.Point(1,SaberRig.SECOND+(SaberRig.MAIN-SaberRig.SECOND)*mix,0).rotate(other).add(root);
        var elbow=ArticulatedRig.solve(root,hand,5.8,5.8,new SaberRig.Point(1,.1,.35)).joint();
        return new Frame(main.main,other,main.blade,main.grip,main.turn,main.lean,main.shoulder,root,main.itemOffset,
                main.hand,main.axis,main.elbowMain,elbow);
    }
    Frame offhandFrame(float partial,float age,float yaw,float pitch){
        Arc primary=baseArc(partial);
        // An independent mirrored attack: odd cuts lead with the main blade,
        // even cuts lead with the support blade; every third cut crosses.
        float lead=com.igorsusq.galacticlightsabers.combat.DualBladeRules.drive(cut,true);
        float g=guard(partial);
        Arc a=new Arc(primary.side()*lead,-primary.lift()*.72F,primary.reach()*lead,
                -primary.wrist()*.82F*lead,primary.overhead()*.65F*lead,primary.focus()*lead,primary.stroke()*lead);
        Stance off=FormMotion.ready(CombatForm.JAR_KAI).toward(FormMotion.guard(CombatForm.JAR_KAI),g);
        return SaberRig.solve(a,off,0,g,recoil(partial),age,-yaw,pitch,-deflect*.85F,reactionLift*.65F,false,true);
    }
}
