package com.igorsusq.galacticlightsabers.client;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Same arm pose and palm origin for the animation layer and the spatial effect. */
final class ForceHandPose {
    private ForceHandPose() {}
    static float[] anglesForHeading(int side,float power,boolean push,float age,float pitch,float headYaw){
        float pulse=push?0:(float)(.68*Math.sin(age*2.7-side)+.32*Math.sin(age*4.6+side));
        return new float[]{(float)Math.toRadians(-92+pitch+3.3*pulse+(push?45*(1-power):0)),
                (float)Math.toRadians(headYaw)-side*(push?.32F-.24F*power:.08F),
                side*(.12F-.085F*pulse)};
    }
    static float[] telekinesis(int side,float power,float release,float pitch,float age){
        float lift=(1-release)*power;
        float swing=release*(.58F+.42F*release);
        return new float[]{(float)Math.toRadians(-72+pitch*.45-44*lift-22*swing),
                side*(-.30F+.16F*release),side*(.21F+.05F*(float)Math.sin(age*.22)*lift)};
    }
    static float[] saberThrow(int side,float age,float pitch){
        float wind=1-CombatPose.smooth(age/3F);
        float release=CombatPose.smooth(age/5F);
        float catchPose=CombatPose.smooth((age-14)/6F);
        return new float[]{(float)Math.toRadians(-80+pitch*.45+48*wind-22*release+24*catchPose),
                side*(-.28F+.46F*wind),side*(.20F-.12F*catchPose)};
    }
    static Vec3 world(LivingEntity p,float partial,int side,float power,boolean push){
        float body=Mth.rotLerp(partial,p.yBodyRotO,p.yBodyRot);
        float head=Mth.rotLerp(partial,p.yHeadRotO,p.yHeadRot);
        float pitch=Mth.lerp(partial,p.xRotO,p.getXRot());
        float[] a=anglesForHeading(side,power,push,p.tickCount+partial,pitch,Mth.wrapDegrees(head-body));
        // Vanilla model coordinates: right arm x=-5, +y is down, forward is -z.
        Vec3 arm=new Vec3(0,.64,0).xRot(-a[0]).yRot(a[1]).zRot(-a[2]);
        // Convert the model's ZYX Euler rotation to Minecraft Vec3 conventions.
        Vec3 model=new Vec3(-side*5.0/16,2.0/16,0).add(arm);
        Vec3 local=new Vec3(model.x,-model.y,-model.z).scale(.9375);
        Vec3 feet=new Vec3(Mth.lerp(partial,p.xo,p.getX()),Mth.lerp(partial,p.yo,p.getY()),Mth.lerp(partial,p.zo,p.getZ()));
        double shoulders=p.isCrouching()?1.35:1.50;
        return feet.add(0,shoulders,0).add(local.yRot((float)-Math.toRadians(body)));
    }
    static Vec3 camera(Player p,float partial,int side,float power){
        Vec3 look=p.getViewVector(partial).normalize();
        double yaw=Math.toRadians(Mth.rotLerp(partial,p.yRotO,p.getYRot()));
        Vec3 right=new Vec3(-Math.cos(yaw),0,-Math.sin(yaw));
        Vec3 up=right.cross(look).normalize();
        return p.getEyePosition(partial).add(look.scale(.58+.08*power)).add(right.scale(side*.27))
                .add(up.scale(-.23+.035*power));
    }
}

