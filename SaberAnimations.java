package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.core.data.AnimationFormat;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Ease;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;

/** Loaded exclusively on clients with playerAnimator. Each player's layer owns its swing state. */
final class SaberAnimations {
    private static final ResourceLocation ID = new ResourceLocation(GalacticLightsabers.MOD_ID, "guard");
    private static final KeyframeAnimation[][] CLIPS = {
        {clip(false, 0), clip(false, 1), clip(false, -1)},
        {clip(true, 0), clip(true, 1), clip(true, -1)}
    };

    static void register() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(ID, 1100, player -> new Layer());
    }

    static void update(AbstractClientPlayer player, boolean active) {
        if (PlayerAnimationAccess.getPlayerAssociatedData(player).get(ID) instanceof Layer layer)
            layer.updatePose(player, active && !player.isUsingItem() && !player.isSwimming() && !player.isFallFlying());
    }

    private static final class Layer extends ModifierLayer<KeyframeAnimationPlayer> {
        private int lastSwing = -1;
        private int side = -1;
        private int nextCut = 1;

        void updatePose(AbstractClientPlayer player, boolean ready) {
            if (!ready) {
                if (getAnimation() != null) replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(3, Ease.OUTSINE), null);
                lastSwing = side = -1;
                return;
            }
            int hand = player.getMainArm() == HumanoidArm.LEFT ? 1 : 0;
            int swing = player.swinging && player.swingingArm == InteractionHand.MAIN_HAND ? player.swingTime : -1;
            if (swing >= 0 && (lastSwing < 0 || swing < lastSwing)) {
                setAnimation(new KeyframeAnimationPlayer(CLIPS[hand][nextCut]));
                nextCut = 3 - nextCut;
            } else if (side != hand || getAnimation() == null || !getAnimation().isActive()) {
                replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(3, Ease.OUTSINE),
                        new KeyframeAnimationPlayer(CLIPS[hand][0]));
            }
            side = hand;
            lastSwing = swing;
        }
    }

    // Only the sword arm is keyed. The legs, head and free arm keep their normal Minecraft poses.
    private static KeyframeAnimation clip(boolean left, int cut) {
        var b = new KeyframeAnimation.AnimationBuilder(AnimationFormat.JSON_EMOTECRAFT);
        b.setName("saber_" + (left ? "left_" : "right_") + (cut == 0 ? "guard" : "cut_" + cut));
        b.isLooped = cut == 0;
        b.endTick = b.isLooped ? 36 : 7;
        b.stopTick = b.endTick + 1;
        var arm = left ? b.leftArm : b.rightArm;
        int s = left ? -1 : 1;
        pose(arm, 0, -49, -10*s, 12*s);
        if (cut == 0) {
            pose(arm, 18, -53, -8*s, 15*s);
        } else {
            pose(arm, 1, -119, 36*s*cut, 24*s*cut);
            pose(arm, 3, -86, -9*s*cut, 5*s*cut);
            pose(arm, 5, -32, -40*s*cut, -14*s*cut);
        }
        pose(arm, b.endTick, -49, -10*s, 12*s);
        return b.build();
    }

    private static void pose(KeyframeAnimation.StateCollection arm, int t, int pitch, int yaw, int roll) {
        arm.pitch.addKeyFrame(t, (float) Math.toRadians(pitch), Ease.INOUTSINE);
        arm.yaw.addKeyFrame(t, (float) Math.toRadians(yaw), Ease.INOUTSINE);
        arm.roll.addKeyFrame(t, (float) Math.toRadians(roll), Ease.INOUTSINE);
    }
}
