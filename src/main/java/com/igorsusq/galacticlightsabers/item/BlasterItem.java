package com.igorsusq.galacticlightsabers.item;
import com.igorsusq.galacticlightsabers.entity.BlasterBolt;
import net.minecraft.world.InteractionHand;
import com.igorsusq.galacticlightsabers.entity.BlasterCycle;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public final class BlasterItem extends Item {
    public BlasterItem(Properties properties){super(properties);}
    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer){
        consumer.accept(new com.igorsusq.galacticlightsabers.client.BlasterPose());
    }
    @Override public boolean shouldCauseReequipAnimation(ItemStack oldStack,ItemStack newStack,boolean slotChanged){
        return slotChanged||oldStack.getItem()!=newStack.getItem();
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        ItemStack stack=player.getItemInHand(hand);
        if(hand!=InteractionHand.MAIN_HAND||player.getCooldowns().isOnCooldown(this))return InteractionResultHolder.fail(stack);
        if(!level.isClientSide){
            var look=player.getLookAngle();
            if(BlasterBolt.fire(player,player.getEyePosition().add(look.scale(.65)).add(0,-.18,0),look)){
                int shots=stack.getOrCreateTag().getInt("GLShots")+1;
                boolean reload=shots>=BlasterCycle.CAPACITY&&!player.isCreative();
                stack.getOrCreateTag().putInt("GLShots",reload||player.isCreative()?0:shots);
                stack.getOrCreateTag().putLong("GLShotAt",level.getGameTime());
                stack.getOrCreateTag().putBoolean("GLReload",reload);
                player.getCooldowns().addCooldown(this,reload?BlasterCycle.RELOAD:BlasterCycle.INTERVAL);
                if(reload){
                    level.playSound(null,player.blockPosition(),net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_CLOSE,net.minecraft.sounds.SoundSource.PLAYERS,.6F,1.3F);
                    player.displayClientMessage(net.minecraft.network.chat.Component.translatable("combat.galacticlightsabers.blaster_reload"),true);
                }
            }
        }
        return InteractionResultHolder.consume(stack);
    }
}
