package com.example.examplemod.common.network;

import com.example.examplemod.core.TutienVfx;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.protocol.PacketFlow;
import net.minecraftforge.network.SimpleChannel;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Server -> client: request the client to spawn a visual effect (VFX) burst.
 *
 * <p>Carries the target entity id (for positioning / tracking) and the effect type.
 * The position is also sent explicitly so the client can spawn the burst even if the
 * entity has not yet been loaded/tracked on the client side. The client drains its
 * queue of pending requests each tick and spawns the particles.
 */
public record VfxRequestPacket(int entityId, double x, double y, double z, TutienVfx vfx)
        implements TutienPacket {

    public VfxRequestPacket(FriendlyByteBuf buf) {
        this(buf.readInt(), buf.readDouble(), buf.readDouble(), buf.readDouble(),
                TutienVfx.from(buf.readInt()));
    }

    public static void register(SimpleChannel channel) {
        channel.messageBuilder(VfxRequestPacket.class, TutienNetwork.nextIndex()).direction(PacketFlow.SERVER_TO_CLIENT)
                .encoder(VfxRequestPacket::encode)
                .decoder(VfxRequestPacket::new)
                .consumerMainThread(VfxRequestPacket::handle)
                .add();
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(entityId);
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
        buf.writeInt(vfx.ordinal());
    }

    // ---- Client-side pending queue ----

    private static final Deque<VfxRequestPacket> PENDING = new ArrayDeque<>();

    public static void handle(VfxRequestPacket msg, CustomPayloadEvent.Context context) {
        if (context.isClientSide()) {
            synchronized (PENDING) {
                PENDING.add(msg);
            }
        }
    }

    /** Drain all pending VFX requests (call once per client tick). */
    public static java.util.List<VfxRequestPacket> drainPending() {
        synchronized (PENDING) {
            if (PENDING.isEmpty()) {
                return java.util.List.of();
            }
            java.util.List<VfxRequestPacket> out = new java.util.ArrayList<>(PENDING);
            PENDING.clear();
            return out;
        }
    }
}
