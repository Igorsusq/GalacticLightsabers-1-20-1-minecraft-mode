package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.entity.PloKoon;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;

/** Plo Koon with hand and belt attachments. */
final class PloGeoRenderer extends GeoEntityRenderer<PloKoon> {
    PloGeoRenderer(EntityRendererProvider.Context context){
        super(context,new Model());shadowRadius=.5F;
        addRenderLayer(new BlockAndItemGeoLayer<PloKoon>(this){
            @Override protected ItemStack getStackForBone(GeoBone bone,PloKoon npc){
                float phase=SaberHolster.phase(npc,Minecraft.getInstance().getFrameTime());
                boolean drawn=phase>=.5F;
                ItemStack stack = switch(bone.getName()){
                    case "right_hand_item" -> drawn?npc.getMainHandItem():ItemStack.EMPTY;
                    case "left_hand_item" -> drawn?npc.getOffhandItem():ItemStack.EMPTY;
                    case "right_belt" -> !drawn?npc.getMainHandItem():ItemStack.EMPTY;
                    case "left_belt" -> !drawn?npc.getOffhandItem():ItemStack.EMPTY;
                    default -> ItemStack.EMPTY;
                };
                if(stack.isEmpty()||LightsaberItem.inFlight(stack))return null;
                return bone.getName().endsWith("belt")?new ItemStack(stack.getItem()):stack;
            }
            @Override protected void renderStackForBone(PoseStack pose,GeoBone bone,ItemStack stack,PloKoon npc,
                    MultiBufferSource buffers,float partial,int light,int overlay){
                boolean belt=bone.getName().endsWith("belt"), left=bone.getName().startsWith("left");
                pose.pushPose();
                try{
                    if(!belt){pose.mulPose(Axis.XP.rotationDegrees(-90));pose.mulPose(Axis.YP.rotationDegrees(180));}
                    else pose.mulPose(Axis.ZP.rotationDegrees(left?-13:13));
                    var display=belt?ItemDisplayContext.GROUND:left?ItemDisplayContext.THIRD_PERSON_LEFT_HAND:ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
                    Minecraft.getInstance().getItemRenderer().renderStatic(npc,stack,display,left&&!belt,pose,buffers,npc.level(),light,overlay,npc.getId());
                }finally{pose.popPose();}
            }
        });
    }
    private static final class Model extends GeoModel<PloKoon>{
        private ResourceLocation id(String path){return new ResourceLocation(GalacticLightsabers.MOD_ID,path);}
        @Override public void setCustomAnimations(PloKoon npc,long id,software.bernie.geckolib.core.animation.AnimationState<PloKoon> state){
            super.setCustomAnimations(npc,id,state);
            var head=state.getData(software.bernie.geckolib.constant.DataTickets.ENTITY_MODEL_DATA);
            if(head!=null)getBone("head").ifPresent(b->{
                b.setRotX((float)Math.toRadians(Math.max(-55,Math.min(55,head.headPitch()))));
                b.setRotY((float)Math.toRadians(Math.max(-65,Math.min(65,head.netHeadYaw()))));
            });
            ForcePose.applyGeo(npc,this,Minecraft.getInstance().getFrameTime());
        }
        @Override public ResourceLocation getModelResource(PloKoon npc){return id("geo/plo_koon.geo.json");}
        @Override public ResourceLocation getTextureResource(PloKoon npc){return id("textures/entity/plo_koon.png");}
        @Override public ResourceLocation getAnimationResource(PloKoon npc){return id("animations/plo_koon.animation.json");}
    }
}
