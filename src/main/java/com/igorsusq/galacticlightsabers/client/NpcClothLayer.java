package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.entity.DarthMaul;
import com.igorsusq.galacticlightsabers.entity.DarthSidious;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import java.util.WeakHashMap;

/** Original robe back panels, simulated once per client tick, not once per frame. */
final class NpcClothLayer<T extends LivingEntity,M extends HumanoidModel<T>> extends RenderLayer<T,M> {
    private static final RenderType CLOTH=RenderType.entityCutoutNoCull(new ResourceLocation(GalacticLightsabers.MOD_ID,"textures/entity/robe_weave.png"));
    private static final class State {
        final ClothMotion motion=new ClothMotion();
        double x,y,z;float yaw;
        State(LivingEntity e){x=e.getX();y=e.getY();z=e.getZ();yaw=e.yBodyRot;}
    }
    private static final WeakHashMap<LivingEntity,State> STATES=new WeakHashMap<>();
    static void clear(){STATES.clear();}
    static void tick(LivingEntity e){
        State s=STATES.computeIfAbsent(e,State::new);
        float dx=(float)(e.getX()-s.x),dy=(float)(e.getY()-s.y),dz=(float)(e.getZ()-s.z);
        float turn=Mth.wrapDegrees(e.yBodyRot-s.yaw);
        double heading=Math.toRadians(e.yBodyRot);
        if(dx*dx+dy*dy+dz*dz>16){STATES.put(e,new State(e));return;}
        s.motion.tick((float)(-dx*Math.sin(heading)+dz*Math.cos(heading)),
                (float)(dx*Math.cos(heading)+dz*Math.sin(heading)),turn,dy);
        s.x=e.getX();s.y=e.getY();s.z=e.getZ();s.yaw=e.yBodyRot;
    }
    NpcClothLayer(RenderLayerParent<T,M> parent){super(parent);}
    @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,T e,float walk,float amount,
            float partial,float age,float yaw,float pitch){
        if(e.isInvisible()||e.isSpectator()||e.isFallFlying()||e.isSwimming())return;
        int playerColor=-1;
        if(e instanceof net.minecraft.world.entity.player.Player){
            if(!(e.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getItem() instanceof com.igorsusq.galacticlightsabers.item.CloakItem cloak))return;
            playerColor=cloak.color();
        }
        State s=STATES.computeIfAbsent(e,State::new);
        boolean sidious=e instanceof DarthSidious,maul=e instanceof DarthMaul;
        float length=playerColor>=0?1.32F:sidious?1.35F:maul?.91F:1.04F;
        float width=playerColor>=0?.64F:sidious?.64F:maul?.50F:.55F;
        float flare=sidious?.18F:.13F;
        int red=sidious?46:maul?57:96,green=sidious?44:maul?39:73,blue=sidious?51:maul?40:48;
        if(playerColor>=0){red=playerColor>>16&255;green=playerColor>>8&255;blue=playerColor&255;}
        pose.pushPose();
        try{
            getParentModel().body.translateAndRotate(pose);
            if(e.isCrouching())pose.translate(0,.04,.055);
            var matrix=pose.last();
            var out=buffers.getBuffer(CLOTH);
            for(int row=0;row<ClothMotion.ROWS;row++)for(int col=0;col<ClothMotion.COLS;col++){
                // Maul has two shorter back panels separated at the hem.
                if(maul&&row>=4&&(col==2||col==3))continue;
                var a=s.motion.point(row,col,partial,length,width,flare);
                var b=s.motion.point(row+1,col,partial,length,width,flare);
                var c=s.motion.point(row+1,col+1,partial,length,width,flare);
                var d=s.motion.point(row,col+1,partial,length,width,flare);
                float nx=(b.y()-a.y())*(d.z()-a.z())-(b.z()-a.z())*(d.y()-a.y());
                float ny=(b.z()-a.z())*(d.x()-a.x())-(b.x()-a.x())*(d.z()-a.z());
                float nz=(b.x()-a.x())*(d.y()-a.y())-(b.y()-a.y())*(d.x()-a.x());
                float norm=(float)Math.sqrt(nx*nx+ny*ny+nz*nz);
                if(norm<1.e-6F)continue;
                // Winding points toward the back (+Z).
                nx=-nx/norm;ny=-ny/norm;nz=-nz/norm;
                float u=col/(float)ClothMotion.COLS,u2=(col+1)/(float)ClothMotion.COLS;
                float v=row/(float)ClothMotion.ROWS,v2=(row+1)/(float)ClothMotion.ROWS;
                vertex(out,matrix,a,u,v,light,red,green,blue,nx,ny,nz);
                vertex(out,matrix,d,u2,v,light,red,green,blue,nx,ny,nz);
                vertex(out,matrix,c,u2,v2,light,red,green,blue,nx,ny,nz);
                vertex(out,matrix,b,u,v2,light,red,green,blue,nx,ny,nz);
            }
        }finally{pose.popPose();}
    }
    private static void vertex(VertexConsumer out,PoseStack.Pose matrix,ClothMotion.Point p,float u,float v,int light,
            int r,int g,int b,float nx,float ny,float nz){
        out.vertex(matrix.pose(),p.x(),p.y(),p.z()).color(r,g,b,255).uv(u,v)
            .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(matrix.normal(),nx,ny,nz).endVertex();
    }
}
