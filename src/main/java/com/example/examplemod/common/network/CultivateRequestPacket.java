package com.example.examplemod.common.network;

import com.example.examplemod.core.CultivationState;
import com.example.examplemod.core.TutienRealmManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.protocol.PacketFlow;
import net.minecraftforge.network.SimpleChannel;

/**
 * Client -> server: request the server to advance cultivation (tọa đán / đỉnh cảnh).
 * The server advances state and replies with a fresh sync.
 */
public record CultivateRequestPacket(double amount) implements TutienPacket {

    public CultivateRequestPacket(FriendlyByteBuf buf) {
        this(buf.readDouble());
    }

    public static void register(SimpleChannel channel) {
        channel.messageBuilder(CultivateRequestPacket.class, TutienNetwork.nextIndex()).direction(PacketFlow.CLIENT_TO_SERVER)
                .encoder(CultivateRequestPacket::encode)
                .decoder(CultivateRequestPacket::new)
                .consumerMainThread(CultivateRequestPacket::handle)
                .add();
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeDouble(amount);
    }

    public static void handle(CultivateRequestPacket msg, CustomPayloadEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player == null) {
            return;
        }
        CultivationState state = TutienRealmManager.INSTANCE.get(player.getUUID());
        // Advance cultivation by the requested amount (validated server-side; capped at top realm).
        double gained = state.cultivate(0.0);
        if (!state.isAtTop()) {
            state.addProgress(msg.amount());
            gained += msg.amount();
        }
        TutienNetwork.syncTo(player);
        TutienEvents.onCultivationGain(player, state, gained);
    }
}
