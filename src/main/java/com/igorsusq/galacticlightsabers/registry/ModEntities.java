package com.igorsusq.galacticlightsabers.registry;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.entity.PloKoon;
import com.igorsusq.galacticlightsabers.entity.TelekineticMass;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, GalacticLightsabers.MOD_ID);
    public static final RegistryObject<EntityType<PloKoon>> PLO_KOON = TYPES.register("plo_koon",
            () -> EntityType.Builder.of(PloKoon::new, MobCategory.CREATURE).sized(.6F, 1.8F)
                    .clientTrackingRange(8).build(GalacticLightsabers.MOD_ID + ":plo_koon"));

    public static final RegistryObject<EntityType<com.igorsusq.galacticlightsabers.entity.DarthMaul>> DARTH_MAUL=TYPES.register("darth_maul",
        ()->EntityType.Builder.of(com.igorsusq.galacticlightsabers.entity.DarthMaul::new,MobCategory.CREATURE).sized(.6F,1.8F).clientTrackingRange(8).build(GalacticLightsabers.MOD_ID+":darth_maul"));

    public static final RegistryObject<EntityType<com.igorsusq.galacticlightsabers.entity.DarthSidious>> DARTH_SIDIOUS=TYPES.register("darth_sidious",
        ()->EntityType.Builder.of(com.igorsusq.galacticlightsabers.entity.DarthSidious::new,MobCategory.CREATURE).sized(.6F,1.8F).clientTrackingRange(12).build(GalacticLightsabers.MOD_ID+":darth_sidious"));

    public static final RegistryObject<EntityType<TelekineticMass>> TELEKINETIC_MASS = TYPES.register("telekinetic_mass",
            () -> EntityType.Builder.<TelekineticMass>of(TelekineticMass::new,MobCategory.MISC).sized(2.16F,2.16F)
                    .clientTrackingRange(10).updateInterval(1).build(GalacticLightsabers.MOD_ID+":telekinetic_mass"));

    public static final RegistryObject<EntityType<com.igorsusq.galacticlightsabers.entity.ThrownSaber>> THROWN_SABER=TYPES.register("thrown_saber",
            ()->EntityType.Builder.<com.igorsusq.galacticlightsabers.entity.ThrownSaber>of(com.igorsusq.galacticlightsabers.entity.ThrownSaber::new,MobCategory.MISC)
                    .sized(.35F,.35F).clientTrackingRange(10).updateInterval(1).noSave().build(GalacticLightsabers.MOD_ID+":thrown_saber"));

    public static final RegistryObject<EntityType<com.igorsusq.galacticlightsabers.entity.CloneTrooper>> CLONE=TYPES.register("clone_trooper",
        ()->EntityType.Builder.of(com.igorsusq.galacticlightsabers.entity.CloneTrooper::new,MobCategory.CREATURE).sized(.6F,1.8F).clientTrackingRange(10).build(GalacticLightsabers.MOD_ID+":clone_trooper"));
    public static final RegistryObject<EntityType<com.igorsusq.galacticlightsabers.entity.BlasterBolt>> BLASTER_BOLT=TYPES.register("blaster_bolt",
        ()->EntityType.Builder.<com.igorsusq.galacticlightsabers.entity.BlasterBolt>of(com.igorsusq.galacticlightsabers.entity.BlasterBolt::new,MobCategory.MISC).sized(.14F,.14F).clientTrackingRange(12).updateInterval(1).noSave().build(GalacticLightsabers.MOD_ID+":blaster_bolt"));
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(CLONE.get(),com.igorsusq.galacticlightsabers.entity.CloneTrooper.attributes().build());
        event.put(PLO_KOON.get(), PloKoon.attributes().build());
        event.put(DARTH_MAUL.get(),com.igorsusq.galacticlightsabers.entity.DarthMaul.attributes().build());
        event.put(DARTH_SIDIOUS.get(),com.igorsusq.galacticlightsabers.entity.DarthSidious.attributes().build());
    }
    private ModEntities() {}
}

