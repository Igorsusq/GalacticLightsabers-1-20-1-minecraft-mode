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
    private record Held(CombatPose.Frame frame,int sign){}
    private static final WeakHashMap<PlayerModel<?>,Held> FRAMES=new WeakHashMap<>();
    private SaberVanillaPose(){}
    public static void setup(PlayerModel<?> model,LivingEntity entity,float age,float yaw,float pitch){
        FRAMES.remove(model);
        if(ClientModEvents.animationsEnabled||!(entity instanceof AbstractClientPlayer player))return;
        if(ForceClient.active(player))return;
        var state=ClientForgeEvents.pose(player);
        if(state==null)return;
        float partial=Math.max(0,Math.min(1,age-player.tickCount));
        int sign=player.getMainArm()==HumanoidArm.RIGHT?1:-1;
        var frame=state.frame(partial,age,sign*yaw,pitch);
        FRAMES.put(model,new Held(frame,sign));
        ModelPart main=sign==1?model.rightArm:model.leftArm;
        ModelPart support=sign==1?model.leftArm:model.rightArm;
        apply(main,frame.shoulder(),frame.main(),sign,1);
        apply(support,frame.shoulder().mul(-1),frame.support(),sign,state.supportWeight(partial));
        model.body.yRot=rad(sign*frame.turn());
        model.body.xRot=rad(frame.lean());
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
        model.jacket.copyFrom(model.body);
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
        if(h==null||arm!=(h.sign==1?HumanoidArm.RIGHT:HumanoidArm.LEFT))return;
        int sign=h.sign;
        var f=h.frame;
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
