package com.example.examplemod.common.network;

import com.example.examplemod.core.TutienRealm;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.protocol.PacketFlow;
import net.minecraftforge.network.SimpleChannel;

/**
 * Server -> client: info about one realm, used by the realm lookup (tra cứu cảnh giới) UI.
 *
 * <p>The handler stores the last received info in a static holder; the client-only
 * {@code TutienRealmLookupScreen} reads it. Keeping the holder here (common) avoids a
 * common-to-client class reference that would break dedicated-server class loading.
 */
public record RealmInfoPacket(int tier, String name, String group, String nextName,
                              double powerMultiplier, double suppression,
                              int progressRequired, boolean unlocked) implements TutienPacket {

    /** Last realm info received on the client (for the lookup screen). */
    private static volatile RealmInfoPacket lastReceived;

    public RealmInfoPacket(FriendlyByteBuf buf) {
        this(buf.readInt(), buf.readUtf(), buf.readUtf(), buf.readUtf(),
                buf.readDouble(), buf.readDouble(), buf.readInt(), buf.readBoolean());
    }

    public static void register(SimpleChannel channel) {
        channel.messageBuilder(RealmInfoPacket.class, TutienNetwork.nextIndex()).direction(PacketFlow.SERVER_TO_CLIENT)
                .encoder(RealmInfoPacket::encode)
                .decoder(RealmInfoPacket::new)
                .consumerMainThread(RealmInfoPacket::handle)
                .add();
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(tier);
        buf.writeUtf(name);
        buf.writeUtf(group);
        buf.writeUtf(nextName);
        buf.writeDouble(powerMultiplier);
        buf.writeDouble(suppression);
        buf.writeInt(progressRequired);
        buf.writeBoolean(unlocked);
    }

    public static void handle(RealmInfoPacket msg, CustomPayloadEvent.Context context) {
        if (context.isClientSide()) {
            lastReceived = msg;
        }
    }

    /** Read the last realm info received on the client, or null. */
    public static RealmInfoPacket lastReceived() {
        return lastReceived;
    }

    public TutienRealm toRealm() {
        return TutienRealm.byTier(tier).orElse(TutienRealm.FIRST);
    }
}
