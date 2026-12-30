package com.igorsusq.galacticlightsabers.client;

import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.client.event.ScreenEvent;

final class MenuPlaylist {
    private static final String NS = "galacticlightsabers";
    private static final String BREATHING = "vader_breathing";
    private static final List<String> TRACKS = List.of("menu_theme", "menu_force_suite",
            "menu_anakin_imperial_order66", "menu_jedi_temple_order66",
            "menu_battle_over_coruscant", "menu_force_theme_epic");
    private static final Random RANDOM = new Random();
    private static final MenuSequence SEQUENCE = new MenuSequence(RANDOM);
    private static MenuMusicSound playing;
    private static String selected;
    private static boolean stopped, started, breathing;
    private static int age;
    private static int retry;
    private static boolean muted;

    private MenuPlaylist() {}

    private static boolean exists(Minecraft mc, String name) {
        return name != null && mc.getResourceManager().getResource(
                new ResourceLocation(NS, "sounds/" + name + ".ogg")).isPresent()
                && mc.getSoundManager().getSoundEvent(new ResourceLocation(NS, name)) != null;
    }

    private static List<String> available(Minecraft mc) {
        return TRACKS.stream().filter(name -> exists(mc, name)).toList();
    }

    private static void clear(Minecraft mc) {
        if (playing != null) mc.getSoundManager().stop(playing);
        playing = null;
        age = 0;
        breathing = false;
    }

    private static void play(Minecraft mc, String name, boolean interlude) {
        clear(mc);
        if (!exists(mc, name)) { retry = 40; return; }
        if (!interlude) selected = name;
        breathing = interlude;
        playing = new MenuMusicSound(SoundEvent.createVariableRangeEvent(new ResourceLocation(NS, name)));
        mc.getSoundManager().play(playing);
        retry = 0;
    }

    private static void next(Minecraft mc, boolean allowBreathing) {
        String next = SEQUENCE.next(available(mc));
        if (next == null) { clear(mc); retry = 40; return; }
        selected = next;
        if (allowBreathing && exists(mc, BREATHING) && RANDOM.nextInt(10) == 0)
            play(mc, BREATHING, true);
        else play(mc, next, false);
    }

    static void tick(Minecraft mc) {
        if (mc.level != null || mc.player != null) {
            clear(mc);
            started = false;
            return;
        }
        if (!started && !(mc.screen instanceof TitleScreen)) return;
        started = true;
        // Suppress vanilla background music even while the menu player is stopped.
        if (!available(mc).isEmpty()) mc.getMusicManager().stopPlaying();
        if (stopped) return;
        boolean silent = mc.options.getSoundSourceVolume(SoundSource.MASTER) <= 0
                || mc.options.getSoundSourceVolume(SoundSource.MUSIC) <= 0;
        if (silent) {
            if (!muted) clear(mc);
            muted = true;
            return;
        }
        if (muted) {
            muted = false;
            if (exists(mc, selected)) play(mc, selected, false);
        }
        if (retry > 0) { retry--; return; }
        if (playing == null) { next(mc, false); return; }
        age++;
        if (breathing && age >= 200) { play(mc, selected, false); return; }
        // SoundEngine starts streaming asynchronously; do not skip tracks in the first second.
        if (age > 20 && (playing.isStopped() || !mc.getSoundManager().isActive(playing))) {
            if (breathing) play(mc, selected, false);
            else next(mc, age > 60);
        }
    }

    static void buttons(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof TitleScreen)) return;
        Minecraft mc = Minecraft.getInstance();
        Button stop = Button.builder(Component.literal(stopped ? ">" : "\u25A0"), button -> {
            if (stopped) {
                stopped = false;
                if (exists(mc, selected)) play(mc, selected, false);
                else next(mc, false);
            } else {
                stopped = true;
                clear(mc);
            }
            button.setMessage(Component.literal(stopped ? ">" : "\u25A0"));
            button.setTooltip(Tooltip.create(Component.translatable(stopped ?
                    "gui.galacticlightsabers.music.play" : "gui.galacticlightsabers.music.stop")));
        }).bounds(29, 6, 20, 20).tooltip(Tooltip.create(Component.translatable(stopped ?
                "gui.galacticlightsabers.music.play" : "gui.galacticlightsabers.music.stop"))).build();
        event.addListener(Button.builder(Component.literal("<<"), button -> {
            stopped = false;
            String previous = SEQUENCE.previous(available(mc));
            if (exists(mc, previous)) play(mc, previous, false);
            else next(mc, false);
            stop.setMessage(Component.literal("\u25A0"));
            stop.setTooltip(Tooltip.create(Component.translatable("gui.galacticlightsabers.music.stop")));
        }).bounds(6, 6, 20, 20).tooltip(Tooltip.create(Component.translatable(
                "gui.galacticlightsabers.music.previous"))).build());
        event.addListener(stop);
        event.addListener(Button.builder(Component.literal(">>"), button -> {
            stopped = false;
            next(mc, false);
            stop.setMessage(Component.literal("\u25A0"));
            stop.setTooltip(Tooltip.create(Component.translatable("gui.galacticlightsabers.music.stop")));
        }).bounds(52, 6, 20, 20).tooltip(Tooltip.create(Component.translatable(
                "gui.galacticlightsabers.music.next"))).build());
    }
}
