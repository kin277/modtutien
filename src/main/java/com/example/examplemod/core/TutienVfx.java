package com.example.examplemod.core;

/**
 * The visual effects (VFX) the TuTien mod can trigger on the client.
 *
 * <p>These are the discrete "burst" / "aura" effects spawned from server-driven
 * events (breakthrough, tribulation, body learning, ...) or from client-side
 * ambient loops (meditation qi, flight trail). Each value maps to a registered
 * {@link net.minecraft.core.particles.ParticleType} and a particle provider on
 * the client.
 *
 * <p>This enum is intentionally common-safe (no client classes) so it can be
 * serialized inside {@link com.example.examplemod.common.network.VfxRequestPacket}.
 */
public enum TutienVfx {

    /** Green qi motes drifting around a meditating (crouching) cultivator. */
    QI_AURA,

    /** Golden burst of light emitted when a breakthrough succeeds. */
    BREAKTHROUGH,

    /** Purple-gold glow emitted when a new body constitution is learned. */
    BODY_GLOW,

    /** Cyan-white trail left while flying. */
    FLIGHT_TRAIL,

    /** Dark red-purple aura pulsing around a player during a heavenly tribulation. */
    TRIBULATION,

    /** Warm golden sparkles emitted when enlightenment (minh họa) grows. */
    ENLIGHTENMENT;

    /** Decode from the ordinal stored in a packet. */
    public static TutienVfx from(int ordinal) {
        TutienVfx[] values = values();
        if (ordinal < 0 || ordinal >= values.length) {
            return QI_AURA;
        }
        return values[ordinal];
    }
}
