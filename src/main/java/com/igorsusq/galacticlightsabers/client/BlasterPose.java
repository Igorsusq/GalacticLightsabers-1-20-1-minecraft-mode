package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.entity.BlasterCycle;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.client.event.RenderHandEvent;
import org.joml.Vector3f;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Time is measured from the replicated shot rather than a looping global animation. */
public final class BlasterPose implements IClientItemExtensions {
    private static float smooth(float x){x=Math.max(0,Math.min(1,x));return x*x*(3-2*x);}
    private static float recoil(float t){return t<0?0:smooth(t/.9F)*(1-smooth((t-.9F)/4));}
    private static float reload(float t){return smooth((t-2)/6)*(1-smooth((t-28)/8));}
    private static float age(ItemStack stack,LivingEntity e,float partial){
        var tag=stack.getTag();
        return tag!=null&&tag.contains("GLShotAt")?e.level().getGameTime()-tag.getLong("GLShotAt")+partial:100;
    }
    private static boolean loading(ItemStack stack,float t){
        return t>=0&&t<BlasterCycle.RELOAD&&stack.getTag()!=null&&stack.getTag().getBoolean("GLReload");
    }
    static void player(PlayerModel<?> model,LivingEntity e,float age){
        var stack=e.getMainHandItem();
        float t=age(stack,e,Math.max(0,Math.min(1,age-e.tickCount)));
        apply(model,e,age,e.isSprinting()?.15F:1,t,loading(stack,t),e.getOffhandItem().isEmpty());
    }
    static void apply(PlayerModel<?> m,LivingEntity e,float age,float aim,float t,boolean loading,boolean support){
        int s=e.getMainArm()==HumanoidArm.RIGHT?1:-1;
        var main=s==1?m.rightArm:m.leftArm;
        var other=s==1?m.leftArm:m.rightArm;
        float kick=recoil(t), load=loading?reload(t):0;
        float reach=loading?smooth((t-6)/6)*(1-smooth((t-19)/6)):0;
        float rack=loading?smooth((t-21)/3)*(1-smooth((t-24)/4)):0;
        float step=e.walkAnimation.speed()*(float)Math.sin(age*.65F);
        float breath=(float)Math.sin(age*.105F);
        float pitch=Math.max(-1.1F,Math.min(1.1F,m.head.xRot));
        float yaw=Math.max(-.68F,Math.min(.68F,m.head.yRot));
        float sight=smooth(aim)*(1-load);
        // Turn the shoulders around the spine to put the support wrist under the barrel.
        // Leave the opposite hand free for a shield or another item.
        float turn=(support?.43F*s:0)+.17F*yaw*sight-.14F*s*load;
        m.body.yRot=turn;
        if(!m.crouching){
            float x=5*(float)Math.cos(turn),z=5*(float)Math.sin(turn);
            m.rightArm.x=-x;m.rightArm.z=z;
            m.leftArm.x=x;m.leftArm.z=-z;
        }
        m.body.xRot=.02F+.065F*sight-.055F*kick+.045F*load;
        m.body.zRot=.016F*step+.006F*breath;
        main.setRotation(-.82F+sight*(-.61F+pitch)-.15F*kick+.019F*breath+.055F*step-.18F*load,
                -.20F*s+(.13F*s+yaw)*sight-.32F*s*load, s*(-.08F+.07F*sight-.32F*load));
        if(support)other.setRotation(-.85F+sight*(-.54F+pitch)-.095F*kick-.01F*breath+.05F*step
                        +.54F*reach-.55F*rack,
                .77F*s+yaw*sight*.88F-.48F*s*reach+.12F*s*rack,.13F*s+.18F*s*load);
        m.head.xRot+=.24F*load;
        m.hat.copyFrom(m.head);
        m.rightSleeve.copyFrom(m.rightArm);m.leftSleeve.copyFrom(m.leftArm);
        m.rightPants.copyFrom(m.rightLeg);m.leftPants.copyFrom(m.leftLeg);m.jacket.copyFrom(m.body);
    }
    @Override public boolean applyForgeHandTransform(PoseStack pose,LocalPlayer player,HumanoidArm arm,
            ItemStack stack,float partial,float equip,float swing){
        if(arm!=player.getMainArm()||swing>0)return false;
        transform(pose,player,arm,stack,partial,equip);
        return true;
    }
    static void arms(RenderHandEvent event,PlayerRenderer renderer,LocalPlayer player,HumanoidArm arm,ItemStack stack){
        int side=arm==HumanoidArm.RIGHT?1:-1;
        PoseStack local=new PoseStack();
        transform(local,player,arm,stack,event.getPartialTick(),event.getEquipProgress());
        var display=side>0?ItemDisplayContext.FIRST_PERSON_RIGHT_HAND:ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
        var model=Minecraft.getInstance().getItemRenderer().getModel(stack,player.level(),player,player.getId());
        model.getTransforms().getTransform(display).apply(side<0,local);
        var matrix=local.last().pose();
        boolean rifle=stack.is(com.igorsusq.galacticlightsabers.registry.ModItems.E11_BLASTER.get());
        Vector3f grip=rifle?new Vector3f(.1F,-2.4F,3.1F):new Vector3f(-1.5F,-4,0);
        SaberHand.drawArm(event,renderer,player,side,matrix.transformPosition(grip.div(16)),side*7);
        if(!player.getOffhandItem().isEmpty())return;
        Vector3f front=rifle?new Vector3f(.1F,-1.7F,-2.1F):new Vector3f(2.4F,-3.6F,0);
        float t=age(stack,player,event.getPartialTick());
        if(loading(stack,t)){
            float reach=smooth((t-5)/6)*(1-smooth((t-18)/6));
            float rack=smooth((t-21)/3)*(1-smooth((t-24)/4));
            front.lerp(rifle?new Vector3f(-2,-3,1):new Vector3f(1,-5,1),reach);
            front.y+=rack*2;
        }
        SaberHand.drawArm(event,renderer,player,-side,matrix.transformPosition(front.div(16)),-side*24);
    }
    private static void transform(PoseStack pose,LocalPlayer player,HumanoidArm arm,ItemStack stack,float partial,float equip){
        int s=arm==HumanoidArm.RIGHT?1:-1;
        float t=age(stack,player,partial),kick=recoil(t),load=loading(stack,t)?reload(t):0;
        float bob=(float)Math.sin((player.tickCount+partial)*.14F);
        pose.translate(s*(.48F-.13F*load),-.39F-.55F*equip+.005F*bob-.12F*load,-.68F+.09F*kick+.10F*load);
        pose.mulPose(Axis.XP.rotationDegrees(6*kick-12*load));
        pose.mulPose(Axis.YP.rotationDegrees(s*17*load));
        pose.mulPose(Axis.ZP.rotationDegrees(s*(34*load+1.6F*kick)));
    }
}
