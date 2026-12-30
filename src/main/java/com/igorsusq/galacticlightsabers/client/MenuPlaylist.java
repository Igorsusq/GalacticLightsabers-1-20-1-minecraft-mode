package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.registry.ModSounds;
import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.client.event.ScreenEvent;

final class MenuPlaylist {
    private static final String NS = "galacticlightsabers";
    private static final String BREATHING = "vader_breathing";
    private static final List<String> TRACKS = List.of("menu_theme", "menu_force_suite",
            "menu_anakin_imperial_order66", "menu_jedi_temple_order66",
            "menu_battle_over_coruscant", "menu_force_theme_epic");
    private static final Map<String,String> TITLES = Map.of(
            "menu_theme", "Main Theme", "menu_force_suite", "The Force Suite",
            "menu_anakin_imperial_order66", "Anakin / Imperial March",
            "menu_jedi_temple_order66", "Jedi Temple / Order 66",
            "menu_battle_over_coruscant", "Battle Over Coruscant",
            "menu_force_theme_epic", "The Force Theme — Epic",
            BREATHING, "Darth Vader — Breathing");
    private static final Random RANDOM = new Random();
    private static final MenuSequence SEQUENCE = new MenuSequence(RANDOM);
    private static final org.slf4j.Logger LOG = LogUtils.getLogger();
    private static List<String> available = List.of();
    private static MenuMusicSound playing;
    private static String selected, pending, audible;
    private static boolean stopped, started, muted, breathing;
    private static int age, wait, scan;

    private MenuPlaylist() {}
    private static ResourceLocation id(String name) { return new ResourceLocation(NS, name); }
    private static boolean exists(Minecraft mc, String name) {
        return name != null && mc.getResourceManager().getResource(id("sounds/" + name + ".ogg")).isPresent()
                && mc.getSoundManager().getSoundEvent(id(name)) != null;
    }
    private static void refresh(Minecraft mc) {
        List<String> next = TRACKS.stream().filter(name -> exists(mc, name)).toList();
        if (!next.equals(available) || !started) {
            LOG.info("[GL menu] Available {}/{}: {}; Vader: {}", next.size(), TRACKS.size(), next, exists(mc, BREATHING));
            for (String track : TRACKS) if (!next.contains(track)) LOG.warn("[GL menu] Track unavailable: {} (file={}, event={})", track,
                mc.getResourceManager().getResource(id("sounds/" + track + ".ogg")).isPresent(), mc.getSoundManager().getSoundEvent(id(track)) != null);
        }
        available = next;
    }
    private static void silence(Minecraft mc) {
        if (playing != null) {
            playing.cancel();
            mc.getSoundManager().stop(playing);
        }
        // Stop by resource ID as well: a stream that is still opening may outlive its instance.
        for (String track : TRACKS) mc.getSoundManager().stop(id(track), SoundSource.MUSIC);
        mc.getSoundManager().stop(id(BREATHING), SoundSource.MUSIC);
        playing = null; audible = null; age = 0; breathing = false;
    }
    private static void queue(Minecraft mc, String name) {
        silence(mc);
        pending = name;
        wait = 2; // Let the old OpenAL stream close before starting another.
    }
    private static void start(Minecraft mc) {
        String name = pending; pending = null;
        if (!exists(mc, name)) { LOG.warn("[GL menu] Cannot start {}",name); return; }
        breathing = BREATHING.equals(name);
        audible = name;
        playing = new MenuMusicSound(ModSounds.menu(name));
        mc.getSoundManager().play(playing);
        age = 0;
        LOG.info("[GL menu] Playing {} ({})", name, TITLES.get(name));
    }
    private static void next(Minecraft mc, boolean interlude) {
        refresh(mc);
        String name = SEQUENCE.next(available);
        if (name == null) { pending = null; silence(mc); stopped = true; return; }
        selected = name;
        queue(mc, interlude && exists(mc, BREATHING) && RANDOM.nextInt(10)==0 ? BREATHING : name);
    }
    static void tick(Minecraft mc) {
        if (mc.level != null || mc.player != null) {
            if (started || playing != null || pending != null) { silence(mc); pending = null; }
            started = false; return;
        }
        if (!started && !(mc.screen instanceof TitleScreen)) return;
        if (!started) { refresh(mc); started = true; scan = 0; }
        if (++scan >= 40) { refresh(mc); scan = 0; }
        if (!available.isEmpty()) mc.getMusicManager().stopPlaying();
        if (stopped) return;
        boolean silent = mc.options.getSoundSourceVolume(SoundSource.MASTER) <= 0 || mc.options.getSoundSourceVolume(SoundSource.MUSIC) <= 0;
        if (silent) {
            if (!muted) { silence(mc); pending = null; muted = true; }
            return;
        }
        if (muted) { muted = false; if (exists(mc, selected)) queue(mc, selected); }
        if (pending != null) { if (wait-- <= 0) start(mc); return; }
        if (playing == null) { if (!available.isEmpty()) next(mc, false); return; }
        age++;
        if (breathing && age >= 200) { queue(mc, selected); return; }
        if (age > 40 && (playing.isStopped() || !mc.getSoundManager().isActive(playing))) {
            if (breathing) queue(mc, selected);
            else {
                LOG.info("[GL menu] Finished {} after {} ticks", audible, age);
                if (available.size() == 1) { silence(mc); stopped = true; }
                else next(mc, age > 60);
            }
        }
    }
    static void buttons(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof TitleScreen)) return;
        Minecraft mc = Minecraft.getInstance();
        Button stop = Button.builder(Component.literal(stopped ? ">" : "\u25A0"), button -> {
            if (stopped) { stopped = false; if (exists(mc, selected)) queue(mc, selected); else next(mc, false); }
            else { stopped = true; pending = null; silence(mc); LOG.info("[GL menu] Stopped by user"); }
            updateStop(button);
        }).bounds(29, 6, 20, 20).build();
        updateStop(stop);
        event.addListener(Button.builder(Component.literal("<<"), button -> {
            stopped = false; refresh(mc);
            String previous = SEQUENCE.previous(available);
            if (exists(mc, previous)) { selected = previous; queue(mc, previous); } else next(mc, false);
            updateStop(stop);
        }).bounds(6, 6, 20, 20).tooltip(Tooltip.create(Component.translatable("gui.galacticlightsabers.music.previous"))).build());
        event.addListener(stop);
        event.addListener(Button.builder(Component.literal(">>"), button -> {
            stopped = false; next(mc, false); updateStop(stop);
        }).bounds(52, 6, 20, 20).tooltip(Tooltip.create(Component.translatable("gui.galacticlightsabers.music.next"))).build());
    }
    private static void updateStop(Button button) {
        button.setMessage(Component.literal(stopped ? ">" : "\u25A0"));
        button.setTooltip(Tooltip.create(Component.translatable(stopped ? "gui.galacticlightsabers.music.play" : "gui.galacticlightsabers.music.stop")));
    }
    static void render(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof TitleScreen)) return;
        var mc = Minecraft.getInstance();
        String name = audible != null ? audible : pending != null ? pending : selected;
        String title = name == null ? "—" : TITLES.getOrDefault(name,name);
        String line = (stopped ? "II " : "") + title;
        event.getGuiGraphics().drawString(mc.font, mc.font.plainSubstrByWidth(line, Math.max(72, Math.min(180,event.getScreen().width/3))),6,30,0xffffff,true);
        event.getGuiGraphics().drawString(mc.font, "Tracks: " + available.size() + "/" + TRACKS.size(),6,41,available.size()==TRACKS.size()?0x9fe5a9:0xffbb55,true);
    }
}
