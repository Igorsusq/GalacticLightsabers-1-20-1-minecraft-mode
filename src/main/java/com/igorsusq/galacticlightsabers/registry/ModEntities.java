package com.igorsusq.galacticlightsabers.registry;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.entity.PloKoon;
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

    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(PLO_KOON.get(), PloKoon.attributes().build());
    }
    private ModEntities() {}
}
