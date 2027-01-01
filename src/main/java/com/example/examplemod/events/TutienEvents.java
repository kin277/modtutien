package com.example.examplemod.events;

import com.example.examplemod.Tutien;
import com.example.examplemod.common.network.TutienNetwork;
import com.example.examplemod.core.CultivationState;
import com.example.examplemod.core.TutienRealm;
import com.example.examplemod.core.TutienRealmManager;
import com.mojang.logging.LogUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;

/**
 * Core cultivation event handlers: breakthrough attempts, cultivation gains,
 * and lifecycle syncs. Server-authoritative; the client only renders what the
 * server pushes.
 */
public final class TutienEvents {

    private static final Logger LOGGER = LogUtils.getLogger();

    private TutienEvents() {
    }

    /**
     * Attempt a realm breakthrough for a player.
     *
     * <p>Rules:
     * <ul>
     *   <li>Mortal players (tier 0) advance to tier 1 instantly (no tribulation).</li>
     *   <li>Players must have at least 80% of the required progress.</li>
     *   <li>Breakthroughs into tier &gt;= 13 (Hóa Thần) trigger a Heavenly Tribulation
     *       (thiên kiếp) - see {@link TribulationManager}.</li>
     *   <li>Without sufficient progress the attempt fails with a message and small karma cost.</li>
     * </ul>
     */
    public static void tryBreakthrough(ServerPlayer player, CultivationState state) {
        if (state.isAtTop()) {
            player.sendSystemMessage(Component.literal("[Tu Tiên] Đã đạt cảnh giới tối cao, không thể vượt cảnh nữa."));
            return;
        }

        int required = state.progressRequiredForNext();
        if (state.rawProgress() < required * 0.8) {
            state.addKarma(-2.0);
            player.sendSystemMessage(Component.literal(
                    "[Tu Tiên] Tu vi chưa đủ (" + (int) (state.rawProgress()) + "/" + required
                            + "), vượt cảnh thất bại, tiêu hao một chút khí vận."));
            TutienNetwork.syncTo(player);
            return;
        }

        int targetTier = state.getRealmTier() + 1;
        TutienRealm target = TutienRealm.byTier(targetTier).orElse(TutienRealm.LAST);

        // Tribulation-gated breakthroughs for the upper realms
        if (targetTier >= TribulationManager.TRIBULATION_THRESHOLD) {
            TribulationManager.begin(player, state, target);
            return;
        }

        // Direct breakthrough (lower realms)
        state.setRealmTier(targetTier);
        state.setRealmProgress(0.0);
        if (state.recordAscensionIfNewGroup(targetTier)) {
            player.sendSystemMessage(Component.literal("[Tu Tiên] Phi thăng! Bước vào nhóm cảnh giới mới: " + target.group().label()));
        }
        player.sendSystemMessage(Component.literal(
                "[Tu Tiên] Vượt cảnh thành công! Cập nhập cảnh giới: " + target.displayNameVN));
        TutienNetwork.broadcastTribulation(player, Component.literal(
                "[" + Tutien.MODID + "] " + player.getDisplayName().getString() + " vừa vượt lên " + target.displayNameVN), targetTier);
        // Golden burst VFX for the direct (non-tribulation) breakthrough
        TutienNetwork.broadcastVfx(player, com.example.examplemod.core.TutienVfx.BREAKTHROUGH);
        TutienRealmManager.INSTANCE.persist(player.level(), player.getUUID());
        TutienNetwork.syncTo(player);
    }

    /** Called when the server advances cultivation qi; hook for VFX/audio later. */
    public static void onCultivationGain(ServerPlayer player, CultivationState state, double gained) {
        // Small logging for debugging; VFX hooks attach here in later phases.
        if (gained > 0 && Tutien.isInitialized()) {
            LOGGER.debug("[TuTien] {} cultivated {} qi (realm {}, progress {}/{})",
                    player.getDisplayName().getString(), gained, state.getRealmTier(),
                    state.rawProgress(), state.progressRequiredForNext());
        }
    }

    /** Resync a player's state to the client on login. */
    public static void onPlayerLogin(ServerPlayer player) {
        TutienRealmManager.INSTANCE.syncFromSaved(player.level(), player.getUUID());
        TutienNetwork.syncTo(player);
    }

    /** Resync on respawn so the client HUD is never stale. */
    public static void onPlayerRespawn(ServerPlayer player) {
        TutienNetwork.syncTo(player);
    }

    /** Persist + clear on logout. */
    public static void onPlayerLogout(Player player) {
        if (player.level() instanceof Level level && !level.isClientSide()) {
            TutienRealmManager.INSTANCE.persist(level, player.getUUID());
            TutienRealmManager.INSTANCE.onPlayerLogout(player.getUUID());
        }
    }
}
