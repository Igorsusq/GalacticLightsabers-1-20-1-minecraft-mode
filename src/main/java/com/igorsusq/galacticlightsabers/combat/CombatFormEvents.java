package com.igorsusq.galacticlightsabers.combat;
import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.network.ModNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid=GalacticLightsabers.MOD_ID)
public final class CombatFormEvents {
 @SubscribeEvent public static void clone(PlayerEvent.Clone e){
  e.getEntity().getPersistentData().putString(CombatForm.TAG,e.getOriginal().getPersistentData().getString(CombatForm.TAG));
 }
 @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){
  if(e.getEntity() instanceof ServerPlayer p) ModNetwork.syncCombatForm(p,p);
 }
 @SubscribeEvent public static void tracking(PlayerEvent.StartTracking e){
  if(e.getTarget() instanceof ServerPlayer target && e.getEntity() instanceof ServerPlayer observer)
   ModNetwork.syncCombatForm(target,observer);
 }
 private CombatFormEvents(){}
}