package com.example.examplemod.common.network;

import com.example.examplemod.core.CultivationState;
import com.example.examplemod.core.TutienRealmManager;
import com.example.examplemod.events.TutienEvents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.protocol.PacketFlow;
import net.minecraftforge.network.SimpleChannel;

/**
 * Client -> server: the player requests a realm breakthrough (trúc cảnh).
 * The server validates progress, and if sufficient, attempts the breakthrough which may
 * trigger a Heavenly Tribulation (thiên kiếp) for higher realms.
 */
public record BreakthroughRequestPacket() implements TutienPacket {

    public BreakthroughRequestPacket(FriendlyByteBuf buf) {
    }

    public static void register(SimpleChannel channel) {
        channel.messageBuilder(BreakthroughRequestPacket.class, TutienNetwork.nextIndex()).direction(PacketFlow.CLIENT_TO_SERVER)
                .encoder(BreakthroughRequestPacket::encode)
                .decoder(BreakthroughRequestPacket::new)
                .consumerMainThread(BreakthroughRequestPacket::handle)
                .add();
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        // no payload
    }

    public static void handle(BreakthroughRequestPacket msg, CustomPayloadEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player == null) {
            return;
        }
        CultivationState state = TutienRealmManager.INSTANCE.get(player.getUUID());
        TutienEvents.tryBreakthrough(player, state);
    }
}
