package com.igorsusq.galacticlightsabers.network;
import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=GalacticLightsabers.MOD_ID)
public final class BeltSync {
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event){
        if(event.phase!=TickEvent.Phase.END||!(event.player instanceof ServerPlayer p)||p.tickCount%10!=0)return;
        ItemStack first=ItemStack.EMPTY,second=ItemStack.EMPTY;
        for(int i=0;i<9;i++){
            if(i==p.getInventory().selected)continue;
            var stack=p.getInventory().getItem(i);
            if(!(stack.getItem() instanceof LightsaberItem)||LightsaberItem.inFlight(stack))continue;
            var hilt=new ItemStack(stack.getItem());
            if(first.isEmpty())first=hilt;else{second=hilt;break;}
        }
        ModNetwork.belt(p,first,second);
    }
}
