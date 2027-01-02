package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.entity.CloneTrooper;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;

final class CloneRenderer extends MobRenderer<CloneTrooper,PlayerModel<CloneTrooper>> {
    CloneRenderer(EntityRendererProvider.Context c){
        super(c,new PlayerModel<CloneTrooper>(c.bakeLayer(ModelLayers.PLAYER),false){
            @Override public void setupAnim(CloneTrooper e,float limb,float amount,float age,float yaw,float pitch){
                attackTime=0;
                body.zRot=0;
                super.setupAnim(e,limb,amount,age,yaw,pitch);
                float partial=Math.max(0,Math.min(1,age-e.tickCount));
                BlasterPose.apply(this,e,age,e.aim(partial),e.shotAge(partial),e.isReloading(),true);
            }
        },.5F);
        // MobRenderer has no implicit equipment layers. Exactly one layer follows the posed hand.
        addLayer(new ItemInHandLayer<>(this,c.getItemInHandRenderer()));
    }
    @Override public ResourceLocation getTextureLocation(CloneTrooper e){
        return new ResourceLocation("galacticlightsabers","textures/entity/clone_trooper.png");
    }
}
