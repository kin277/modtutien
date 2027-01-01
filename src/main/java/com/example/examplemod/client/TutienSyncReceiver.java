package com.example.examplemod.client;

import com.example.examplemod.Tutien;
import com.example.examplemod.common.network.SyncCultivationPacket;
import com.example.examplemod.common.network.TribulationResultPacket;
import com.example.examplemod.core.CultivationState;
import com.example.examplemod.core.TutienRealmManager;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client-only receiver for server-pushed packets.
 *
 * <p>Packet handlers live in common code and must not reference client classes
 * (they would break dedicated-server class loading), so they stash received data
 * in common holders. This client-side ticker flushes those holders: it applies
 * authoritative cultivation syncs to the local shadow cache, and adds floating
 * tribulation warnings near the stricken entity.
 */
@Mod.EventBusSubscriber(modid = Tutien.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TutienSyncReceiver {

    private TutienSyncReceiver() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        CultivationState sync = SyncCultivationPacket.lastSync();
        if (sync != null) {
            var player = Minecraft.getInstance().player;
            if (player != null) {
                TutienRealmManager.INSTANCE.put(player.getUUID(), sync);
            }
            SyncCultivationPacket.clearSync();
        }

        TribulationResultPacket tribulation = TribulationResultPacket.lastReceived();
        if (tribulation != null) {
            Entity entity = Minecraft.getInstance().level.getEntity(tribulation.entityId());
            TutienHud.addTribulationMessage(Component.literal(tribulation.message()), entity);
            TribulationResultPacket.clearReceived();
        }
    }
}
