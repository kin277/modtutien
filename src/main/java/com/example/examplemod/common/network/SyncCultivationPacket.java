package com.example.examplemod.common.network;

import com.example.examplemod.core.CultivationState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.protocol.PacketFlow;
import net.minecraftforge.network.SimpleChannel;

/** Server -> client: full authoritative cultivation state sync. */
public record SyncCultivationPacket(CultivationState state) implements TutienPacket {

    public SyncCultivationPacket(FriendlyByteBuf buf) {
        this(TutienNetwork.decodeState(buf));
    }

    public static void register(SimpleChannel channel) {
        channel.messageBuilder(SyncCultivationPacket.class, TutienNetwork.nextIndex()).direction(PacketFlow.SERVER_TO_CLIENT)
                .encoder(SyncCultivationPacket::encode)
                .decoder(SyncCultivationPacket::new)
                .consumerMainThread(SyncCultivationPacket::handle)
                .add();
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        TutienNetwork.encodeState(state, buf);
    }

    /** Last sync received on the client (for the client-side shadow state). */
    private static volatile CultivationState lastSync;

    public static void handle(SyncCultivationPacket msg, CustomPayloadEvent.Context context) {
        // Client side only: stash the authoritative state in a common holder
        // (a client-only ticker applies it; keeps common free of client classes)
        if (context.isClientSide()) {
            lastSync = msg.state;
        }
    }

    /** Read the last authoritative sync received on the client, or null. */
    public static CultivationState lastSync() {
        return lastSync;
    }

    public static void clearSync() {
        lastSync = null;
    }
}
