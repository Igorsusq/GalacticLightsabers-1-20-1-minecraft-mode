package com.igorsusq.galacticlightsabers.registry;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GalacticLightsabers.MOD_ID);
    public static final RegistryObject<CreativeModeTab> LIGHTSABERS = TABS.register("lightsabers", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.galacticlightsabers"))
            .icon(() -> new ItemStack(ModItems.BLUE_LIGHTSABER.get()))
            .displayItems((parameters, output) -> {
                output.accept(ModItems.BLUE_LIGHTSABER.get());
                output.accept(ModItems.GREEN_LIGHTSABER.get());
                output.accept(ModItems.RED_LIGHTSABER.get());
                output.accept(ModItems.RED_DOUBLE_LIGHTSABER.get());
                output.accept(ModItems.PURPLE_LIGHTSABER.get());
                output.accept(ModItems.SAND_CLOAK.get());
                output.accept(ModItems.DARK_CLOAK.get());
                output.accept(ModItems.GREY_CLOAK.get());
                output.accept(ModItems.BLASTER.get());
                output.accept(ModItems.E11_BLASTER.get());
                output.accept(ModItems.CLONE_EGG.get());
                output.accept(ModItems.PLO_EGG.get());
                output.accept(ModItems.MAUL_EGG.get());
                output.accept(ModItems.SIDIOUS_EGG.get());
            }).build());
    private ModCreativeTabs() {}
}

