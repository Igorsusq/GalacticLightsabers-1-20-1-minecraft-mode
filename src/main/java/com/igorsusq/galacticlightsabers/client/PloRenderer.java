package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.entity.FactionCombatant;
import com.igorsusq.galacticlightsabers.entity.DarthMaul;
import com.igorsusq.galacticlightsabers.entity.DarthSidious;
import net.minecraft.world.entity.PathfinderMob;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import java.util.WeakHashMap;

final class PloRenderer<T extends PathfinderMob & FactionCombatant> extends HumanoidMobRenderer<T, PloRenderer.Model<T>> {
    private static final ResourceLocation SKIN = new ResourceLocation(GalacticLightsabers.MOD_ID,"textures/entity/plo_koon.png");
    private static final ResourceLocation SIDIOUS_SKIN=new ResourceLocation(GalacticLightsabers.MOD_ID,"textures/entity/darth_sidious.png");
    PloRenderer(EntityRendererProvider.Context context) {
        super(context, new Model<T>(context.bakeLayer(ModelLayers.PLAYER)), .5F);
        addLayer(new NpcClothLayer<>(this));
        addLayer(new SaberBeltLayer<>(this));
    }
    @Override public ResourceLocation getTextureLocation(T entity) { return entity instanceof DarthSidious?SIDIOUS_SKIN:entity instanceof DarthMaul?new ResourceLocation(GalacticLightsabers.MOD_ID,"textures/entity/darth_maul.png"):SKIN; }

