package com.example.examplemod.common.network;

import com.example.examplemod.Tutien;
import com.example.examplemod.core.CultivationState;
import com.example.examplemod.core.TutienRealmManager;
import com.example.examplemod.core.TutienVfx;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Networking for the TuTien mod.
 *
 * <p>All cultivation state mutations happen server-side; the client receives authoritative
 * state syncs ({@link SyncCultivationPacket}) and requests breakthroughs
 * ({@link BreakthroughRequestPacket}).
 */
public final class TutienNetwork {

    public static final SimpleChannel CHANNEL = ChannelBuilder
            .named(ResourceLocation.fromNamespaceAndPath(Tutien.MODID, "main"))
            .simpleChannel();

    private TutienNetwork() {
    }

    public static void register() {
        registerMessages();
    }

    private static void registerMessages() {
        SyncCultivationPacket.register(CHANNEL);
        BreakthroughRequestPacket.register(CHANNEL);
        TribulationResultPacket.register(CHANNEL);
        RealmInfoPacket.register(CHANNEL);
        CultivateRequestPacket.register(CHANNEL);
        VfxRequestPacket.register(CHANNEL);
    }

    public static void send(Packet<?> packet, PacketDistributor.PacketTarget target) {
        target.send(packet);
    }

    /** Send the current authoritative cultivation state to a player. */
    public static void syncTo(ServerPlayer player) {
        CultivationState state = TutienRealmManager.INSTANCE.get(player.getUUID());
        CHANNEL.send(new SyncCultivationPacket(state), PacketDistributor.PLAYER.with(player));
    }

    /** Send a cultivation state update to a specific player. */
    public static void sendState(ServerPlayer player, CultivationState state) {
        CHANNEL.send(new SyncCultivationPacket(state), PacketDistributor.PLAYER.with(player));
    }

    /** Broadcast a tribulation result to everyone within tracking range of the target. */
    public static void broadcastTribulation(Player target, Component message, int tier) {
        CHANNEL.send(new TribulationResultPacket(message.getString(), tier, target.getId()),
                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(target));
    }

    /**
     * Broadcast a visual-effect (VFX) burst to everyone tracking the target entity.
     * The client spawns the particles at the target's position.
     */
    public static void broadcastVfx(Player target, TutienVfx vfx) {
        CHANNEL.send(new VfxRequestPacket(target.getId(), target.getX(), target.getY(), target.getZ(), vfx),
                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(target));
    }

    /** Send a visual-effect (VFX) burst to a single player, anchored at the player's position. */
    public static void sendVfx(Player target, TutienVfx vfx) {
        CHANNEL.send(new VfxRequestPacket(target.getId(), target.getX(), target.getY(), target.getZ(), vfx),
                PacketDistributor.PLAYER.with(target));
    }

    // ---- Base packet helpers ----

    static void encodeState(CultivationState state, FriendlyByteBuf buf) {
        buf.writeInt(state.getRealmTier());
        buf.writeDouble(state.getRealmProgress());
        buf.writeDouble(state.getQi());
        buf.writeDouble(state.getCultivationRate());
        buf.writeDouble(state.getEnlightenment());
        buf.writeDouble(state.getKarma());
        buf.writeInt(state.getAscensions());
        buf.writeUtf(state.getBodyType());
        buf.writeDouble(state.getBodyProgress());
    }

    static CultivationState decodeState(FriendlyByteBuf buf) {
        CultivationState state = CultivationState.create();
        state.setRealmTier(buf.readInt());
        state.setRealmProgress(buf.readDouble());
        state.setQi(buf.readDouble());
        state.setCultivationRate(buf.readDouble());
        state.setEnlightenment(buf.readDouble());
        state.addKarma(buf.readDouble());
        state.setAscensions(buf.readInt());
        state.setBodyType(buf.readUtf());
        state.addBodyProgress(buf.readDouble());
        return state;
    }

    /** Push motion to the client so server-driven movement (flight/tribulation blasts) syncs. */
    public static void syncMotion(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.connection.send(new ClientboundSetEntityMotionPacket(player));
        }
    }

    private static int nextIndex = 0;

    public static int nextIndex() {
        return nextIndex++;
    }
}
