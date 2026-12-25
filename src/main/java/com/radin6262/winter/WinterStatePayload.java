package com.radin6262.winter;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Sent from the server to tell clients if the forever winter is on.
 * Clients use this to turn the snow fog on and off.
 */
public record WinterStatePayload(boolean enabled) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<WinterStatePayload> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(RadinsForeverWinter.MODID, "winter_state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WinterStatePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, WinterStatePayload::enabled,
            WinterStatePayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
