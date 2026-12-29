package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** First-person blade arc, mirrored for left-handed players. */
public final class SaberHand implements IClientItemExtensions {
    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm,
            ItemStack stack, float partial, float equip, float swing) {
        if (arm != player.getMainArm() || !LightsaberItem.isActive(stack)
                || stack.getItem() != player.getMainHandItem().getItem()) return false;
        CombatPose state = ClientForgeEvents.pose(player);
        if (state == null) return false;

        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        var arc = state.arc(partial);
        float guard = state.guard(partial), grip = state.grip(partial), recoil = state.recoil(partial);
        var stance = state.stance(partial);
        float breathe = .008F * (float)Math.sin((player.tickCount + partial) * Math.PI / 21);
        pose.translate(side * (.49F - .13F*grip - .15F*arc.reach() + .20F*arc.side() - .18F*guard + .003F*stance.arm().yaw()),
                -.48F - .10F*equip + breathe + .11F*arc.reach() + .16F*arc.lift() + .17F*guard - .003F*stance.arm().pitch() - .07F*recoil,
                -.74F - .13F*arc.reach() - .05F*guard);
        pose.mulPose(Axis.YP.rotationDegrees(side * (16*arc.side() - 10*guard + .45F*stance.arm().yaw() + stance.blade().yaw() + 8*recoil)));
        pose.mulPose(Axis.ZP.rotationDegrees(side * (5*grip + 41*guard - 53*arc.wrist() + stance.blade().roll() - 19*recoil)));
        pose.mulPose(Axis.XP.rotationDegrees(10*guard - 18*arc.reach() + 30*arc.overhead() + 8*arc.lift() + stance.blade().pitch() + 13*recoil));
        return true;
    }
}

