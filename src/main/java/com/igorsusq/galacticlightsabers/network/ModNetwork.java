package com.igorsusq.galacticlightsabers.network;

import com.igorsusq.galacticlightsabers.GalacticLightsabers;
import com.igorsusq.galacticlightsabers.item.LightsaberItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.simple.SimpleChannel;
import java.util.function.Supplier;

public final class ModNetwork {
    private static final String PROTOCOL = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(GalacticLightsabers.MOD_ID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void register() {
        CHANNEL.messageBuilder(ToggleLightsaberPacket.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ToggleLightsaberPacket::encode)
                .decoder(ToggleLightsaberPacket::decode)
                .consumerMainThread(ToggleLightsaberPacket::handle)
                .add();
    }

    public static void sendToggle() { CHANNEL.sendToServer(new ToggleLightsaberPacket()); }

    public static class ToggleLightsaberPacket {
        public ToggleLightsaberPacket() {}
        static void encode(ToggleLightsaberPacket packet, FriendlyByteBuf buffer) {}
        static ToggleLightsaberPacket decode(FriendlyByteBuf buffer) { return new ToggleLightsaberPacket(); }
        static void handle(ToggleLightsaberPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            ServerPlayer player = context.getSender();
            if (player == null || !player.isAlive() || player.isSpectator()) return;
            ItemStack stack = player.getMainHandItem();
            if (!(stack.getItem() instanceof LightsaberItem saber)) return;
            boolean active = !LightsaberItem.isActive(stack);
            if (!active && com.igorsusq.galacticlightsabers.combat.SaberGuard.raised(player))
                player.stopUsingItem();
            LightsaberItem.setActive(stack, active, player.level().getGameTime());
            player.level().playSound(null, player.blockPosition(),
                    active ? saber.sounds().ignite().get() : saber.sounds().retract().get(),
                    net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.0F);
            player.getInventory().setChanged();

        }
    }
    private ModNetwork() {}
}
