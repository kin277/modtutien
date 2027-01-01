package com.example.examplemod.common.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;

/**
 * Common interface for TuTien mod packets. Each packet defines its own encoder/decoder
 * registration and a static {@code handle(MSG, Context)} method used as the
 * {@code consumerMainThread} consumer (a {@code BiConsumer<MSG, CustomPayloadEvent.Context>}).
 */
public interface TutienPacket {

    void encode(FriendlyByteBuf buf);
}
