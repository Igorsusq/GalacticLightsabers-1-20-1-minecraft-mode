package com.igorsusq.galacticlightsabers.client;
import com.igorsusq.galacticlightsabers.combat.TerasKasi;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import net.minecraft.client.Minecraft;
final class KasiClient {
    private static boolean was;
    static void tick(Minecraft mc){
        if(mc.player==null||mc.level==null){was=false;return;}
        boolean held=mc.screen==null&&ClientModEvents.KASI_GUARD.isDown()&&TerasKasi.selected(mc.player)&&!LightsaberItem.heldActive(mc.player.getMainHandItem());
        mc.player.getPersistentData().putBoolean(TerasKasi.GUARD_TAG,held);
        if(held!=was||held&&mc.level.getGameTime()%8==0){ModNetwork.kasiGuard(held);was=held;}
    }
}
