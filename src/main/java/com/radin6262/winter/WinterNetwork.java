package com.radin6262.winter;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Sends the winter on/off state to clients. The client mod uses it for fog.
 * The payload is optional, so clients that do not have this mod can still join.
 */
@EventBusSubscriber(modid = RadinsForeverWinter.MODID)
public final class WinterNetwork {
    private WinterNetwork() {
    }

    // Called on the mod event bus.
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(
                WinterStatePayload.TYPE,
                WinterStatePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> WinterFog.setEnabled(payload.enabled())));
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sendToPlayer(player, WinterSavedData.get(player.server).isEnabled());
        }
    }

    public static void sendToAll(MinecraftServer server) {
        boolean enabled = WinterSavedData.get(server).isEnabled();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sendToPlayer(player, enabled);
        }
    }

    private static void sendToPlayer(ServerPlayer player, boolean enabled) {
        // Only send to clients that have this mod. Sending on a channel the client
        // did not open throws an error and can stop the player from joining.
        if (!player.connection.hasChannel(WinterStatePayload.TYPE)) {
            return;
        }
        PacketDistributor.sendToPlayer(player, new WinterStatePayload(enabled));
    }
}
