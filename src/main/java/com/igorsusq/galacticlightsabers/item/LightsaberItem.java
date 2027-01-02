package com.igorsusq.galacticlightsabers.item;

import com.igorsusq.galacticlightsabers.registry.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import java.util.function.Consumer;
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
    private static final String REAR_ACTIVE="GLRearActive",REAR_START="GLRearStart",REAR_TOGGLED="GLRearToggle";
    private static final SwingSoundLimiter<LivingEntity> SWING_SOUNDS = new SwingSoundLimiter<>();
    private static final float ANIMATION_TICKS = 8.0F;

    public enum Color { BLUE, GREEN, RED, PURPLE }
    private final Color color;
    private final boolean staff;
    public static final String THROWN_TAG="GLThrown";
    public boolean isStaff(){return staff;}
    public static boolean staff(ItemStack stack){return stack.getItem() instanceof LightsaberItem item&&item.isStaff();}
    public static boolean heldActive(ItemStack stack){return stack.getItem() instanceof LightsaberItem&&isActive(stack)&&!inFlight(stack);}
    public static boolean inFlight(ItemStack stack){return stack.hasTag()&&stack.getTag().getBoolean(THROWN_TAG);}
    public static boolean dual(LivingEntity e){return heldActive(e.getMainHandItem())&&heldActive(e.getOffhandItem())&&!staff(e.getMainHandItem())&&!staff(e.getOffhandItem());}
    public static com.igorsusq.galacticlightsabers.combat.CombatForm effective(LivingEntity e,com.igorsusq.galacticlightsabers.combat.CombatForm selected){
        return com.igorsusq.galacticlightsabers.combat.CombatForm.effective(selected,dual(e),staff(e.getMainHandItem()));
    }

    public LightsaberItem(Color color, Item.Properties properties) {
        this(color,properties,false);
    }
    public LightsaberItem(Color color,Item.Properties properties,boolean staff) {
        // Player base (1) + iron tier bonus (2) + modifier (7) = 10 damage = 5 hearts.
        super(Tiers.IRON, staff?8:7, -2.4F, properties);
        this.staff=staff;
        this.color = color;
    }

    /** Forge's stack-sensitive modifier hook: an extinguished hilt adds no melee damage. */
    @Override
    public com.google.common.collect.Multimap<net.minecraft.world.entity.ai.attributes.Attribute,
            net.minecraft.world.entity.ai.attributes.AttributeModifier> getAttributeModifiers(
            net.minecraft.world.entity.EquipmentSlot slot, ItemStack stack) {
        var modifiers=super.getAttributeModifiers(slot,stack);
        if(slot!=net.minecraft.world.entity.EquipmentSlot.MAINHAND)return modifiers;
        if(heldActive(stack)&&(!staff||activeBladeCount(stack)==2))return modifiers;
        var copy=com.google.common.collect.HashMultimap.create(modifiers);
        if(heldActive(stack)){
            // One lit end has the same base damage as an ordinary lightsaber.
            var damage=net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE;
            for(var modifier:java.util.List.copyOf(copy.get(damage))){
                copy.remove(damage,modifier);
                copy.put(damage,new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                        modifier.getId(),modifier.getName(),modifier.getAmount()-1,modifier.getOperation()));
            }
        }else{
            copy.removeAll(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
            copy.removeAll(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED);
        }
        return copy;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new com.igorsusq.galacticlightsabers.client.SaberHand());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || !heldActive(stack))
            return InteractionResultHolder.pass(stack);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    // Leave UseAnim.NONE in place. Vanilla's shield pose also blocks projectiles.
    @Override public int getUseDuration(ItemStack stack) { return 72000; }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!heldActive(stack) || user.getUsedItemHand() != InteractionHand.MAIN_HAND)
            user.stopUsingItem();
    }

    @Override public void inventoryTick(ItemStack stack,Level level,net.minecraft.world.entity.Entity entity,int slot,boolean selected){
        super.inventoryTick(stack,level,entity,slot,selected);
        if(!level.isClientSide&&inFlight(stack)&&(!(entity instanceof LivingEntity player)
            ||!com.igorsusq.galacticlightsabers.combat.SaberThrow.owns(player,stack)))stack.removeTagKey(THROWN_TAG);
        // A hilt stowed in a player's inventory must never retain an ignited blade.
        // The offhand remains a legitimate second weapon and in-flight stacks are reserved.
        if(!level.isClientSide&&entity instanceof net.minecraft.world.entity.player.Player p
                &&stack!=p.getMainHandItem()&&stack!=p.getOffhandItem()&&!inFlight(stack)&&isActive(stack)){
            setActive(stack,false,level.getGameTime());setRearActive(stack,false,level.getGameTime());
            p.getInventory().setChanged();
        }
    }
    public Color getColor() { return color; }

    public ModSounds.Set sounds() { return color == Color.RED ? ModSounds.SITH : ModSounds.JEDI; }

    public static long transitionTick(ItemStack stack,boolean rear){
        var tag=stack.getTag();String key=rear?REAR_TOGGLED:TOGGLED_TAG;
        return tag!=null&&tag.contains(key)?tag.getLong(key):Long.MIN_VALUE;
    }
    public static void swingSound(LivingEntity e,ItemStack stack){
        if(!e.level().isClientSide&&heldActive(stack)&&stack.getItem() instanceof LightsaberItem saber)
            play(e,saber.sounds().swing().get(),.72F);
    }
    public static boolean frontActive(ItemStack stack) {
        CompoundTag tag=stack.getTag();return tag!=null&&tag.getBoolean(ACTIVE_TAG);
    }
    public static boolean rearActive(ItemStack stack){
        return staff(stack)&&stack.hasTag()&&stack.getTag().getBoolean(REAR_ACTIVE);
    }
    public static int activeBladeCount(ItemStack stack){
        if(!(stack.getItem() instanceof LightsaberItem))return 0;
        return (frontActive(stack)?1:0)+(rearActive(stack)?1:0);
    }
    public static boolean isActive(ItemStack stack) {return activeBladeCount(stack)>0;}
    public static float maxBladeProgress(ItemStack stack,long gameTime,float partial){
        return Math.max(getBladeProgress(stack,gameTime,partial),getRearProgress(stack,gameTime,partial));
    }

    @Override public void appendHoverText(ItemStack stack,Level level,
            java.util.List<net.minecraft.network.chat.Component> lines,net.minecraft.world.item.TooltipFlag flag){
        super.appendHoverText(stack,level,lines,flag);
        if(!staff)return;
        for(boolean rear:new boolean[]{false,true}){
            boolean active=rear?rearActive(stack):frontActive(stack);
            lines.add(net.minecraft.network.chat.Component.translatable(
                    rear?"tooltip.galacticlightsabers.staff.rear":"tooltip.galacticlightsabers.staff.front",
                    net.minecraft.network.chat.Component.translatable(active?"tooltip.galacticlightsabers.staff.on":"tooltip.galacticlightsabers.staff.off")
                            .withStyle(active?net.minecraft.ChatFormatting.RED:net.minecraft.ChatFormatting.GRAY)));
        }
        lines.add(net.minecraft.network.chat.Component.translatable("tooltip.galacticlightsabers.staff.controls",
                net.minecraft.network.chat.Component.keybind("key.galacticlightsabers.toggle"))
                .withStyle(net.minecraft.ChatFormatting.GRAY));
    }
    public static void setRearActive(ItemStack stack,boolean active,long gameTime){
        if(!staff(stack)||rearActive(stack)==active)return;
        float start=getRearProgress(stack,gameTime,0);
        stack.getOrCreateTag().putFloat(REAR_START,start);
        stack.getOrCreateTag().putBoolean(REAR_ACTIVE,active);
        stack.getOrCreateTag().putLong(REAR_TOGGLED,gameTime);
    }
    public static float getRearProgress(ItemStack stack,long gameTime,float partial){
        if(!staff(stack)||!stack.hasTag())return 0;
        var tag=stack.getTag();boolean active=rearActive(stack);
        if(!tag.contains(REAR_TOGGLED))return active?1:0;
        float start=tag.getFloat(REAR_START);
        float passed=Math.max(0,gameTime-tag.getLong(REAR_TOGGLED)+partial)/ANIMATION_TICKS;
        return net.minecraft.util.Mth.clamp(start+(active?passed:-passed),0,1);
    }

    public static void setActive(ItemStack stack, boolean active, long gameTime) {
        if(frontActive(stack)==active)return;
        float start = getBladeProgress(stack, gameTime, 0);
        stack.getOrCreateTag().putFloat(START_TAG, start);
        stack.getOrCreateTag().putBoolean(ACTIVE_TAG, active);
        stack.getOrCreateTag().putLong(TOGGLED_TAG, gameTime);
    }

    /** 0 = only the hilt, 1 = blade fully extended. */
    public static float getBladeProgress(ItemStack stack, long gameTime, float partialTick) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TOGGLED_TAG)) return frontActive(stack) ? 1.0F : 0.0F;
        boolean active = frontActive(stack);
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
        if (!entity.level().isClientSide && !(entity instanceof Player)
                && !(entity instanceof com.igorsusq.galacticlightsabers.entity.FactionCombatant)
                && isActive(stack) && !entity.swinging
                && SWING_SOUNDS.allow(entity, entity.level().getGameTime())) {
            play(entity, sounds().swing().get(), 0.368F);
        }
        return false;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {

        return super.hurtEnemy(stack, target, attacker);
    }

    private static void play(LivingEntity source, SoundEvent sound, float volume) {
        source.level().playSound(null, source.getX(), source.getY(), source.getZ(),
                sound, SoundSource.PLAYERS, volume, 0.95F + source.getRandom().nextFloat() * 0.1F);
    }
}