    static final class Model<T extends PathfinderMob & FactionCombatant> extends PlayerModel<T> {
        private CombatPose.Frame frame,second;
        private float weight;
        private final WeakHashMap<T, MotionState> motionStates=new WeakHashMap<>();
        private static final class MotionState {
            int tick=Integer.MIN_VALUE;
            float lastForward,lastLateral,pitch,roll,pitchVelocity,rollVelocity;
            void update(PathfinderMob entity) {
                if(tick==entity.tickCount)return;
                tick=entity.tickCount;
                float dx=(float)(entity.getX()-entity.xo),dz=(float)(entity.getZ()-entity.zo);
                float heading=entity.yBodyRot*(float)Math.PI/180F;
                float lateral=dx*(float)Math.cos(heading)+dz*(float)Math.sin(heading);
                float forward=-dx*(float)Math.sin(heading)+dz*(float)Math.cos(heading);
                float targetPitch=clamp(-forward*52F-(forward-lastForward)*24F,-10F,10F);
                float targetRoll=clamp(lateral*48F+(lateral-lastLateral)*22F,-9F,9F);
                lastForward=forward;lastLateral=lateral;
                // A damped spring gives the torso a little follow-through after
                // stopping or changing direction instead of snapping upright.
                pitchVelocity+=(targetPitch-pitch)*.22F;
                rollVelocity+=(targetRoll-roll)*.22F;
                pitchVelocity*=.68F;rollVelocity*=.68F;
                pitch+=pitchVelocity;roll+=rollVelocity;
            }
            private static float clamp(float value,float min,float max){return Math.max(min,Math.min(max,value));}
        }
        Model(ModelPart root) { super(root, false); }
        @Override public void setupAnim(T trainer, float walk, float amount, float age, float yaw, float pitch) {
            ArticulatedModel.clear(this);
            body.zRot=0;
            attackTime = 0;
            super.setupAnim(trainer,walk,amount,age,yaw,pitch);
            // Low-amplitude idle motion prevents a perfectly rigid mannequin stance.
            // It is faded out by locomotion and combat pose weights, never layered over a strike.
            float idle = 1F - Math.min(1F, amount * 2.2F);
            float breath = (float)Math.sin(age * .075F);
            float settle = (float)Math.sin(age * .037F + .8F);
            body.xRot += breath * .012F * idle;
            body.yRot += settle * .008F * idle;
            head.yRot += settle * .012F * idle;
            rightArm.zRot += breath * .006F * idle;
            leftArm.zRot -= breath * .006F * idle;
            var state = ClientForgeEvents.trainerPose(trainer);
            float partial = Math.max(0, Math.min(1, age-trainer.tickCount));
            frame = state == null ? null : state.frame(partial, age, yaw, pitch);
            second=state!=null&&state.dualWeight(partial)>.01F?state.offhandFrame(partial,age,yaw,pitch):null;
            weight = ClientForgeEvents.trainerWeight(trainer, partial);
            if(LightsaberItem.inFlight(trainer.getMainHandItem())){blend(rightArm,new CombatPose.Angles(-85+pitch,0,8),1);rightSleeve.copyFrom(rightArm);return;}
            if (frame == null || weight == 0) {if(!trainer.isPassenger()&&!trainer.isSwimming()&&!trainer.isFallFlying())ArticulatedModel.walk(this,false,amount);SaberHolster.arm(this,trainer,partial);return;}
            shoulders(rightArm, frame.shoulder(), weight);
            shoulders(leftArm, frame.supportShoulder(), weight*state.supportWeight(partial));
            blend(rightArm, frame.main(), weight);
            blend(leftArm, frame.support(), weight*state.supportWeight(partial));
            var torso=state.body(partial,frame);
            body.yRot += (rad(torso.yaw())-body.yRot)*weight;
            body.xRot += (rad(torso.pitch())-body.xRot)*weight;
            body.zRot += (rad(torso.roll())-body.zRot)*weight;
            float push=ClientForgeEvents.trainerPush(trainer,partial);
            if(push>0){
                blend(leftArm,new CombatPose.Angles(-94+pitch+34*(1-push),12, -9),weight*push);
                body.xRot+=rad(7)*push*weight;
            }
            var feet=state.feet(partial);
            float plant=weight*Math.max(state.techniqueWeight(partial),1-Math.min(1,amount*1.6F));
            ArticulatedModel.configure(this,frame,second,state.dualWeight(partial),feet,state.joints(partial),1,false,weight,state.supportWeight(partial)*(1-push),plant);
            // Movement inertia is tracked per NPC, not per shared renderer model.
            // It affects both travel and combat, but combat poses retain priority.
            MotionState motion=motionStates.computeIfAbsent(trainer,ignored->new MotionState());
            motion.update(trainer);
            float motionBlend=1F-.78F*weight;
            body.xRot+=rad(motion.pitch)*motionBlend;
            body.zRot+=rad(motion.roll)*motionBlend;
            head.zRot-=rad(motion.roll*.12F)*motionBlend;
            rightArm.zRot-=rad(motion.roll*.18F)*motionBlend;
            leftArm.zRot-=rad(motion.roll*.18F)*motionBlend;
            blend(rightLeg,feet.main(),plant);
            blend(leftLeg,feet.support(),plant);
            rightPants.copyFrom(rightLeg);leftPants.copyFrom(leftLeg);
            rightSleeve.copyFrom(rightArm);
            leftSleeve.copyFrom(leftArm);
            jacket.copyFrom(body);
            SaberHolster.arm(this,trainer,partial);
        }
        @Override public void translateToHand(HumanoidArm arm, PoseStack stack) {
            super.translateToHand(arm, stack);
            CombatPose.Frame f=arm==HumanoidArm.RIGHT?frame:second;
            int sign=arm==HumanoidArm.RIGHT?1:-1;
            if (f != null) {
                // Move to the same coordinate system used by playerAnimator for rightItem.
                // Vanilla applies this basis and translation after translateToHand returns.
                stack.mulPose(Axis.XP.rotationDegrees(-90));
                stack.mulPose(Axis.YP.rotationDegrees(180));
                stack.translate(sign/16F,2/16F,-10/16F);
                var offset=f.itemOffset().mul(weight/16);
                stack.translate(sign*offset.x(),offset.y(),offset.z());
                stack.mulPose(Axis.ZP.rotationDegrees(sign*f.blade().roll()*weight));
                stack.mulPose(Axis.YP.rotationDegrees(sign*f.blade().yaw()*weight));
                stack.mulPose(Axis.XP.rotationDegrees(f.blade().pitch()*weight));
                stack.translate(-sign/16F,-2/16F,10/16F);
                stack.mulPose(Axis.YP.rotationDegrees(-180));
                stack.mulPose(Axis.XP.rotationDegrees(90));
            }
        }
        private static void shoulders(ModelPart part, SaberRig.Point pivot, float w) {
            part.x += ((float)pivot.x()-part.x)*w;
            part.z += ((float)pivot.z()-part.z)*w;
        }
        private static void blend(ModelPart part, CombatPose.Angles a, float w) {
            part.setRotation(part.xRot+(rad(a.pitch())-part.xRot)*w,
                    part.yRot+(rad(a.yaw())-part.yRot)*w, part.zRot+(rad(a.roll())-part.zRot)*w);
        }
        private static float rad(float value) { return (float)Math.toRadians(value); }
    }
}



