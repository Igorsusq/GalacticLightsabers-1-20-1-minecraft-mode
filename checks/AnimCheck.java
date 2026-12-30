package com.igorsusq.galacticlightsabers.client;

import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.core.util.Vec3f;
import java.util.Random;

public class AnimCheck {
    public static void main(String[] args) {
        for (boolean left : new boolean[]{true,false}) {
            var layer = new SaberAnimations.Layer();
            var pose = new CombatPose();
            String weapon = left ? "leftItem" : "rightItem";
            String main = left ? "leftArm" : "rightArm";
            String support = left ? "rightArm" : "leftArm";
            var rnd = new Random(85);
            CombatPose.Frame prev = null;
            boolean guard = false;
            for (int tick=0; tick<3000; tick++) {
                if(rnd.nextInt(8)==0) guard=!guard;
                pose.tick(guard, -1, tick%60<30, rnd.nextInt(6)==0 ? 1+rnd.nextInt(12) : 0);
                layer.updatePose(left, pose, tick);
                var start = pose.frame(0,tick);
                if (prev!=null) {
                    check(start.main(),prev.main());
                    check(start.support(),prev.support());
                    check(start.blade(),prev.blade());
                }
                prev = pose.frame(1,tick+1);
                for (int sample=0; sample<=6; sample++) {
                    float d = sample/6F;
                    layer.setupAnim(d);
                    for (String part:new String[]{main,support,weapon,"torso"}) {
                        var v=layer.get3DTransform(part,TransformType.ROTATION,d,Vec3f.ZERO);
                        assert Float.isFinite(v.getX()+v.getY()+v.getZ());
                        if (part.equals(support) && pose.grip(d)==0) assert v.dotProduct(v)==0;
                    }
                }
            }
            for(int i=0;i<5;i++)layer.updatePose(left,null,3000+i);
            assert !layer.isActive();
        }
        System.out.println("playerAnimator, both hands, 6000 ticks of interrupted attacks, blocks and grip changes OK");
    }
    static void check(CombatPose.Angles a,CombatPose.Angles b) {
        assert Math.abs(a.pitch()-b.pitch())<.001 && Math.abs(a.yaw()-b.yaw())<.001 && Math.abs(a.roll()-b.roll())<.001 : a+" "+b;
    }
}

