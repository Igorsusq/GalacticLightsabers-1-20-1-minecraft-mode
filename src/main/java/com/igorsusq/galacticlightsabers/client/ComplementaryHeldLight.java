package com.igorsusq.galacticlightsabers.client;

import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import java.lang.reflect.Method;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** Optional Oculus bridge. No hard dependency on Oculus or a replacement light engine. */
public final class ComplementaryHeldLight {
    private static Method packName;
    private static boolean lookedUp;
    private static boolean idSeen, lightSeen;
    private static String lastPack = "";
    private static boolean patched;
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
    private ComplementaryHeldLight() {}

    private static boolean complementary() {
        if (!lookedUp) {
            lookedUp = true;
            for (String name : new String[]{"net.irisshaders.iris.Iris", "net.coderbot.iris.Iris"}) {
                try {
                    packName = Class.forName(name).getMethod("getCurrentPackName");
                    break;
                } catch (ReflectiveOperationException | LinkageError ignored) {}
            }
        }
        if (packName == null) return false;
        try {
            Object value = packName.invoke(null);
            if (!(value instanceof String name)) return false;
            name = name.toLowerCase(Locale.ROOT);
            if (!name.equals(lastPack)) {
                lastPack = name; idSeen = false; lightSeen = false;
                patched = name.contains("galactic-rgb");
                LOG.info("[GL light] Shader pack: {}; RGB patch={}", name, patched);
            }
            return name.contains("complementary") && (name.contains("5.9.3") || name.contains("5.10"));
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return false;
        }
    }

    private static ItemStack stack(InteractionHand hand) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !complementary()) return ItemStack.EMPTY;
        return mc.player.getItemInHand(hand);
    }

    private static boolean forceHand(InteractionHand hand){
        var mc=Minecraft.getInstance();
        return mc.player!=null && mc.level!=null && complementary() && ForceClient.lightning(mc.player)
                && hand==InteractionHand.OFF_HAND && mc.player.getOffhandItem().isEmpty();
    }
    public static boolean ownsForceLight(){
        return forceHand(InteractionHand.OFF_HAND) && idSeen && lightSeen;
    }
    public static boolean ownsLocalLight() {
        return complementary() && idSeen && lightSeen;
    }

    private static float progress(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(stack.getItem() instanceof LightsaberItem)||LightsaberItem.inFlight(stack)) return 0;
        return LightsaberItem.maxBladeProgress(stack, mc.level.getGameTime(), mc.getFrameTime());
    }

    public static Integer material(InteractionHand hand) {
        if(forceHand(hand)){idSeen=true;return patched?44992:44077;}
        ItemStack stack = stack(hand);
        if (!(stack.getItem() instanceof LightsaberItem saber)) return null;
        if (progress(stack) <= 0.015F) return -1;
        if (!idSeen) LOG.info("[GL light] Oculus held-item RGB hook active");
        idSeen = true;
        if (patched) return switch (saber.getColor()) {
            case RED -> 44990; case GREEN -> 44991; case BLUE -> 44992; case PURPLE -> 44993;
        };
        // Native materials present in both r5.9.3 and r5.10.x.
        return switch (saber.getColor()) {
            case RED -> 44070;
            case GREEN -> 44073;
            case BLUE -> 44077;
            case PURPLE -> 44078;
        };
    }

    public static Integer brightness(InteractionHand hand) {
        if(forceHand(hand)){lightSeen=true;return Math.round(6*ForceClient.charge(Minecraft.getInstance().player));}
        ItemStack stack = stack(hand);
        if (!(stack.getItem() instanceof LightsaberItem)) return null;
        if (!lightSeen) LOG.info("[GL light] Oculus held-light brightness hook active");
        lightSeen = true;
        return Math.round(14 * progress(stack));
    }
}
