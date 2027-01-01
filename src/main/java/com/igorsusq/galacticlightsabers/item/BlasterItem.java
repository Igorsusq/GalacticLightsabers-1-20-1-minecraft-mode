package com.igorsusq.galacticlightsabers.item;
import com.igorsusq.galacticlightsabers.entity.BlasterBolt;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public final class BlasterItem extends Item {
    public BlasterItem(Properties properties){super(properties);}
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        ItemStack stack=player.getItemInHand(hand);
        if(hand!=InteractionHand.MAIN_HAND||player.getCooldowns().isOnCooldown(this))return InteractionResultHolder.fail(stack);
        if(!level.isClientSide){
            var look=player.getLookAngle();
            if(BlasterBolt.fire(player,player.getEyePosition().add(look.scale(.65)).add(0,-.18,0),look)){
                player.getCooldowns().addCooldown(this,6);player.swing(hand,true);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
    }
}
