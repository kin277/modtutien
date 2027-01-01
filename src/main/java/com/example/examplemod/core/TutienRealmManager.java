package com.example.examplemod.core;

import com.example.examplemod.Tutien;
import com.mojang.logging.LogUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central manager for {@link CultivationState} instances.
 *
 * <p>Server: state is stored per player in a {@link SavedData} collection (level storage,
 * persisted with the world, chunk-safe). The manager keeps a concurrent in-memory map for
 * fast access, and the SavedData validates/loads on world load.
 *
 * <p>Client: a lightweight in-memory cache is kept so HUD and packet handlers can read
 * the shadow state immediately; the server is authoritative.
 */
@Mod.EventBusSubscriber(modid = Tutien.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TutienRealmManager {

    public static final TutienRealmManager INSTANCE = new TutienRealmManager();
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final String DATA_NAME = ResourceLocation.fromNamespaceAndPath(Tutien.MODID, "realm_states").toString();

    private volatile boolean server;
    private final Map<UUID, CultivationState> states = new ConcurrentHashMap<>();

    private TutienRealmManager() {
    }

    public void setServer(boolean isServer) {
        this.server = isServer;
        if (!isServer) {
            // Client side: keep cache, server pushes authoritative copies
            states.clear();
        }
    }

    public boolean isServer() {
        return server;
    }

    /** Number of realm groups in the progression (6). */
    public int getGroupCount() {
        return com.example.examplemod.core.TutienRealm.Group.values().length;
    }

    /** Get (or create) the state for a player. */
    public CultivationState get(UUID playerId) {
        return states.computeIfAbsent(playerId, id -> CultivationState.create());
    }

    public Optional<CultivationState> getOptional(UUID playerId) {
        return Optional.ofNullable(states.get(playerId));
    }

    /** Put an authoritative (server) or shadow (client) state copy. */
    public void put(UUID playerId, CultivationState state) {
        if (state == null) {
            states.remove(playerId);
        } else {
            states.put(playerId, state.copy());
        }
    }

    public void remove(UUID playerId) {
        states.remove(playerId);
    }

    public Map<UUID, CultivationState> allStates() {
        return states;
    }

    // ---- Persistence ----

    public static class Saved extends SavedData {

        public static final SavedData.Factory<Saved> FACTORY = new SavedData.Factory<>(
                Saved::new,
                Saved::load
        );

        private final Map<UUID, CompoundTag> players = new ConcurrentHashMap<>();

        public Saved() {
        }

        private static Saved load(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
            Saved saved = new Saved();
            CompoundTag playersTag = tag.getCompound("players");
            for (String key : playersTag.getAllKeys()) {
                try {
                    saved.players.put(UUID.fromString(key), playersTag.getCompound(key));
                } catch (IllegalArgumentException ignored) {
                    // skip malformed uuid
                }
            }
            return saved;
        }

        @Override
        public CompoundTag save(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
            CompoundTag playersTag = new CompoundTag();
            players.forEach((uuid, stateTag) -> playersTag.put(uuid.toString(), stateTag));
            tag.put("players", playersTag);
            tag.putInt("version", 1);
            return tag;
        }

        public void put(UUID playerId, CultivationState state) {
            players.put(playerId, state.toTag());
            setDirty();
        }

        public Optional<CompoundTag> get(UUID playerId) {
            return Optional.ofNullable(players.get(playerId));
        }

        public void remove(UUID playerId) {
            players.remove(playerId);
            setDirty();
        }

        public int size() {
            return players.size();
        }

        public void forEach(java.util.function.BiConsumer<UUID, CompoundTag> consumer) {
            players.forEach(consumer);
        }

        @Override
        public boolean isDirty() {
            return true;
        }
    }

    // ---- Level-bound helpers ----

    /** Get the SavedData for a level (client returns empty). */
    public Optional<Saved> savedData(Level level) {
        if (level == null || level.isClientSide()) {
            return Optional.empty();
        }
        try {
            return Optional.of(level.getDataStorage().computeIfAbsent(Saved.FACTORY, DATA_NAME));
        } catch (RuntimeException e) {
            LOGGER.warn("[TuTien] Failed to access realm saved data: {}", e.getMessage());
            return Optional.empty();
        }
    }

    /** Sync in-memory state from saved data for a player (called on login). */
    public void syncFromSaved(Level level, UUID playerId) {
        savedData(level).ifPresent(saved -> saved.get(playerId).ifPresent(tag -> {
            CultivationState state = CultivationState.create();
            state.fromTag(tag);
            put(playerId, state);
        }));
    }

    /** Persist a player's state to the level saved data. */
    public void persist(Level level, UUID playerId) {
        savedData(level).ifPresent(saved -> getOptional(playerId).ifPresent(state -> saved.put(playerId, state)));
    }

    /** Persist all state and clear memory (world save/unload). */
    public void persistAll(Level level) {
        if (level == null || level.isClientSide()) {
            return;
        }
        savedData(level).ifPresent(saved -> {
            states.forEach((id, state) -> saved.put(id, state));
        });
    }

    /** Remove a player's state on logout. */
    public void onPlayerLogout(Level level, UUID playerId) {
        remove(playerId);
        savedData(level).ifPresent(saved -> saved.remove(playerId));
    }

    public void onPlayerLogout(UUID playerId) {
        remove(playerId);
    }

    public void onWorldLoad(Level level) {
        if (level == null || level.isClientSide()) {
            return;
        }
        savedData(level).ifPresent(saved -> {
            saved.forEach((uuid, tag) -> {
                CultivationState state = CultivationState.create();
                state.fromTag(tag);
                put(uuid, state);
            });
        });
    }

    @SubscribeEvent
    public static void onSave(net.minecraftforge.event.level.LevelEvent.Save event) {
        var level = event.getLevel();
        if (level.isClientSide()) {
            return;
        }
        if (level instanceof Level actualLevel) {
            INSTANCE.persistAll(actualLevel);
        }
    }

    @SubscribeEvent
    public static void onUnload(net.minecraftforge.event.level.LevelEvent.Unload event) {
        var level = event.getLevel();
        if (level.isClientSide()) {
            return;
        }
        if (level instanceof Level actualLevel) {
            INSTANCE.persistAll(actualLevel);
        }
        // do not clear in-memory state: other dimensions of the same server may still use it
    }
}
