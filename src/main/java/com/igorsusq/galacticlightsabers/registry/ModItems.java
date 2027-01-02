package com.igorsusq.galacticlightsabers.registry;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, GalacticLightsabers.MOD_ID);

    public static final RegistryObject<Item> BLUE_LIGHTSABER = ITEMS.register("blue_lightsaber", () -> new LightsaberItem(LightsaberItem.Color.BLUE, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> GREEN_LIGHTSABER = ITEMS.register("green_lightsaber", () -> new LightsaberItem(LightsaberItem.Color.GREEN, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> RED_LIGHTSABER = ITEMS.register("red_lightsaber", () -> new LightsaberItem(LightsaberItem.Color.RED, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> PURPLE_LIGHTSABER = ITEMS.register("purple_lightsaber", () -> new LightsaberItem(LightsaberItem.Color.PURPLE, new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> RED_DOUBLE_LIGHTSABER=ITEMS.register("red_double_lightsaber",
            ()->new LightsaberItem(LightsaberItem.Color.RED,new Item.Properties().stacksTo(1),true));

    public static final RegistryObject<Item> SAND_CLOAK=ITEMS.register("sand_cloak",()->new com.igorsusq.galacticlightsabers.item.CloakItem(0x9b8060));
    public static final RegistryObject<Item> DARK_CLOAK=ITEMS.register("dark_cloak",()->new com.igorsusq.galacticlightsabers.item.CloakItem(0x343039));
    public static final RegistryObject<Item> GREY_CLOAK=ITEMS.register("grey_cloak",()->new com.igorsusq.galacticlightsabers.item.CloakItem(0x6d7782));
    public static final RegistryObject<Item> PLO_EGG = ITEMS.register("plo_koon_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.PLO_KOON, 0x623720, 0x54BDFF, new Item.Properties()));

    public static final RegistryObject<Item> MAUL_EGG=ITEMS.register("darth_maul_spawn_egg",
        ()->new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.DARTH_MAUL,0x211c22,0x9b1b20,new Item.Properties()));

    public static final RegistryObject<Item> SIDIOUS_EGG=ITEMS.register("darth_sidious_spawn_egg",
        ()->new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.DARTH_SIDIOUS,0x211B1B,0xA51D27,new Item.Properties()));

    public static final RegistryObject<Item> BLASTER=ITEMS.register("blaster",()->new com.igorsusq.galacticlightsabers.item.BlasterItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> CA87_BLASTER=blaster("ca87_blaster");
    public static final RegistryObject<Item> DL44_BLASTER=blaster("dl44_blaster");
    public static final RegistryObject<Item> E11_BLASTER=blaster("e11_blaster");
    public static final RegistryObject<Item> EE3_BLASTER=blaster("ee3_blaster");
    public static final RegistryObject<Item> EE4_BLASTER=blaster("ee4_blaster");
    public static final RegistryObject<Item> MANDO_BLASTER=blaster("mando_blaster");
    public static final RegistryObject<Item> NN14_BLASTER=blaster("nn14_blaster");
    public static final RegistryObject<Item> ROCKET_BLASTER=blaster("rocket_blaster");
    public static final RegistryObject<Item> THERMAL_DETONATOR=blaster("thermal_detonator");
    private static RegistryObject<Item> blaster(String id){return ITEMS.register(id,()->new com.igorsusq.galacticlightsabers.item.BlasterItem(new Item.Properties().stacksTo(1)));}
    public static final RegistryObject<Item> CLONE_EGG=ITEMS.register("clone_trooper_spawn_egg",
        ()->new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.CLONE,0xd3d6d8,0x29333f,new Item.Properties()));
    private ModItems() {}
}

