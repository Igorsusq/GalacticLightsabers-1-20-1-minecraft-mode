package com.igorsusq.galacticlightsabers.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import java.util.WeakHashMap;

/** Third-person fallback for installations without PlayerAnimator. */
public final class SaberVanillaPose {
    private record Held(CombatPose.Frame frame,CombatPose.Frame second,int sign){}
    private static final WeakHashMap<PlayerModel<?>,Held> FRAMES=new WeakHashMap<>();
    private SaberVanillaPose(){}
    public static void setup(PlayerModel<?> model,LivingEntity entity,float age,float yaw,float pitch){
        FRAMES.remove(model);
        ArticulatedModel.clear(model);
        if(!(entity instanceof AbstractClientPlayer player))return;
        if(!ClientModEvents.animationsEnabled)model.body.zRot=0;
        if(ForceClient.saberThrow(player)){
            if(!ClientModEvents.animationsEnabled){
                int sign=player.getMainArm()==HumanoidArm.RIGHT?1:-1;
                float[] a=ForceHandPose.saberThrow(sign,ForceClient.saberThrowAge(player),pitch);
                (sign==1?model.rightArm:model.leftArm).setRotation(a[0],a[1],a[2]);
                model.rightSleeve.copyFrom(model.rightArm);model.leftSleeve.copyFrom(model.leftArm);
            }
            return;
        }
        if(ForceClient.active(player)&&!ForceClient.telekinetic(player))return;
        if(player.getMainHandItem().getItem() instanceof com.igorsusq.galacticlightsabers.item.BlasterItem
                &&!player.isUsingItem()&&!player.isSwimming()&&!player.isFallFlying()&&!player.swinging){
            BlasterPose.player(model,player,age);
            return;
        }
        float drawPartial=Math.max(0,Math.min(1,age-player.tickCount));
        if(SaberHolster.reach(SaberHolster.phase(player,drawPartial))>0){if(!ClientModEvents.animationsEnabled)SaberHolster.arm(model,player,drawPartial);return;}
        var state=ClientForgeEvents.pose(player);
        if(state==null){
            if(!player.isPassenger()&&!player.isSwimming()&&!player.isFallFlying())
                ArticulatedModel.walk(model,"slim".equals(player.getModelName()),player.walkAnimation.speed());
            if(ClientModEvents.animationsEnabled)return;
            if(ForceClient.telekinetic(player)){
                int sign=player.getMainArm()==HumanoidArm.RIGHT?1:-1;
                ModelPart support=sign==1?model.leftArm:model.rightArm;
                float[] a=ForceHandPose.telekinesis(-sign,ForceClient.charge(player),ForceClient.throwPulse(player),pitch,age);
                support.setRotation(a[0],a[1],a[2]);model.rightSleeve.copyFrom(model.rightArm);model.leftSleeve.copyFrom(model.leftArm);
            }
            return;
        }
        float partial=Math.max(0,Math.min(1,age-player.tickCount));
        int sign=player.getMainArm()==HumanoidArm.RIGHT?1:-1;
        var frame=state.frame(partial,age,sign*yaw,pitch);
        float plant=Math.max(state.techniqueWeight(partial),(float)(1-Math.min(1,player.getDeltaMovement().horizontalDistance()*6)));
        float supportWeight=ForceClient.telekinetic(player)?0:state.supportWeight(partial);
        var second=state.dualWeight(partial)>.001F?state.offhandFrame(partial,age,sign*yaw,pitch):null;
        ArticulatedModel.configure(model,frame,second,state.dualWeight(partial),state.feet(partial),state.joints(partial),sign,"slim".equals(player.getModelName()),1,supportWeight,plant);
        if(ClientModEvents.animationsEnabled)return;
        FRAMES.put(model,new Held(frame,second,sign));
        ModelPart main=sign==1?model.rightArm:model.leftArm;
        ModelPart support=sign==1?model.leftArm:model.rightArm;
        apply(main,frame.shoulder(),frame.main(),sign,1);
        apply(support,frame.supportShoulder(),frame.support(),sign,state.supportWeight(partial));
        var torso=state.body(partial,frame);
        model.body.yRot=rad(sign*torso.yaw());
        model.body.xRot=rad(torso.pitch());
        model.body.zRot=rad(sign*torso.roll());
        var feet=state.feet(partial);
        legs(sign==1?model.rightLeg:model.leftLeg,feet.main(),sign,plant);
        legs(sign==1?model.leftLeg:model.rightLeg,feet.support(),sign,plant);
        if(ForceClient.telekinetic(player)){
            float[] a=ForceHandPose.telekinesis(-sign,ForceClient.charge(player),ForceClient.throwPulse(player),pitch,age);
            support.setRotation(a[0],a[1],a[2]);
        }
        model.rightPants.copyFrom(model.rightLeg);model.leftPants.copyFrom(model.leftLeg);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
        model.jacket.copyFrom(model.body);
    }
    private static void legs(ModelPart part,CombatPose.Angles a,int sign,float weight){
        part.xRot+=rad(a.pitch())*weight;part.yRot+=rad(sign*a.yaw())*weight;part.zRot+=rad(sign*a.roll())*weight;
    }
    private static float rad(float deg){return (float)Math.toRadians(deg);}
    private static void apply(ModelPart part,SaberRig.Point pivot,CombatPose.Angles a,int sign,float weight){
        part.x+=(sign*(float)pivot.x()-part.x)*weight;
        part.z+=((float)pivot.z()-part.z)*weight;
        part.setRotation(part.xRot+(rad(a.pitch())-part.xRot)*weight,
                part.yRot+(rad(sign*a.yaw())-part.yRot)*weight,
                part.zRot+(rad(sign*a.roll())-part.zRot)*weight);
    }
    public static void item(PlayerModel<?> model,HumanoidArm arm,PoseStack pose){
        Held h=FRAMES.get(model);
        if(h==null)return;
        boolean main=arm==(h.sign==1?HumanoidArm.RIGHT:HumanoidArm.LEFT);
        if(!main&&h.second==null)return;
        int sign=main?h.sign:-h.sign;
        var f=main?h.frame:h.second;
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.translate(sign/16F,2/16F,-10/16F);
        var offset=f.itemOffset().mul(1.0/16);
        pose.translate(sign*offset.x(),offset.y(),offset.z());
        pose.mulPose(Axis.ZP.rotationDegrees(sign*f.blade().roll()));
        pose.mulPose(Axis.YP.rotationDegrees(sign*f.blade().yaw()));
        pose.mulPose(Axis.XP.rotationDegrees(f.blade().pitch()));
        pose.translate(-sign/16F,-2/16F,10/16F);
        pose.mulPose(Axis.YP.rotationDegrees(-180));
        pose.mulPose(Axis.XP.rotationDegrees(90));
    }
}


