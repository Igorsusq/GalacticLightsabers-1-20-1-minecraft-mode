package com.igorsusq.galacticlightsabers.item;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import java.util.List;

/** Cosmetic chest equipment; no armor stats and no dependence on a cape entitlement. */
public final class CloakItem extends Item implements Equipable {
    private final int color;
    public CloakItem(int color){super(new Item.Properties().stacksTo(1));this.color=color;}
    public int color(){return color;}
    @Override public EquipmentSlot getEquipmentSlot(){return EquipmentSlot.CHEST;}
    @Override public SoundEvent getEquipSound(){return SoundEvents.ARMOR_EQUIP_LEATHER;}
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        ItemStack held=player.getItemInHand(hand);
        ItemStack chest=player.getItemBySlot(EquipmentSlot.CHEST);
        // Respect locked equipment, and let the normal inventory handle removing a cloak.
        if(!chest.isEmpty())return InteractionResultHolder.fail(held);
        if(!level.isClientSide){
            player.setItemSlot(EquipmentSlot.CHEST,held.copy());
            player.playSound(getEquipSound(),.7F,1F);
            if(!player.isCreative())held.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(held,level.isClientSide);
    }
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag){
        lines.add(Component.translatable("tooltip.galacticlightsabers.cloak"));
    }
}
