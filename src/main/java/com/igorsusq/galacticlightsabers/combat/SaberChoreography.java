package com.igorsusq.galacticlightsabers.combat;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.BasicAttackAnimation;
import yesman.epicfight.api.animation.types.GuardAnimation;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackAnimationProperty;
import yesman.epicfight.gameasset.Armatures;

public final class SaberChoreography {
    private SaberChoreography(){}
    public static AnimationAccessor<BasicAttackAnimation> LEFT,RIGHT,THRUST,RETREAT,STAFF_SWEEP,DUAL_CUT;
    public static AnimationAccessor<GuardAnimation> DEFLECT;
    public static void register(AnimationManager.AnimationRegistryEvent e){e.newBuilder("galacticlightsabers",SaberChoreography::build);}
    private static void build(AnimationManager.AnimationBuilder b){
        LEFT=cut(b,"left");RIGHT=cut(b,"right");THRUST=cut(b,"thrust");RETREAT=cut(b,"retreat");
        STAFF_SWEEP=cut(b,"staff_sweep");DUAL_CUT=cut(b,"dual_cut");
        DEFLECT=b.nextAccessor("saber/deflect",a->new GuardAnimation(.08F,a,Armatures.BIPED));
    }
    private static AnimationAccessor<BasicAttackAnimation> cut(AnimationManager.AnimationBuilder b,String name){
        return b.nextAccessor("saber/"+name,a->new BasicAttackAnimation(.08F,.13F,.26F,.53F,null,Armatures.BIPED.get().toolR,a,Armatures.BIPED)
                .addProperty(AttackAnimationProperty.BASIS_ATTACK_SPEED,1.6F));
    }
    public static AnimationAccessor<BasicAttackAnimation> directional(int direction){
        return switch(direction){case 1->LEFT;case 2->RIGHT;case 3->THRUST;default->RETREAT;};
    }
}
