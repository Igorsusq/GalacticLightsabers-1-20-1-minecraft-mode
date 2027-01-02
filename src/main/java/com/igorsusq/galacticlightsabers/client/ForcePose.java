package com.igorsusq.galacticlightsabers.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.*;
import net.minecraft.world.entity.*;
import java.util.WeakHashMap;
import static com.igorsusq.galacticlightsabers.combat.ForceSelection.*;

public final class ForcePose {
    private static final class State {
        final long start;
        final int kind;
        PartPose[] frozen;
        final java.util.Map<String,float[]> geoFrozen=new java.util.HashMap<>();
        State(long start,int kind){this.start=start;this.kind=kind;}
    }
    private static final WeakHashMap<LivingEntity,State> states=new WeakHashMap<>();
    public static void receive(int id,int kind,long start){
        var level=Minecraft.getInstance().level;
        if(level==null||!(level.getEntity(id) instanceof LivingEntity e))return;
        if(kind==NONE){states.remove(e);return;}
        State old=states.get(e);
        if(old==null||old.kind!=kind||old.start!=start)states.put(e,new State(start,kind));
    }
    static void fields(double now,java.util.function.BiConsumer<LivingEntity,Boolean> draw){
        states.entrySet().removeIf(entry->{
            var e=entry.getKey();
            State s=entry.getValue();
            return e.isRemoved()||!e.isAlive()||e.level()!=Minecraft.getInstance().level||now-s.start>=(s.kind==PUSH?5:60);
        });
        states.forEach((e,s)->{if(s.kind==STASIS||s.kind==CHOKE)draw.accept(e,s.kind==STASIS);});
    }
    // Gecko renderers bypass LivingEntityRenderer and the humanoid pose hook.
    static void applyGeo(LivingEntity e,software.bernie.geckolib.model.GeoModel<?> model,float partial){
        State state=states.get(e);
        if(state==null)return;
        float age=e.level().getGameTime()-state.start+partial;
        if(age<0||age>=60)return;
        if(state.kind==STASIS){
            for(String name:GEO_PARTS)model.getBone(name).ifPresent(b->{
                float[] a=state.geoFrozen.computeIfAbsent(name,k->new float[]{b.getRotX(),b.getRotY(),b.getRotZ(),
                        b.getPosX(),b.getPosY(),b.getPosZ()});
                b.setRotX(a[0]);b.setRotY(a[1]);b.setRotZ(a[2]);
                b.setPosX(a[3]);b.setPosY(a[4]);b.setPosZ(a[5]);
            });
        }else if(state.kind==CHOKE){
            float lift=Math.min(1,Math.min(age/6,(CHOKE_TICKS-age)/5)),sway=(float)Math.sin(age*.36);
            turn(model,"head",.51F,.13F*sway,.06F*sway,lift);
            turn(model,"torso",.16F,.04F*sway,.055F*sway,lift);
            turn(model,"left_arm",1.17F,-.61F,.18F,lift);
            turn(model,"left_forearm",1.57F+.10F*sway,0,0,lift);
            turn(model,"right_arm",.24F,.22F,-.24F,lift);
            turn(model,"right_forearm",.28F,0,0,lift);
            turn(model,"right_leg",.21F+.19F*sway,0,-.09F,lift);
            turn(model,"left_leg",.11F-.19F*sway,0,.09F,lift);
            turn(model,"right_shin",-.41F-.15F*sway,0,0,lift);
            turn(model,"left_shin",-.32F+.15F*sway,0,0,lift);
        }
    }
    private static final String[] GEO_PARTS={"head","torso","hips","right_arm","left_arm","right_forearm",
            "left_forearm","right_leg","left_leg","right_shin","left_shin"};
    private static void turn(software.bernie.geckolib.model.GeoModel<?> model,String name,float x,float y,float z,float w){
        model.getBone(name).ifPresent(b->{
            b.setRotX(b.getRotX()*(1-w)+x*w);
            b.setRotY(b.getRotY()*(1-w)+y*w);
            b.setRotZ(b.getRotZ()*(1-w)+z*w);
        });
    }
    public static void apply(LivingEntity e,EntityModel<?> model,float partial){
        State s=states.get(e);
        if(s==null||!(model instanceof HumanoidModel<?> h))return;
        float age=e.level().getGameTime()-s.start+partial;
        if(age<0||age>=(s.kind==PUSH?5:60))return;
        if(s.kind==STASIS){
            ModelPart[] parts={h.head,h.body,h.rightArm,h.leftArm,h.rightLeg,h.leftLeg};
            if(s.frozen==null){
                s.frozen=new PartPose[parts.length];
                for(int i=0;i<parts.length;i++)s.frozen[i]=parts[i].storePose();
            }else for(int i=0;i<parts.length;i++)parts[i].loadPose(s.frozen[i]);
        }else if(s.kind==CHOKE){
            float lift=Math.min(1,age/8),sway=(float)Math.sin(age*.36);
            h.head.setRotation(-.54F*lift,.15F*sway*lift,.07F*sway*lift);
            for(int sign:new int[]{-1,1}){
                boolean main=(sign==1)==(e.getMainArm()==HumanoidArm.RIGHT);
                if(!(main?e.getMainHandItem():e.getOffhandItem()).isEmpty())continue;
                ModelPart arm=sign==1?h.rightArm:h.leftArm;
                arm.setRotation(arm.xRot+(-2.04F+.04F*sway-arm.xRot)*lift,-sign*.68F*lift,sign*.15F*lift);
            }
            h.rightLeg.setRotation(.14F+sway*.17F,0,.08F);
            h.leftLeg.setRotation(.1F-sway*.17F,0,-.08F);
        }else if(s.kind==LIGHTNING){
            float[] right=ForceHandPose.anglesForHeading(1,1,false,age,e.getXRot(),e.yHeadRot-e.yBodyRot);
            float[] left=ForceHandPose.anglesForHeading(-1,1,false,age,e.getXRot(),e.yHeadRot-e.yBodyRot);
            h.rightArm.setRotation(right[0],right[1],right[2]);
            h.leftArm.setRotation(left[0],left[1],left[2]);
            float pulse=(float)Math.sin(age*.42F);
            h.body.setRotation(h.body.xRot+.035F*pulse,h.body.yRot,h.body.zRot);
        }else if(s.kind==PUSH){
            int side=e.getMainArm()==HumanoidArm.RIGHT?-1:1;
            var arm=side==1?h.rightArm:h.leftArm;
            float[] a=ForceHandPose.anglesForHeading(side,1,true,age,e.getXRot(),e.yHeadRot-e.yBodyRot);
            float f=Math.min(1,(5-age)/2);
            arm.setRotation(arm.xRot+(a[0]-arm.xRot)*f,arm.yRot+(a[1]-arm.yRot)*f,arm.zRot+(a[2]-arm.zRot)*f);
        }
        h.hat.copyFrom(h.head);
        if(h instanceof PlayerModel<?> p){
            p.rightSleeve.copyFrom(h.rightArm);p.leftSleeve.copyFrom(h.leftArm);
            p.rightPants.copyFrom(h.rightLeg);p.leftPants.copyFrom(h.leftLeg);p.jacket.copyFrom(h.body);
        }
    }
}
