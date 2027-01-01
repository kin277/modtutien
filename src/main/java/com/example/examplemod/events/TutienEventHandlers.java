package com.example.examplemod.events;

import com.example.examplemod.common.network.TutienNetwork;
import com.example.examplemod.core.CultivationState;
import com.example.examplemod.core.TutienRealmManager;
import com.example.examplemod.commands.TutienCommands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;

/**
 * Central Forge event subscriptions for the TuTien mod.
 *
 * <p>Handles:
 * <ul>
 *   <li>Server ticks - tribulation progression + passive cultivation.</li>
 *   <li>Player ticks - per-player cultivation accumulation (crouch = meditation).</li>
 *   <li>Player lifecycle - login/respawn sync, logout persistence.</li>
 *   <li>Living events - death (tribulation failure), fall (realm-based fall reduction),
 *       hurt (realm-based damage reduction).</li>
 *   <li>Command registration.</li>
 * </ul>
 */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = com.example.examplemod.Tutien.MODID, bus = net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus.FORGE)
public final class TutienEventHandlers {

    private TutienEventHandlers() {
    }

    // ---- Ticks ----

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent.Post event) {
        // Progress all active heavenly tribulations
        TribulationManager.tick();
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        Player player = event.getPlayer();
        if (player.level().isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        CultivationState state = TutienRealmManager.INSTANCE.get(serverPlayer.getUUID());

        // Meditation: crouching players cultivate actively; everyone cultivates passively
        // at a reduced rate. Progress accumulates into realm progress.
        boolean meditating = serverPlayer.isCrouching();
        double rate = meditating ? 1.0 : 0.15;
        if (state.isAtTop()) {
            // Top realm: only enlightenment grows
            state.setEnlightenment(state.getEnlightenment() + 0.001 * rate);
        } else {
            double gained = state.effectiveCultivationRate() * state.effectivePower() * rate;
            state.addProgress(gained * 0.5);
        }

        // Sync derived attributes from the cultivation state (server-side source of truth)
        syncAttributes(serverPlayer, state);

        // Sync to client at a throttled rate to avoid packet spam (every ~20 ticks)
        if (serverPlayer.tickCount % 20 == 0) {
            TutienNetwork.syncTo(serverPlayer);
        }
    }

    /** Push cultivation-derived values into the player's vanilla attribute instance. */
    private static void syncAttributes(ServerPlayer player, CultivationState state) {
        var instance = player.getAttributes().getInstance(com.example.examplemod.common.TutienRegistrar.QI_POWER.get());
        if (instance != null) {
            instance.setBaseValue(state.effectivePower());
        }
        var speed = player.getAttributes().getInstance(com.example.examplemod.common.TutienRegistrar.CULTIVATION_SPEED.get());
        if (speed != null) {
            speed.setBaseValue(state.effectiveCultivationRate());
        }
        var suppression = player.getAttributes().getInstance(com.example.examplemod.common.TutienRegistrar.REALM_SUPPRESSION.get());
        if (suppression != null) {
            suppression.setBaseValue(state.isMortal() ? 0.0 : state.currentRealm().suppression());
        }
    }

    // ---- Player lifecycle ----

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            TutienEvents.onPlayerLogin(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        TutienEvents.onPlayerLogout(event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            TutienEvents.onPlayerRespawn(serverPlayer);
        }
    }

    // ---- Living events ----

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player) {
            TribulationManager.onPlayerDeath(player);
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof Player player && player.level() instanceof net.minecraft.server.level.ServerLevel) {
            CultivationState state = TutienRealmManager.INSTANCE.get(player.getUUID());
            if (!state.isMortal()) {
                // Realm-based damage reduction (higher realms take less) plus the body's
                // passive defense bonus, capped together at 80%.
                double realmReduction = 0.02 * state.getRealmTier();
                double bodyReduction = state.bodyDefenseReduction();
                double reduction = Math.min(0.8, realmReduction + bodyReduction);
                event.setAmount((float) (event.getAmount() * (1.0 - reduction)));
            }
        }
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide()) {
            CultivationState state = TutienRealmManager.INSTANCE.get(player.getUUID());
            if (!state.isMortal()) {
                // Higher realms: fall damage reduced; top realms ignore falls entirely
                double reduction = Math.min(1.0, 0.03 * state.getRealmTier());
                event.setDistance(event.getDistance() * (1.0 - reduction));
            }
        }
    }

    // ---- Cultivation item use ----

    @SubscribeEvent
    public static void onItemUseStop(net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Stop event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide()
                && player instanceof ServerPlayer serverPlayer) {
            var stack = event.getItem();
            if (!com.example.examplemod.TutienItems.isCultivationItem(stack)) {
                return;
            }
            // Consume the cultivation item and apply its effect
            event.setCanceled(true);
            player.getInventory().removeItem(stack);
            applyCultivationItem(serverPlayer, stack.getItem());
        }
    }

    private static void applyCultivationItem(ServerPlayer player, net.minecraft.world.item.Item item) {
        CultivationState state = TutienRealmManager.INSTANCE.get(player.getUUID());
        if (item == com.example.examplemod.TutienItems.breakthroughPill()) {
            double amount = state.isAtTop() ? 0 : Math.max(1.0, state.progressRequiredForNext() * 0.25);
            state.addProgress(amount);
            TutienNetwork.sendVfx(player, com.example.examplemod.core.TutienVfx.BREAKTHROUGH);
            player.sendSystemMessage(Component.literal("[Tu Tiên] Đã dùng đột cảnh đan: tăng " + (int) amount + " tiến độ tu vi."));
        } else if (item == com.example.examplemod.TutienItems.enlightenmentStone()) {
            state.setEnlightenment(state.getEnlightenment() + 0.05);
            TutienNetwork.sendVfx(player, com.example.examplemod.core.TutienVfx.ENLIGHTENMENT);
            player.sendSystemMessage(Component.literal("[Tu Tiên] Minh họa thạch: minh họa tăng 5%."));
        } else if (item == com.example.examplemod.TutienItems.qiPill()) {
            state.setQi(state.getQi() + 50);
            TutienNetwork.sendVfx(player, com.example.examplemod.core.TutienVfx.QI_AURA);
            player.sendSystemMessage(Component.literal("[Tu Tiên] Khí đan: khí lực +50."));
        } else if (item == com.example.examplemod.TutienItems.realmSealOrb()) {
            // Seal orb: stores current progress as a tangible "seal"; here it grants a small progress boost
            if (!state.isAtTop()) {
                state.addProgress(Math.max(1.0, state.progressRequiredForNext() * 0.05));
                TutienNetwork.sendVfx(player, com.example.examplemod.core.TutienVfx.BODY_GLOW);
                player.sendSystemMessage(Component.literal("[Tu Tiên] Linh châu: cốt linh bị hấp thu, tiến độ tăng."));
            } else {
                player.sendSystemMessage(Component.literal("[Tu Tiên] Linh châu vô dụng ở cảnh giới tối cao."));
            }
        }
        TutienRealmManager.INSTANCE.persist(player.level(), player.getUUID());
        TutienNetwork.syncTo(player);
    }

    // ---- Commands ----

    @SubscribeEvent
    public static void onRegisterCommands(net.minecraftforge.event.RegisterCommandsEvent event) {
        TutienCommands.register(event.getDispatcher(), event.getBuildContext());
    }
}
