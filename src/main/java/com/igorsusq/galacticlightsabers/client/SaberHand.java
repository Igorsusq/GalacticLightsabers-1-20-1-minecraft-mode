package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** First-person rig: the visible skin and the hilt move together around the grip. */
@Mod.EventBusSubscriber(modid=GalacticLightsabers.MOD_ID,value=Dist.CLIENT)
public final class SaberHand implements IClientItemExtensions {
    private record View(float x,float y,float z,float yaw,float elevation,float wrist,float grip){}
    private static View view(CombatPose state,LocalPlayer player,int side,float partial,float equip){
        boolean second=side!=(player.getMainArm()==HumanoidArm.RIGHT?1:-1);
        var frame=second?state.offhandFrame(partial,player.tickCount+partial,0,0):state.frame(partial,player.tickCount+partial);
        var hand=frame.hand();
        var axis=frame.axis();
        double focus=state.arc(partial).focus(), guard=state.guard(partial);
        float action=state.techniqueWeight(partial);
        int kind=state.techniqueKind();
        int dodgeSide=com.igorsusq.galacticlightsabers.combat.TechniqueRules.side(kind);
        float tuck=state.leapTuckWeight(partial),land=state.leapLandingWeight(partial);
        var body=state.body(partial,frame);
        // Keep the first-person hilt attached to the animated shoulder through evasions,
        // rather than leaving the weapon fixed while the third-person body rolls.
        double x=.16-.060*hand.x()-.12*axis.x()-.11*focus-.04*guard
                +dodgeSide*.115F*action-.055F*tuck*dodgeSide;
        double y=-.29-.041*hand.y()-.12*equip+.07*guard-.065*state.recoil(partial)
                +.075F*tuck-.105F*land;
        double z=-.40+.035*hand.z()-.095F*action-.12F*tuck+.045F*land;
        // Scaling the wrapped angle made the hilt jump 36 degrees at the +/-pi seam.
        double yaw=Math.atan2(axis.x()*.90,-axis.z());
        double elevation=Math.asin(Math.max(-1,Math.min(1,-axis.y())));
        yaw+=Math.atan2(x,1.65+z)*(.38+.62*focus)-focus*Math.atan2(-hand.x(),29+hand.z())*.85;
        yaw+=Math.toRadians(body.yaw())*.34;
        elevation=elevation*(1-focus)+focus*Math.atan2(-y,Math.hypot(x,1.65+z));
        elevation+=Math.toRadians(body.pitch())*.24+Math.toRadians(18*tuck-11*land);
        float roll=frame.main().roll()+body.roll()*.42F+dodgeSide*18*action;
        return new View((float)(side*x),(float)y,(float)z,(float)(yaw*side),(float)elevation,
                side*roll,frame.grip());
    }

    private static void transform(PoseStack pose,View v,int side,boolean staff){
        pose.translate(v.x,v.y,v.z);
        pose.mulPose(Axis.YP.rotation(v.yaw));
        pose.mulPose(Axis.XP.rotation(v.elevation-(float)Math.PI/2));
        // Twist around the hilt's longitudinal axis, not the camera origin.
        pose.mulPose(Axis.YP.rotationDegrees(v.wrist*.45F));
        pose.translate(0,staff?-.6*(SaberRig.STAFF_GRIP_Y-8)/16:.6*13.3/16,0);
        pose.mulPose(Axis.ZP.rotationDegrees(5*side));
        pose.mulPose(Axis.XP.rotationDegrees(25));
        if(staff)pose.translate(-side*1.13/16,-.5676638594475332/16,1.0275062713092185/16);
        else pose.translate(-side*1.13/16,-7.8/16,4.4/16);
    }

    private static boolean eligible(LocalPlayer player,HumanoidArm arm,ItemStack stack){
        return LightsaberItem.heldActive(stack)&&(arm==player.getMainArm()||LightsaberItem.dual(player));
    }

