package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = GalacticLightsabers.MOD_ID, value = Dist.CLIENT)
public class ClientForgeEvents {
    private static final Map<UUID, HumSound> HUMS = new HashMap<>();

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            HUMS.values().forEach(minecraft.getSoundManager()::stop);
            HUMS.clear();
            return;
        }

        if (minecraft.isPaused()) return;
        while (ClientModEvents.TOGGLE_LIGHTSABER.consumeClick()) {
            if (minecraft.screen == null && minecraft.player.getMainHandItem().getItem() instanceof LightsaberItem)
                ModNetwork.sendToggle();
        }

        var manager = minecraft.getSoundManager();
        HUMS.entrySet().removeIf(entry -> {
            var hum = entry.getValue();
            if (hum.isStopped() || !manager.isActive(hum) || minecraft.level.getPlayerByUUID(entry.getKey()) == null) {
                manager.stop(hum);
                return true;
            }
            return false;
        });
        for (var player : minecraft.level.players()) {
            var stack = player.getMainHandItem();
            boolean active = player.isAlive() && !player.isSpectator()
                    && stack.getItem() instanceof LightsaberItem && LightsaberItem.isActive(stack);
            if (ClientModEvents.animationsEnabled) SaberAnimations.update(player, active);
            if (!active) {
                HumSound old = HUMS.remove(player.getUUID());
                if (old != null) manager.stop(old);
                continue;
            }
            LightsaberItem saber = (LightsaberItem) stack.getItem();
            HumSound hum = HUMS.get(player.getUUID());
            if (hum == null || hum.isStopped() || !hum.matches(player, saber)) {
                if (hum != null) manager.stop(hum);
                hum = new HumSound(player, saber);
                HUMS.put(player.getUUID(), hum);
                minecraft.getSoundManager().play(hum);
            }
        }
    }
}
