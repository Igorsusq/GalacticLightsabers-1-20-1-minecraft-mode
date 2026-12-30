package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;

/** A single continuous playerAnimator layer, shared by all strikes and both grips. */
final class SaberAnimations {
    private static final ResourceLocation ID = new ResourceLocation(GalacticLightsabers.MOD_ID, "guard");
    static void register() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(ID, 1100, player -> new Layer());
    }
    static void update(AbstractClientPlayer player, CombatPose pose) {
        if (PlayerAnimationAccess.getPlayerAssociatedData(player).get(ID) instanceof Layer layer)
            layer.track(player,pose);
    }

    static final class Layer implements IAnimation {
        private boolean left;
        private float cast,oldCast;
        private boolean pushing;
        private float yawBefore,yawNow,pitchBefore,pitchNow;
        private void track(AbstractClientPlayer player, CombatPose next) {
            oldCast=cast;
            if(ForceClient.active(player))pushing=ForceClient.pushing(player);
            float target=ForceClient.charge(player);
            cast+=Math.max(-.25F,Math.min(.33F,target-cast));
            boolean mirror = player.getMainArm() == HumanoidArm.LEFT;
            float side = mirror ? -1 : 1;
            yawBefore = side*net.minecraft.util.Mth.wrapDegrees(player.yHeadRotO-player.yBodyRotO);
            yawNow = side*net.minecraft.util.Mth.wrapDegrees(player.yHeadRot-player.yBodyRot);
            pitchBefore = player.xRotO;
            pitchNow = player.getXRot();
            updatePose(mirror,next,player.tickCount);
        }
        private int age;
        private float before, weight;
        private CombatPose pose;
        private CombatPose.Frame frame;
        void updatePose(boolean left, CombatPose next, int time) {
            this.left = left;
            age = time;
            before = weight;
            weight = Math.max(0, Math.min(1, weight + (next == null ? -1F : 1F)/3));
            if (next != null || (weight == 0 && before == 0)) pose = next;
            frame = null;
        }
        @Override public boolean isActive() { return pose != null || cast>0 || oldCast>0; }
        @Override public void setupAnim(float partial) {
            frame = pose == null ? null : pose.frame(partial, age+partial,
                    yawBefore + partial*(yawNow-yawBefore), pitchBefore + partial*(pitchNow-pitchBefore));
        }
        @Override public Vec3f get3DTransform(String name, TransformType type, float partial, Vec3f base) {
            float power=oldCast+partial*(cast-oldCast);
            if(power>0 && (name.equals(left?"rightArm":"leftArm") || (!pushing && name.equals(left?"leftArm":"rightArm")))){
                int side=name.equals("rightArm")?1:-1;
                if(type==TransformType.ROTATION){
                    var angles=ForceHandPose.anglesForHeading(side,power,pushing,age+partial,
                            pitchBefore+partial*(pitchNow-pitchBefore),
                            (left?-1:1)*(yawBefore+partial*net.minecraft.util.Mth.wrapDegrees(yawNow-yawBefore)));
                    var extended=new Vec3f(angles[0],angles[1],angles[2]);
                    return base.scale(1-power).add(extended.scale(power));
                }
                if(type==TransformType.POSITION)return base;
            }
            if (pose == null || (type != TransformType.ROTATION && type != TransformType.POSITION)) return base;
            if (frame == null) setupAnim(partial);
            float blend = CombatPose.smooth(before + (weight-before)*partial);
            boolean main = name.equals(left ? "leftArm" : "rightArm");
            boolean support = name.equals(left ? "rightArm" : "leftArm");
            boolean weapon = name.equals(left ? "leftItem" : "rightItem");
            int sign = left ? -1 : 1;
            if (support) blend *= pose.supportWeight(partial);
            if (type == TransformType.POSITION) {
                // playerAnimator uses absolute model pixels for limbs, local offsets for held items.
                SaberRig.Point p;
                if (weapon) p = frame.itemOffset();
                else if (main || support) p = frame.shoulder().mul(main ? 1 : -1);
                else return base;
                var target = new Vec3f(sign*(float)p.x(), weapon ? (float)p.y() : base.getY(), (float)p.z());
                return base.scale(1-blend).add(target.scale(blend));
            }
            CombatPose.Angles a;
            if (main) a = frame.main();
            else if (support) a = frame.support();
            else if (weapon) a = frame.blade();
            else if (name.equals("torso")) a = new CombatPose.Angles(frame.lean(), frame.turn(), 0);
            else return base;
            float rad = (float)Math.PI/180;
            return base.scale(1-blend).add(new Vec3f(a.pitch()*rad, sign*a.yaw()*rad, sign*a.roll()*rad).scale(blend));
        }
    }
}