    @Override public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm,
            ItemStack stack, float partial, float equip, float swing){
        CombatPose state=ClientForgeEvents.pose(player);
        if(state==null||!eligible(player,arm,stack)||arm!=player.getMainArm()&&state.dualWeight(partial)<.01F)return false;
        int side=arm==HumanoidArm.RIGHT?1:-1;
        transform(pose,view(state,player,side,partial,equip),side,LightsaberItem.staff(stack));
        return true;
    }

    @SubscribeEvent public static void renderHand(RenderHandEvent event){
        var mc=Minecraft.getInstance();
        var player=mc.player;
        if(player==null||player.isScoping())return;
        boolean main=event.getHand()==InteractionHand.MAIN_HAND;
        HumanoidArm arm=main?player.getMainArm():player.getMainArm().getOpposite();
        ItemStack stack=event.getItemStack();
        if(main&&stack.getItem() instanceof com.igorsusq.galacticlightsabers.item.BlasterItem){
            if(!player.isInvisible()&&event.getSwingProgress()==0&&!player.isUsingItem()
                    &&mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)
                BlasterPose.arms(event,renderer,player,arm,stack);
            return;
        }
        var state=ClientForgeEvents.pose(player);
        if(main&&ForceClient.saberThrow(player)){
            if(mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer){
                event.setCanceled(true);
                int side=arm==HumanoidArm.RIGHT?1:-1;
                float age=ForceClient.saberThrowAge(player)+event.getPartialTick();
                float wind=1-CombatPose.smooth(age/4F),catchPose=CombatPose.smooth((age-14)/7F);
                if(!player.isInvisible())drawArm(event,renderer,player,side,
                        new Vector3f(side*(.33F+.12F*wind),-.33F+.18F*wind+.10F*catchPose,-.73F+.32F*wind),side*(18*wind-10*catchPose));
            }
            return;
        }
        if(main&&state!=null&&com.igorsusq.galacticlightsabers.combat.TerasKasi.selected(player)
                &&!LightsaberItem.heldActive(stack)&&!ForceClient.active(player)
                &&mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer){
            event.setCanceled(true);
            int side=arm==HumanoidArm.RIGHT?1:-1;
            View v=view(state,player,side,event.getPartialTick(),event.getEquipProgress());
            if(!player.isInvisible()){
                drawArm(event,renderer,player,side,new Vector3f(v.x,v.y,v.z-.08F),v.wrist);
                if(player.getOffhandItem().isEmpty())drawArm(event,renderer,player,-side,
                    new Vector3f(-side*.29F,-.37F,-.53F),-v.wrist*.4F);
            }
            if(!stack.isEmpty()){
                var pose=event.getPoseStack();pose.pushPose();
                try{transform(pose,v,side,LightsaberItem.staff(stack));mc.getItemRenderer().renderStatic(player,stack,
                    side==1?ItemDisplayContext.FIRST_PERSON_RIGHT_HAND:ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                    side==-1,pose,event.getMultiBufferSource(),player.level(),event.getPackedLight(),OverlayTexture.NO_OVERLAY,player.getId());}
                finally{pose.popPose();}
            }
            return;
        }
        float draw=SaberHolster.phase(player,event.getPartialTick());
        if(main&&SaberHolster.saber(player.getMainHandItem())&&draw<1&&!ForceClient.active(player)
                &&mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer){
            event.setCanceled(true);
            int side=arm==HumanoidArm.RIGHT?1:-1;
            float lift=CombatPose.smooth(Math.max(0,(draw-.5F)*2));
            Vector3f grip=new Vector3f(side*(.50F-.18F*lift),-.88F+.56F*lift,-.31F-.36F*lift);
            if(!player.isInvisible())drawArm(event,renderer,player,side,grip,side*12*(1-lift));
            if(draw>=.5F){
                var pose=event.getPoseStack();pose.pushPose();
                try{
                    var v=new View(grip.x,grip.y,grip.z,side*.12F,.15F+.55F*lift,0,0);
                    var held=player.getMainHandItem();
                    transform(pose,v,side,LightsaberItem.staff(held));
                    mc.getItemRenderer().renderStatic(player,held,side==1?ItemDisplayContext.FIRST_PERSON_RIGHT_HAND:ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                        side==-1,pose,event.getMultiBufferSource(),player.level(),event.getPackedLight(),OverlayTexture.NO_OVERLAY,player.getId());
                }finally{pose.popPose();}
            }
            return;
        }
        // Keep the existing Force casting presentation and avoid duplicate casting hands.
        if(state==null||!eligible(player,arm,stack)||!main&&state.dualWeight(event.getPartialTick())<.01F||ForceClient.active(player)&&!ForceClient.telekinetic(player))return;
        if(!(mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer))return;
        event.setCanceled(true);
        var pose=event.getPoseStack();
        int side=arm==HumanoidArm.RIGHT?1:-1;
        View v=view(state,player,side,event.getPartialTick(),event.getEquipProgress());
        Vector3f primary=new Vector3f(v.x,v.y,v.z);
        if(!player.isInvisible()){
            drawArm(event,renderer,player,side,primary,v.wrist);
            if(main&&player.getOffhandItem().isEmpty()&&ForceClient.telekinetic(player)){
                float release=ForceClient.throwPulse(player);
                Vector3f lift=new Vector3f(-side*.31F,-.19F+.18F*(1-release),-.63F-.12F*release);
                drawArm(event,renderer,player,-side,lift,-side*12);
            }else if(main&&player.getOffhandItem().isEmpty()&&v.grip>.05F){
                Vector3f axis=new Vector3f(0,1,0).rotateX(v.elevation-(float)Math.PI/2).rotateY(v.yaw);
                Vector3f support=new Vector3f(primary).sub(axis.mul(.6F*5/16));
                // Interpolate the free wrist toward the lower grip when raising the second hand.
                Vector3f rest=new Vector3f(-side*.38F,-.72F,-.39F);
                rest.lerp(support,v.grip);
                drawArm(event,renderer,player,-side,rest,-v.wrist*.6F);
            }
        }
        pose.pushPose();
        try{
            transform(pose,v,side,LightsaberItem.staff(stack));
            mc.getItemRenderer().renderStatic(player,stack,
                    side==1?ItemDisplayContext.FIRST_PERSON_RIGHT_HAND:ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                    side==-1,pose,event.getMultiBufferSource(),player.level(),event.getPackedLight(),
                    OverlayTexture.NO_OVERLAY,player.getId());
        }finally{pose.popPose();}
    }

    static void drawArm(RenderHandEvent event,PlayerRenderer renderer,LocalPlayer player,int side,
                                Vector3f grip,float roll){
        var model=renderer.getModel();
        ModelPart arm=side==1?model.rightArm:model.leftArm;
        ModelPart sleeve=side==1?model.rightSleeve:model.leftSleeve;
        var pose=event.getPoseStack();
        var before=arm.storePose();var sleeveBefore=sleeve.storePose();
        boolean armVisible=arm.visible,sleeveVisible=sleeve.visible;
        Runnable restoreJoint=ArticulatedModel.firstPerson(model,side==1,"slim".equals(player.getModelName()),
                Math.max(.45f,Math.min(1.8f,1.3f+grip.y)),roll*.009f);
        pose.pushPose();
        try{
            Vector3f shoulder=new Vector3f(side*.39F,-.59F,-.13F);
            Vector3f dir=new Vector3f(grip).sub(shoulder);
            if(dir.lengthSquared()<.0001F)dir.set(0,0,-1);
            dir.normalize();
            pose.translate(grip.x,grip.y,grip.z);
            pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0,1,0),dir));
            pose.mulPose(Axis.YP.rotationDegrees(roll*.5F));
            // Model part coordinates are pixels and the wrist is below the pivot.
            pose.translate(side/16F,-9F/16F,0);
            arm.loadPose(PartPose.ZERO);sleeve.loadPose(PartPose.ZERO);
            arm.visible=true;
            var out=event.getMultiBufferSource().getBuffer(RenderType.entitySolid(player.getSkinTextureLocation()));
            arm.render(pose,out,event.getPackedLight(),OverlayTexture.NO_OVERLAY);
            sleeve.visible=player.isModelPartShown(side==1?net.minecraft.world.entity.player.PlayerModelPart.RIGHT_SLEEVE:
                    net.minecraft.world.entity.player.PlayerModelPart.LEFT_SLEEVE);
            sleeve.render(pose,event.getMultiBufferSource().getBuffer(RenderType.entityTranslucent(player.getSkinTextureLocation())),
                    event.getPackedLight(),OverlayTexture.NO_OVERLAY);
        }finally{
            restoreJoint.run();
            arm.loadPose(before);sleeve.loadPose(sleeveBefore);arm.visible=armVisible;sleeve.visible=sleeveVisible;
            pose.popPose();
        }
    }
}

