package com.igorsusq.galacticlightsabers.item;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.SwordItem;

/** First-pass lightsaber item. Blade state is synchronized by the server packet. */
public class LightsaberItem extends SwordItem {
    public static final String ACTIVE_TAG = "LightsaberActive";

    public enum Color { BLUE, GREEN, RED, PURPLE }
    private final Color color;

    public LightsaberItem(Color color, Item.Properties properties) {
        // Player base (1) + iron tier bonus (2) + modifier (7) = 10 damage = 5 hearts.
        super(Tiers.IRON, 7.0F, -2.4F, properties);
        this.color = color;
    }

    public Color getColor() { return color; }
    public static boolean isActive(ItemStack stack) { return stack.getOrCreateTag().getBoolean(ACTIVE_TAG); }
    public static void setActive(ItemStack stack, boolean active) { stack.getOrCreateTag().putBoolean(ACTIVE_TAG, active); }

    public SoundEvent getIgniteSound() {
        return color == Color.RED ? SoundEvents.WITHER_SPAWN : SoundEvents.BEACON_ACTIVATE;
    }
    public SoundEvent getDeactivateSound() {
        return color == Color.RED ? SoundEvents.WITHER_DEATH : SoundEvents.BEACON_DEACTIVATE;
    }
    public SoundEvent getSwingSound() {
        return color == Color.RED ? SoundEvents.BLAZE_SHOOT : SoundEvents.PLAYER_ATTACK_SWEEP;
    }
}
