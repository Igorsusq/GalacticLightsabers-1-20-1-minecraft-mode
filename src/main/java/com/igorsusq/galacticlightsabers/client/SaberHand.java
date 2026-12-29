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
        var frame = state.frame(partial, player.tickCount+partial);
        var hand = frame.hand();
        var axis = frame.axis();
        double focus = state.arc(partial).focus();
        double guard = state.guard(partial);
        // Keep the pivot at the palm through rolls. Camera coordinates have Y up.
        double x = .19-.036*hand.x()-.21*axis.x()-.13*focus-.04*guard;
        double y = -.32-.021*hand.y()-.06*equip+.07*guard-.05*state.recoil(partial);
        double z = -.48+.028*hand.z();
        double yaw = Math.atan2(axis.x(),-axis.z())*.85;
        double elevation = Math.asin(Math.max(-1,Math.min(1,-axis.y())));
        double correction = Math.atan2(x,1.65+z);
        yaw += correction*(.38+.62*focus) - focus*Math.atan2(-hand.x(),29+hand.z())*.85;
        elevation = elevation*(1-focus)+focus*Math.atan2(-y,Math.hypot(x,1.65+z));
        pose.translate(side*x,y,z);
        pose.mulPose(Axis.YP.rotation((float)yaw*side));
        pose.mulPose(Axis.XP.rotation((float)elevation-(float)Math.PI/2));
        // Undo the built-in firstperson display rotation and place model y=-5.3 at the pivot.
        pose.translate(0,.6*13.3/16,0);
        pose.mulPose(Axis.ZP.rotationDegrees(5*side));
        pose.mulPose(Axis.XP.rotationDegrees(25));
        pose.translate(-side*1.13/16,-7.8/16,4.4/16);
        return true;
    }
}
