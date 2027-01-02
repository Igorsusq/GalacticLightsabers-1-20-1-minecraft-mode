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
        private boolean pushing,telekinetic,saberThrow;
        private float saberThrowAge;
        private float throwPulse,plant;
        private float yawBefore,yawNow,pitchBefore,pitchNow;
        private float drawBefore,drawNow;
        private void track(AbstractClientPlayer player, CombatPose next) {
            if(player.getMainHandItem().getItem() instanceof com.igorsusq.galacticlightsabers.item.BlasterItem){
                // Do not carry the saber draw or its last rotating item frame onto a newly equipped rifle.
                pose=null;frame=null;before=weight=cast=oldCast=drawBefore=drawNow=0;
                saberThrow=telekinetic=pushing=false;
                return;
            }
            oldCast=cast;
            drawBefore=SaberHolster.phase(player,0);drawNow=SaberHolster.phase(player,1);
            saberThrow=ForceClient.saberThrow(player);saberThrowAge=ForceClient.saberThrowAge(player);
            telekinetic=ForceClient.telekinetic(player);
            throwPulse=ForceClient.throwPulse(player);
            plant=(float)(1-Math.min(1,player.getDeltaMovement().horizontalDistance()*6));
            if(ForceClient.active(player)||telekinetic)pushing=ForceClient.pushing(player)||telekinetic;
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
        @Override public boolean isActive() { return pose != null || cast>0 || oldCast>0 || saberThrow || SaberHolster.reach(drawBefore)>0 || SaberHolster.reach(drawNow)>0; }
        @Override public void setupAnim(float partial) {
            frame = pose == null ? null : pose.frame(partial, age+partial,
                    yawBefore + partial*net.minecraft.util.Mth.wrapDegrees(yawNow-yawBefore), pitchBefore + partial*(pitchNow-pitchBefore));
        }
        @Override public Vec3f get3DTransform(String name, TransformType type, float partial, Vec3f base) {
            boolean primaryArm=name.equals(left?"leftArm":"rightArm");
            if(saberThrow&&primaryArm&&type==TransformType.ROTATION){
                float[] a=ForceHandPose.saberThrow(left?-1:1,saberThrowAge+partial,pitchNow);
                return new Vec3f(a[0],a[1],a[2]);
            }
            if(saberThrow)return base;
            float draw=drawBefore+partial*(drawNow-drawBefore),reach=SaberHolster.reach(draw);
            if(primaryArm&&reach>0&&type==TransformType.ROTATION&&cast<=0){
                float sign=left?-1:1;
                var target=new Vec3f(.12F-1.05F*CombatPose.smooth(Math.max(0,(draw-.5F)*2)),sign*.2F,sign*.16F);
                return base.scale(1-reach).add(target.scale(reach));
            }
            float power=oldCast+partial*(cast-oldCast);
            if(power>0 && (name.equals(left?"rightArm":"leftArm") || (!pushing && name.equals(left?"leftArm":"rightArm")))){
                int side=name.equals("rightArm")?1:-1;
                if(type==TransformType.ROTATION){
                    var angles=telekinetic?ForceHandPose.telekinesis(side,power,throwPulse,pitchNow,age+partial):ForceHandPose.anglesForHeading(side,power,pushing,age+partial,
                            pitchBefore+partial*(pitchNow-pitchBefore),
                            (left?-1:1)*(yawBefore+partial*net.minecraft.util.Mth.wrapDegrees(yawNow-yawBefore)));
                    var extended=new Vec3f(angles[0],angles[1],angles[2]);
                    return base.scale(1-power).add(extended.scale(power));
                }
                if(type==TransformType.POSITION)return base;
            }
            if (pose == null || (type != TransformType.ROTATION && type != TransformType.POSITION)) return base;
            if (frame == null) setupAnim(partial);
            if(type==TransformType.ROTATION&&(name.equals("rightLeg")||name.equals("leftLeg"))){
                var legs=pose.feet(partial);
                var a=name.equals(left?"leftLeg":"rightLeg")?legs.main():legs.support();
                float sign=left?-1:1, k=(float)Math.PI/180*Math.max(plant,pose.techniqueWeight(partial))*CombatPose.smooth(before+(weight-before)*partial);
                return base.add(new Vec3f(a.pitch()*k,sign*a.yaw()*k,sign*a.roll()*k));
            }
            float blend = CombatPose.smooth(before + (weight-before)*partial);
            boolean main = name.equals(left ? "leftArm" : "rightArm");
            boolean support = name.equals(left ? "rightArm" : "leftArm");
            boolean secondWeapon=name.equals(left?"rightItem":"leftItem")&&pose.dualWeight(partial)>.001F;
            boolean weapon = name.equals(left ? "leftItem" : "rightItem")||secondWeapon;
            int sign = left ? -1 : 1;
            CombatPose.Frame itemFrame=secondWeapon?pose.offhandFrame(partial,age+partial,yawNow,pitchNow):frame;
            if(secondWeapon){sign=-sign;blend*=pose.dualWeight(partial);}
            if (support) blend *= pose.supportWeight(partial);
            if (type == TransformType.POSITION) {
                // playerAnimator uses absolute model pixels for limbs, local offsets for held items.
                SaberRig.Point p;
                if (weapon) p = itemFrame.itemOffset();
                else if (main || support) p = main?frame.shoulder():frame.supportShoulder();
                else return base;
                var target = new Vec3f(sign*(float)p.x(), weapon ? (float)p.y() : base.getY(), (float)p.z());
                return base.scale(1-blend).add(target.scale(blend));
            }
            CombatPose.Angles a;
            if (main) a = frame.main();
            else if (support) a = frame.support();
            else if (weapon) a = itemFrame.blade();
            else if (name.equals("torso")) a = pose.body(partial,frame);
            else return base;
            float rad = (float)Math.PI/180;
            return base.scale(1-blend).add(new Vec3f(a.pitch()*rad, sign*a.yaw()*rad, sign*a.roll()*rad).scale(blend));
        }
    }
}


