package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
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
            HUMS.clear();
            return;
        }

        while (ClientModEvents.TOGGLE_LIGHTSABER.consumeClick()) {
            ModNetwork.sendToggle();
        }

        for (Player player : minecraft.level.players()) {
            var stack = player.getMainHandItem();
            if (!(stack.getItem() instanceof LightsaberItem saber) || !LightsaberItem.isActive(stack)) continue;
            HumSound hum = HUMS.get(player.getUUID());
            if (hum == null || hum.isStopped() || !hum.matches(player, saber)) {
                hum = new HumSound(player, saber);
                HUMS.put(player.getUUID(), hum);
                minecraft.getSoundManager().play(hum);
            }
        }
    }
}
