package com.igorsusq.galacticlightsabers.item;

import com.igorsusq.galacticlightsabers.registry.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;

/** Lightsaber item. The server stores the state and toggle time; the client derives the blade length. */
public class LightsaberItem extends SwordItem {
    public static final String ACTIVE_TAG = "LightsaberActive";
    public static final String TOGGLED_TAG = "LightsaberToggled";
    private static final String START_TAG = "LightsaberStart";
    private static final float ANIMATION_TICKS = 8.0F;

    public enum Color { BLUE, GREEN, RED, PURPLE }
    private final Color color;

    public LightsaberItem(Color color, Item.Properties properties) {
        // Player base (1) + iron tier bonus (2) + modifier (7) = 10 damage = 5 hearts.
        super(Tiers.IRON, 7, -2.4F, properties);
        this.color = color;
    }

    public Color getColor() { return color; }

    public ModSounds.Set sounds() { return color == Color.RED ? ModSounds.SITH : ModSounds.JEDI; }

    public static boolean isActive(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(ACTIVE_TAG);
    }

    public static void setActive(ItemStack stack, boolean active, long gameTime) {
        float start = getBladeProgress(stack, gameTime, 0);
        stack.getOrCreateTag().putFloat(START_TAG, start);
        stack.getOrCreateTag().putBoolean(ACTIVE_TAG, active);
        stack.getOrCreateTag().putLong(TOGGLED_TAG, gameTime);
    }

    /** 0 = only the hilt, 1 = blade fully extended. */
    public static float getBladeProgress(ItemStack stack, long gameTime, float partialTick) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TOGGLED_TAG)) return isActive(stack) ? 1.0F : 0.0F;
        boolean active = isActive(stack);
        float start = tag.contains(START_TAG) ? tag.getFloat(START_TAG) : (active ? 0 : 1);
        float passed = Math.max(0, gameTime - tag.getLong(TOGGLED_TAG) + partialTick) / ANIMATION_TICKS;
        return net.minecraft.util.Mth.clamp(start + (active ? passed : -passed), 0.0F, 1.0F);
    }

    @Override
    public boolean isDamageable(ItemStack stack) { return false; }

    // Without this the hand "re-equips" the item every time its NBT changes.
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public boolean onEntitySwing(ItemStack stack, LivingEntity entity) {
        if (!entity.level().isClientSide && isActive(stack) && !entity.swinging) {
            play(entity, sounds().swing().get());
        }
        return false;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (isActive(stack)) play(target, sounds().hit().get());
        return super.hurtEnemy(stack, target, attacker);
    }

    private static void play(LivingEntity source, SoundEvent sound) {
        source.level().playSound(null, source.getX(), source.getY(), source.getZ(),
                sound, SoundSource.PLAYERS, 0.8F, 0.95F + source.getRandom().nextFloat() * 0.1F);
    }
}
