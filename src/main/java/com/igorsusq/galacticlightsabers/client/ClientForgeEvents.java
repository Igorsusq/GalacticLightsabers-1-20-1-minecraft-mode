package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import com.igorsusq.galacticlightsabers.registry.ModItems;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = GalacticLightsabers.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
class ClientKeyRegistration {
    static final KeyMapping TOGGLE_LIGHTSABER = new KeyMapping(
            "key.galacticlightsabers.toggle", GLFW.GLFW_KEY_R, "key.categories.galacticlightsabers");

    @SubscribeEvent
    static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_LIGHTSABER);
        registerBladeProperty(ModItems.BLUE_LIGHTSABER.get());
        registerBladeProperty(ModItems.GREEN_LIGHTSABER.get());
        registerBladeProperty(ModItems.RED_LIGHTSABER.get());
        registerBladeProperty(ModItems.PURPLE_LIGHTSABER.get());
    }

    private static void registerBladeProperty(net.minecraft.world.item.Item item) {
        ItemProperties.register(item, new ResourceLocation(GalacticLightsabers.MOD_ID, "blade"),
                (stack, level, entity, seed) -> LightsaberItem.getBladeProgress(stack));
    }
}

@Mod.EventBusSubscriber(modid = GalacticLightsabers.MOD_ID, value = Dist.CLIENT)
public class ClientForgeEvents {
    private static final float ANIMATION_SPEED = 0.12F;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;

        while (ClientKeyRegistration.TOGGLE_LIGHTSABER.consumeClick()) {
            ModNetwork.sendToggle();
        }

        // Animate every carried saber, so switching hands/inventory does not reset its blade.
        for (ItemStack stack : minecraft.player.getInventory().items) {
            animateStack(stack);
        }
        for (ItemStack stack : minecraft.player.getInventory().offhand) {
            animateStack(stack);
        }
    }

    private static void animateStack(ItemStack stack) {
        if (!(stack.getItem() instanceof LightsaberItem)) return;
        float current = LightsaberItem.getBladeProgress(stack);
        float target = LightsaberItem.isActive(stack) ? 1.0F : 0.0F;
        LightsaberItem.setBladeProgress(stack, Mth.approach(current, target, ANIMATION_SPEED));
    }
}
