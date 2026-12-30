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
    private static boolean supplierSeen;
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
            // Color material IDs verified against Complementary's r5.10 shader source.
            name = name.toLowerCase(Locale.ROOT);
            return name.contains("complementary") && name.contains("5.10");
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return false;
        }
    }

    private static ItemStack stack(InteractionHand hand) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !complementary()) return ItemStack.EMPTY;
        supplierSeen = true;
        return mc.player.getItemInHand(hand);
    }

    public static boolean ownsLocalLight() {
        return supplierSeen && complementary();
    }

    private static float progress(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(stack.getItem() instanceof LightsaberItem)) return 0;
        return LightsaberItem.getBladeProgress(stack, mc.level.getGameTime(), mc.getFrameTime());
    }

    public static Integer material(InteractionHand hand) {
        ItemStack stack = stack(hand);
        if (!(stack.getItem() instanceof LightsaberItem saber)) return null;
        if (progress(stack) <= 0.015F) return -1;
        // The shader's own red, lime, purple and blue colored-light materials.
        return switch (saber.getColor()) {
            case RED -> 44070;
            case GREEN -> 44073;
            case BLUE -> 44077;
            case PURPLE -> 44078;
        };
    }

    public static Integer brightness(InteractionHand hand) {
        ItemStack stack = stack(hand);
        if (!(stack.getItem() instanceof LightsaberItem)) return null;
        return Math.round(14 * progress(stack));
    }
}
