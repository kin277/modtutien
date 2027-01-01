package com.example.examplemod.events;

import com.example.examplemod.common.network.TutienNetwork;
import com.example.examplemod.core.CultivationState;
import com.example.examplemod.core.TutienRealm;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Heavenly Tribulation (thiên kiếp) manager - server-side.
 *
 * <p>When a player breaks through into a realm at or above {@link #TRIBULATION_THRESHOLD},
 * a tribulation begins: a countdown, repeated lightning strikes that damage the player,
 * and a final validation. If the player survives the full duration, the breakthrough
 * is granted; if they fall, the breakthrough fails and realm progress is rolled back.
 *
 * <p>Design notes:
 * <ul>
 *   <li>One active tribulation per player; a new request replaces any in-flight one.</li>
 *   <li>Strike damage scales with the target realm tier.</li>
 *   <li>Strike positions are clamped to the world height so lightning cannot strike
 *       below bedrock or above build limit.</li>
 * </ul>
 */
public final class TribulationManager {

    /** Realms at this tier (and above) require a tribulation to break through. */
    public static final int TRIBULATION_THRESHOLD = 13;

    /** Total ticks the tribulation lasts (~10 seconds at 20 tps). */
    private static final int DURATION_TICKS = 200;
    /** Ticks between lightning strikes. */
    private static final int STRIKE_INTERVAL = 16;
    /** Damage per strike, scaled by realm tier. */
    private static final double BASE_STRIKE_DAMAGE = 6.0;

    private static final Map<UUID, Active> ACTIVE = new HashMap<>();

    private TribulationManager() {
    }

    private record Active(ServerPlayer player, CultivationState state, TutienRealm target,
                          int ticksLeft, int strikesLeft, boolean succeeded) {
        Active withTicks(int t) {
            return new Active(player, state, target, t, strikesLeft, succeeded);
        }

        Active withStrikes(int s) {
            return new Active(player, state, target, ticksLeft, s, succeeded);
        }

        Active succeeded() {
            return new Active(player, state, target, ticksLeft, strikesLeft, true);
        }
    }

    /** Begin a tribulation for a player, replacing any in-flight one. */
    public static void begin(ServerPlayer player, CultivationState state, TutienRealm target) {
        ACTIVE.put(player.getUUID(), new Active(player, state, target, DURATION_TICKS, DURATION_TICKS / STRIKE_INTERVAL, false));
        player.sendSystemMessage(Component.literal(
                "[Tu Tiên] Thiên kiếp giáng xuống! Vượt lên " + target.displayNameVN + " cần vượt qua kiếp nạn."));
        TutienNetwork.broadcastTribulation(player, Component.literal(
                "[Thiên Kiếp] Thiên kiếp đang giáng xuống " + player.getDisplayName().getString()), target.tier());
        // Dark aura VFX announces the tribulation to tracking clients
        TutienNetwork.broadcastVfx(player, com.example.examplemod.core.TutienVfx.TRIBULATION);
    }

    /** Advance one tick for all active tribulations. Called from the server tick loop. */
    public static void tick() {
        ACTIVE.forEach((uuid, active) -> {
            if (active.succeeded()) {
                return;
            }
            if (active.player().isRemoved() || active.player().level().isClientSide()) {
                ACTIVE.remove(uuid);
                return;
            }

            Active next = active.withTicks(active.ticksLeft() - 1);

            if (next.ticksLeft() % STRIKE_INTERVAL == 0 && next.strikesLeft() > 0) {
                next = next.withStrikes(next.strikesLeft() - 1);
                strike(next);
            }

            if (next.ticksLeft() <= 0) {
                // Survived the full duration: grant the breakthrough
                grantBreakthrough(next);
                ACTIVE.remove(uuid);
            } else {
                ACTIVE.put(uuid, next);
            }
        });
    }

    private static void strike(Active active) {
        ServerPlayer player = active.player();
        ServerLevel level = player.serverLevel();
        Vec3 pos = player.getPosition();

        // Strike near the player, clamped to safe world heights
        double x = pos.x() + (level.getRandom().nextDouble() - 0.5) * 4.0;
        double z = pos.z() + (level.getRandom().nextDouble() - 0.5) * 4.0;
        double y = Math.max(level.getMinBuildHeight() + 2, Math.min(level.getMaxBuildHeight() - 4, pos.y() + 30));

        // Spawn a visual lightning bolt (visual-only so we control the scaled damage ourselves)
        LightningBolt bolt = new LightningBolt(net.minecraft.world.entity.EntityType.LIGHTNING_BOLT, level);
        bolt.setPos(x, y, z);
        bolt.setVisualOnly(true);
        level.addFreshEntity(bolt);

        // Damage the player if they are within the strike's blast radius
        double distSq = bolt.getPos().distanceToSqr(player.getPosition());
        double radius = 5.0;
        if (distSq < radius * radius) {
            double damage = BASE_STRIKE_DAMAGE * active.target().powerMultiplier() / 10.0;
            player.hurt(level.damageSources().lightningBolt(), (float) damage);
            player.sendSystemMessage(Component.literal(
                    "[Thiên Kiếp] Bị thiên lôi giật, tổn thương " + (int) damage));
        }

        TutienNetwork.broadcastTribulation(player, Component.literal(
                "[Thiên Kiếp] Thiên lôi giáng xuống!"), active.target().tier());
    }

    private static void grantBreakthrough(Active active) {
        ServerPlayer player = active.player();
        CultivationState state = active.state();
        TutienRealm target = active.target();

        state.setRealmTier(target.tier());
        state.setRealmProgress(0.0);
        if (state.recordAscensionIfNewGroup(target.tier())) {
            player.sendSystemMessage(Component.literal("[Tu Tiên] Phi thăng! Bước vào nhóm cảnh giới mới: " + target.group().label()));
        }
        state.addKarma(5.0);
        player.sendSystemMessage(Component.literal(
                "[Tu Tiên] Vượt qua thiên kiếp! Cập nhập cảnh giới: " + target.displayNameVN));
        TutienNetwork.broadcastTribulation(player, Component.literal(
                "[" + TutienRealm.LAST.name() + "] " + player.getDisplayName().getString() + " vượt kiếp thành công, lên " + target.displayNameVN), target.tier());
        // Golden burst VFX for the successful breakthrough
        TutienNetwork.broadcastVfx(player, com.example.examplemod.core.TutienVfx.BREAKTHROUGH);

        com.example.examplemod.core.TutienRealmManager.INSTANCE.persist(player.level(), player.getUUID());
        TutienNetwork.syncTo(player);
    }

    /** Called when a player in an active tribulation dies: the breakthrough fails. */
    public static void onPlayerDeath(Player player) {
        Active active = ACTIVE.get(player.getUUID());
        if (active != null) {
            ACTIVE.remove(player.getUUID());
            if (active.player() instanceof ServerPlayer serverPlayer) {
                serverPlayer.sendSystemMessage(Component.literal(
                        "[Tu Tiên] Vượt kiếp thất bại, đạo tâm bị tàn tổn. Tiến độ tu vi bị hoàn trả một phần."));
                // Roll back: drop back one tier and refund partial progress
                CultivationState state = active.state();
                if (state.getRealmTier() > 1) {
                    state.setRealmTier(state.getRealmTier() - 1);
                }
                state.addKarma(-10.0);
                TutienNetwork.syncTo(serverPlayer);
            }
        }
    }

    public static boolean isActive(Player player) {
        return ACTIVE.containsKey(player.getUUID());
    }

    public static int activeCount() {
        return ACTIVE.size();
    }

    /** Clear all state (world unload / test teardown). */
    public static void clear() {
        ACTIVE.clear();
    }
}
