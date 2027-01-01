package com.igorsusq.galacticlightsabers;

import com.igorsusq.galacticlightsabers.network.ModNetwork;
import com.igorsusq.galacticlightsabers.registry.ModCreativeTabs;
import com.igorsusq.galacticlightsabers.registry.ModItems;
import com.igorsusq.galacticlightsabers.registry.ModEntities;
import com.igorsusq.galacticlightsabers.registry.ModSounds;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(GalacticLightsabers.MOD_ID)
public class GalacticLightsabers {
    public static final String MOD_ID = "galacticlightsabers";

    public GalacticLightsabers() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        yesman.epicfight.world.capabilities.item.Style.ENUM_MANAGER.registerEnumCls(MOD_ID, com.igorsusq.galacticlightsabers.combat.EpicSaberCombat.FormStyle.class);
        modBus.addListener(com.igorsusq.galacticlightsabers.combat.EpicSaberCombat::register);
        modBus.addListener(com.igorsusq.galacticlightsabers.combat.SaberChoreography::register);
        ModEntities.TYPES.register(modBus);
        modBus.addListener(ModEntities::attributes);
        ModItems.ITEMS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        ModNetwork.register();
    }
}
