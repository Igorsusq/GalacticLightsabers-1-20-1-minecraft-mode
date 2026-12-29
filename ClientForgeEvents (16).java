package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = GalacticLightsabers.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
class ClientKeyRegistration {
    static final KeyMapping TOGGLE_LIGHTSABER = new KeyMapping("key.galacticlightsabers.toggle", GLFW.GLFW_KEY_R, "key.categories.galacticlightsabers");
    @SubscribeEvent
    static void registerKeys(RegisterKeyMappingsEvent event) { event.register(TOGGLE_LIGHTSABER); }
}

@Mod.EventBusSubscriber(modid = GalacticLightsabers.MOD_ID, value = Dist.CLIENT)
public class ClientForgeEvents {
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        while (ClientKeyRegistration.TOGGLE_LIGHTSABER.consumeClick()) ModNetwork.sendToggle();
    }
}
