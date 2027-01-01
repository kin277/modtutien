package com.example.examplemod.client;

import com.example.examplemod.client.particle.BodyGlowParticle;
import com.example.examplemod.client.particle.BreakthroughParticle;
import com.example.examplemod.client.particle.EnlightenmentParticle;
import com.example.examplemod.client.particle.FlightTrailParticle;
import com.example.examplemod.client.particle.QiAuraParticle;
import com.example.examplemod.client.particle.TribulationParticle;
import com.example.examplemod.common.TutienParticles;
import com.example.examplemod.common.network.VfxRequestPacket;
import com.example.examplemod.core.CultivationState;
import com.example.examplemod.core.TutienRealmManager;
import com.example.examplemod.core.TutienVfx;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.event.TickEvent;
import org.slf4j.Logger;

/**
 * Client-only visual effects (VFX) manager for the TuTien mod.
 *
 * <p>Responsibilities:
 * <ul>
 *   <li>Register the six custom particle providers via
 *       {@link RegisterParticleProvidersEvent} (its own dedicated bus).</li>
 *   <li>Drain the {@link VfxRequestPacket} queue each client tick and spawn the
 *       requested bursts (breakthrough, tribulation, body glow, ...).</li>
 *   <li>Run ambient VFX that depend only on local player state: qi motes around a
 *       meditating (crouching) cultivator, a flight light-trail while flying, and
 *       occasional enlightenment sparkles.</li>
 * </ul>
 *
 * <p>Registered from {@code clientSetup} because both the particle-provider bus and
 * the client tick bus require explicit listener registration.
 */
public final class TutienVfxHandler {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** How many ticks between ambient qi/enlightenment particle spawns. */
    private static final int AMBIENT_INTERVAL = 3;

    private TutienVfxHandler() {
    }

    /** Register particle providers and the client tick listener. Call once from client setup. */
    public static void register() {
        RegisterParticleProvidersEvent.BUS.addListener(TutienVfxHandler::onRegisterParticles);
        TickEvent.ClientTickEvent.Post.BUS.addListener(TutienVfxHandler::onClientTick);
        LOGGER.info("[TuTien] VFX handler registered");
    }

    private static void onRegisterParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(TutienParticles.QI_AURA.get(), QiAuraParticle.Provider::new);
        event.registerSpriteSet(TutienParticles.BREAKTHROUGH.get(), BreakthroughParticle.Provider::new);
        event.registerSpriteSet(TutienParticles.BODY_GLOW.get(), BodyGlowParticle.Provider::new);
        event.registerSpriteSet(TutienParticles.FLIGHT_TRAIL.get(), FlightTrailParticle.Provider::new);
        event.registerSpriteSet(TutienParticles.TRIBULATION.get(), TribulationParticle.Provider::new);
        event.registerSpriteSet(TutienParticles.ENLIGHTENMENT.get(), EnlightenmentParticle.Provider::new);
    }

    private static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        if (event.phase != TickEvent.Phase.POST) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }

        // 1. Drain server-requested bursts.
        for (VfxRequestPacket pkt : VfxRequestPacket.drainPending()) {
            spawnBurst(level, pkt);
        }

        // 2. Ambient VFX driven by local player state.
        var player = mc.player;
        if (player == null) {
            return;
        }
        CultivationState state = TutienRealmManager.INSTANCE.getOptional(player.getUUID()).orElse(null);
        if (state == null) {
            return;
        }
        if (mc.player.tickCount % AMBIENT_INTERVAL != 0) {
            // Still spawn a flight trail each tick when flying (its lifetime is short).
            if (FlightHandler.canFly() && state.getRealmTier() >= FlightHandler.FLIGHT_THRESHOLD) {
                spawnFlightTrail(level, player);
            }
            return;
        }

        // Meditation qi aura: crouching cultivators emit green qi motes.
        if (player.isCrouching() && !state.isMortal()) {
            spawnAura(level, player.getX(), player.getY() + 0.5, player.getZ(),
                    TutienParticles.QI_AURA.get(), 2.0, 1.4, 2);
        }

        // Enlightenment sparkles: occasionally emit gold sparkles when enlightenment grows.
        if (!state.isMortal() && state.getEnlightenment() > 0.05
                && level.getRandom().nextDouble() < 0.4) {
            spawnAura(level, player.getX(), player.getY() + 0.6, player.getZ(),
                    TutienParticles.ENLIGHTENMENT.get(), 1.6, 1.0, 1);
        }

        // Flight trail while flying.
        if (FlightHandler.canFly() && state.getRealmTier() >= FlightHandler.FLIGHT_THRESHOLD) {
            spawnFlightTrail(level, player);
        }
    }

    // ---- Burst spawning ----

    private static void spawnBurst(ClientLevel level, VfxRequestPacket pkt) {
        TutienVfx vfx = pkt.vfx();
        switch (vfx) {
            case BREAKTHROUGH -> spawnBurstAt(level, pkt, TutienParticles.BREAKTHROUGH.get(), 24, 2.4);
            case BODY_GLOW -> spawnBurstAt(level, pkt, TutienParticles.BODY_GLOW.get(), 18, 1.8);
            case TRIBULATION -> spawnBurstAt(level, pkt, TutienParticles.TRIBULATION.get(), 16, 2.0);
            case ENLIGHTENMENT -> spawnBurstAt(level, pkt, TutienParticles.ENLIGHTENMENT.get(), 14, 1.4);
            case QI_AURA -> spawnBurstAt(level, pkt, TutienParticles.QI_AURA.get(), 12, 1.6);
            case FLIGHT_TRAIL -> spawnFlightTrailAt(level, pkt.x(), pkt.y(), pkt.z());
        }
    }

    /** Spawn {@code count} particles of {@code type} in a sphere around the given point. */
    private static void spawnBurstAt(ClientLevel level, VfxRequestPacket pkt,
                                     net.minecraft.core.particles.ParticleType<?> type,
                                     int count, double radius) {
        for (int i = 0; i < count; i++) {
            double angle = level.getRandom().nextDouble() * Math.PI * 2;
            double slant = Math.acos(2.0 * level.getRandom().nextDouble() - 1.0);
            double r = radius * Math.cbrt(level.getRandom().nextDouble());
            double x = pkt.x() + Math.sin(slant) * Math.cos(angle) * r;
            double y = pkt.y() + Math.cos(slant) * r;
            double z = pkt.z() + Math.sin(slant) * Math.sin(angle) * r;
            level.addParticle(type, x, y, z, 0, 0, 0);
        }
    }

    /** Spawn a ring of aura particles around a point at the player's feet. */
    private static void spawnAura(ClientLevel level, double x, double y, double z,
                                  net.minecraft.core.particles.ParticleType<?> type,
                                  double radius, double height, int count) {
        for (int i = 0; i < count; i++) {
            double angle = level.getRandom().nextDouble() * Math.PI * 2;
            double r = radius * Math.sqrt(level.getRandom().nextDouble());
            double px = x + Math.cos(angle) * r;
            double pz = z + Math.sin(angle) * r;
            double py = y + level.getRandom().nextDouble() * height;
            level.addParticle(type, px, py, pz, 0, 0, 0);
        }
    }

    private static void spawnFlightTrail(ClientLevel level,
                                         net.minecraft.world.entity.player.Player player) {
        spawnFlightTrailAt(level, player.getX(), player.getY() - 0.2, player.getZ());
    }

    private static void spawnFlightTrailAt(ClientLevel level, double x, double y, double z) {
        level.addParticle(TutienParticles.FLIGHT_TRAIL.get(), x, y, z, 0, 0, 0);
    }
}
