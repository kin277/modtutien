package com.example.examplemod.common.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.protocol.PacketFlow;
import net.minecraftforge.network.SimpleChannel;

/**
 * Server -> client (broadcast): a Heavenly Tribulation (thiên kiếp) result.
 * Tells tracking clients that a tribulation is occurring and its outcome.
 */
public record TribulationResultPacket(String message, int realmTier, int entityId) implements TutienPacket {

    public TribulationResultPacket(FriendlyByteBuf buf) {
        this(buf.readUtf(), buf.readInt(), buf.readInt());
    }

    public static void register(SimpleChannel channel) {
        channel.messageBuilder(TribulationResultPacket.class, TutienNetwork.nextIndex()).direction(PacketFlow.SERVER_TO_CLIENT)
                .encoder(TribulationResultPacket::encode)
                .decoder(TribulationResultPacket::new)
                .consumerMainThread(TribulationResultPacket::handle)
                .add();
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(message);
        buf.writeInt(realmTier);
        buf.writeInt(entityId);
    }

    /** Last tribulation result received on the client (applied by a client-only ticker). */
    private static volatile TribulationResultPacket lastReceived;

    public static void handle(TribulationResultPacket msg, CustomPayloadEvent.Context context) {
        // Client-side visual: stash the result in a common holder; a client-only
        // ticker resolves the entity and adds the floating warning text.
        if (context.isClientSide()) {
            lastReceived = msg;
        }
    }

    /** Read the last tribulation result received on the client, or null. */
    public static TribulationResultPacket lastReceived() {
        return lastReceived;
    }

    public static void clearReceived() {
        lastReceived = null;
    }
}
