package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.igorsusq.galacticlightsabers.registry.ModItems;
import com.igorsusq.galacticlightsabers.registry.ModEntities;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid=GalacticLightsabers.MOD_ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public class ClientModEvents {
    static boolean animationsEnabled;
    @SubscribeEvent public static void registerRenderers(EntityRenderersEvent.RegisterRenderers e){
        e.registerEntityRenderer(ModEntities.CLONE.get(),CloneRenderer::new);
        e.registerEntityRenderer(ModEntities.BLASTER_BOLT.get(),BlasterBoltRenderer::new);
        e.registerEntityRenderer(ModEntities.PLO_KOON.get(),PloGeoRenderer::new);
        e.registerEntityRenderer(ModEntities.DARTH_MAUL.get(),PloRenderer<com.igorsusq.galacticlightsabers.entity.DarthMaul>::new);
        e.registerEntityRenderer(ModEntities.DARTH_SIDIOUS.get(),PloRenderer<com.igorsusq.galacticlightsabers.entity.DarthSidious>::new);
        e.registerEntityRenderer(ModEntities.TELEKINETIC_MASS.get(),TelekineticRenderer::new);
        e.registerEntityRenderer(ModEntities.THROWN_SABER.get(),ThrownSaberRenderer::new);
    }
    @SubscribeEvent public static void addLayers(EntityRenderersEvent.AddLayers event){
        for(String skin:event.getSkins()){
            var renderer=event.getSkin(skin);
            if(renderer instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer player){
                player.addLayer(new NpcClothLayer<>(player));
                player.addLayer(new SaberBeltLayer<>(player));
            }
        }
    }
    static final KeyMapping TRAIL=new KeyMapping("key.galacticlightsabers.trail",GLFW.GLFW_KEY_F8,"key.categories.galacticlightsabers");
    static final KeyMapping SPECIAL=new KeyMapping("key.galacticlightsabers.special",GLFW.GLFW_KEY_H,"key.categories.galacticlightsabers");
    static final KeyMapping FEINT=new KeyMapping("key.galacticlightsabers.feint",GLFW.GLFW_KEY_X,"key.categories.galacticlightsabers");
    static final KeyMapping EVADE=new KeyMapping("key.galacticlightsabers.evade",GLFW.GLFW_KEY_Z,"key.categories.galacticlightsabers");
    static final KeyMapping FLIP=new KeyMapping("key.galacticlightsabers.flip",GLFW.GLFW_KEY_C,"key.categories.galacticlightsabers");
    static final KeyMapping OFFHAND=new KeyMapping("key.galacticlightsabers.offhand",GLFW.GLFW_KEY_B,"key.categories.galacticlightsabers");
    static final KeyMapping KASI_GUARD=new KeyMapping("key.galacticlightsabers.kasi_guard",GLFW.GLFW_KEY_V,"key.categories.galacticlightsabers");
    static final KeyMapping SIDE=new KeyMapping("key.galacticlightsabers.side",GLFW.GLFW_KEY_K,"key.categories.galacticlightsabers");
    static final KeyMapping ABILITIES=new KeyMapping("key.galacticlightsabers.abilities",GLFW.GLFW_KEY_J,"key.categories.galacticlightsabers");
    static final KeyMapping CAST=new KeyMapping("key.galacticlightsabers.cast",GLFW.GLFW_KEY_G,"key.categories.galacticlightsabers");
    public static final KeyMapping TOGGLE_LIGHTSABER=new KeyMapping(
            "key.galacticlightsabers.toggle",GLFW.GLFW_KEY_R,"key.categories.galacticlightsabers");
    public static final KeyMapping OPEN_COMBAT_FORMS=new KeyMapping(
            "key.galacticlightsabers.combat_forms",GLFW.GLFW_KEY_T,"key.categories.galacticlightsabers");
    @SubscribeEvent public static void registerKeys(RegisterKeyMappingsEvent e){
        e.register(TRAIL);e.register(SPECIAL);e.register(FEINT);e.register(EVADE);e.register(FLIP);e.register(OFFHAND);
        e.register(KASI_GUARD);e.register(SIDE); e.register(CAST); e.register(ABILITIES);
        e.register(TOGGLE_LIGHTSABER); e.register(OPEN_COMBAT_FORMS);
    }
    @SubscribeEvent public static void clientSetup(FMLClientSetupEvent e){
        e.enqueueWork(()->{
            animationsEnabled=net.minecraftforge.fml.ModList.get().isLoaded("playeranimator");
            if(animationsEnabled)SaberAnimations.register();
            registerBladeProperty(ModItems.BLUE_LIGHTSABER.get());registerBladeProperty(ModItems.GREEN_LIGHTSABER.get());
            registerBladeProperty(ModItems.RED_LIGHTSABER.get());registerBladeProperty(ModItems.RED_DOUBLE_LIGHTSABER.get());
            ItemProperties.register(ModItems.RED_DOUBLE_LIGHTSABER.get(),new ResourceLocation(GalacticLightsabers.MOD_ID,"rear_blade"),
                    (stack,level,entity,seed)->{var world=level!=null?level:Minecraft.getInstance().level;
                        return world==null?0F:LightsaberItem.getRearProgress(stack,world.getGameTime(),Minecraft.getInstance().getFrameTime());});registerBladeProperty(ModItems.PURPLE_LIGHTSABER.get());
        });
    }
    private static void registerBladeProperty(Item item){
        ItemProperties.register(item,new ResourceLocation(GalacticLightsabers.MOD_ID,"blade"),
                (stack,level,entity,seed)->{
                    var world=level!=null?level:Minecraft.getInstance().level;
                    return world==null?0F:LightsaberItem.getBladeProgress(stack,world.getGameTime(),Minecraft.getInstance().getFrameTime());
                });
    }
}

