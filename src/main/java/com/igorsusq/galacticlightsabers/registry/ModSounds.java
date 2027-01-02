package com.igorsusq.galacticlightsabers.registry;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, GalacticLightsabers.MOD_ID);

    public record Set(RegistryObject<SoundEvent> hum, RegistryObject<SoundEvent> ignite,
                      RegistryObject<SoundEvent> retract, RegistryObject<SoundEvent> swing,
                      RegistryObject<SoundEvent> hit, RegistryObject<SoundEvent> turn) {}

    public static final Set JEDI = set("jedi");
    public static final Set SITH = set("sith");
    public static final RegistryObject<SoundEvent> FORCE_PUSH = sound("force_push");
    public static final RegistryObject<SoundEvent> BLASTER_SHOT = sound("blaster_shot");
    public static final RegistryObject<SoundEvent> MENU_THEME = sound("menu_theme");
    private static final java.util.Map<String,RegistryObject<SoundEvent>> MENU = java.util.Map.of(
            "menu_theme", MENU_THEME,
            "menu_force_suite", sound("menu_force_suite"),
            "menu_anakin_imperial_order66", sound("menu_anakin_imperial_order66"),
            "menu_jedi_temple_order66", sound("menu_jedi_temple_order66"),
            "menu_battle_over_coruscant", sound("menu_battle_over_coruscant"),
            "menu_force_theme_epic", sound("menu_force_theme_epic"),
            "vader_breathing", sound("vader_breathing"));
    public static SoundEvent menu(String name) { return MENU.get(name).get(); }

    private static Set set(String kind) {
        return new Set(sound("hum_" + kind), sound("ignite_" + kind), sound("retract_" + kind),
                sound("swing_" + kind), sound("hit_" + kind), sound("turn_" + kind));
    }

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                new ResourceLocation(GalacticLightsabers.MOD_ID, name)));
    }

    private ModSounds() {}
}
