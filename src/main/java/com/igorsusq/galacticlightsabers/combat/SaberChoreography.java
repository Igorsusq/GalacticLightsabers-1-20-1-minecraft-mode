package com.igorsusq.galacticlightsabers.combat;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.BasicAttackAnimation;
import yesman.epicfight.api.animation.types.GuardAnimation;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackAnimationProperty;
import yesman.epicfight.gameasset.Armatures;

public final class SaberChoreography {
    private SaberChoreography(){}
    public static AnimationAccessor<BasicAttackAnimation> LEFT,RIGHT,THRUST,RETREAT,STAFF_SWEEP,DUAL_CUT,OVERHEAD,RISING,DIAGONAL,RIPOSTE;
    public static AnimationAccessor<GuardAnimation> DEFLECT,BIND;
    public static void register(AnimationManager.AnimationRegistryEvent e){e.newBuilder("galacticlightsabers",SaberChoreography::build);}
    private static void build(AnimationManager.AnimationBuilder b){
        LEFT=cut(b,"left");RIGHT=cut(b,"right");THRUST=cut(b,"thrust");RETREAT=cut(b,"retreat");
        STAFF_SWEEP=cut(b,"staff_sweep");DUAL_CUT=cut(b,"dual_cut");
        OVERHEAD=cut(b,"overhead");RISING=cut(b,"rising");DIAGONAL=cut(b,"diagonal");RIPOSTE=cut(b,"riposte");
        BIND=b.nextAccessor("saber/bind",a->new GuardAnimation(.08F,a,Armatures.BIPED));
        DEFLECT=b.nextAccessor("saber/deflect",a->new GuardAnimation(.08F,a,Armatures.BIPED));
    }
    private static AnimationAccessor<BasicAttackAnimation> cut(AnimationManager.AnimationBuilder b,String name){
        return b.nextAccessor("saber/"+name,a->new BasicAttackAnimation(.08F,.13F,.26F,.53F,null,Armatures.BIPED.get().toolR,a,Armatures.BIPED)
                .addProperty(AttackAnimationProperty.BASIS_ATTACK_SPEED,1.6F));
    }
    public static AnimationAccessor<? extends yesman.epicfight.api.animation.types.AttackAnimation> directional(CombatForm form,int direction){
        if(form==CombatForm.JAR_KAI)return switch(direction){
            case 1->yesman.epicfight.gameasset.Animations.SWORD_DUAL_AUTO2;
            case 2->DUAL_CUT;case 3->yesman.epicfight.gameasset.Animations.SWORD_DUAL_AUTO3;
            default->yesman.epicfight.gameasset.Animations.DAGGER_DUAL_AUTO4;};
        if(form==CombatForm.STAFF)return switch(direction){
            case 1->STAFF_SWEEP;case 2->yesman.epicfight.gameasset.Animations.TACHI_AUTO3;
            case 3->yesman.epicfight.gameasset.Animations.SPEAR_TWOHAND_AUTO1;
            default->yesman.epicfight.gameasset.Animations.SPEAR_TWOHAND_AUTO2;};
        if(form==CombatForm.TERAS_KASI)return switch(direction){
            case 1->yesman.epicfight.gameasset.Animations.FIST_AUTO2;
            case 2->yesman.epicfight.gameasset.Animations.FIST_AUTO3;
            case 3->yesman.epicfight.gameasset.Animations.FIST_AUTO1;
            default->yesman.epicfight.gameasset.Animations.REVELATION_ONEHAND;};
        return switch(direction){
            case 1->form==CombatForm.DJEM_SO?yesman.epicfight.gameasset.Animations.GREATSWORD_AUTO1:LEFT;
            case 2->form==CombatForm.JUYO?yesman.epicfight.gameasset.Animations.TACHI_AUTO3:RIGHT;
            case 3->THRUST;
            default->form==CombatForm.SORESU?yesman.epicfight.gameasset.Animations.LONGSWORD_LIECHTENAUER_AUTO2:RETREAT;
        };
    }
}
