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
            layer.updatePose(player.getMainArm() == HumanoidArm.LEFT, pose, player.tickCount);
    }

    static final class Layer implements IAnimation {
        private boolean left;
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
        @Override public boolean isActive() { return pose != null; }
        @Override public void setupAnim(float partial) {
            frame = pose == null ? null : pose.frame(partial, age+partial);
        }
        @Override public Vec3f get3DTransform(String name, TransformType type, float partial, Vec3f base) {
            if (type != TransformType.ROTATION || pose == null) return base;
            if (frame == null) setupAnim(partial);
            float blend = CombatPose.smooth(before + (weight-before)*partial);
            CombatPose.Angles a;
            if (name.equals(left ? "leftArm" : "rightArm")) a = frame.main();
            else if (name.equals(left ? "rightArm" : "leftArm")) {
                blend *= frame.grip();
                a = frame.support();
            } else if (name.equals(left ? "leftItem" : "rightItem")) a = frame.blade();
            else if (name.equals("torso")) a = new CombatPose.Angles(frame.lean(), frame.turn(), 0);
            else return base;
            int sign = left ? -1 : 1;
            float rad = (float)Math.PI/180;
            return base.scale(1-blend).add(new Vec3f(a.pitch()*rad, sign*a.yaw()*rad, sign*a.roll()*rad).scale(blend));
        }
    }
}

