package com.example.examplemod.common;

import com.example.examplemod.Tutien;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registry of the TuTien mod's custom particle types.
 *
 * <p>Each {@link SimpleParticleType} corresponds to a {@link com.example.examplemod.core.TutienVfx}
 * value and has a matching particle description JSON under {@code assets/tutien/particles}
 * plus a client-side provider registered via
 * {@link net.minecraftforge.client.event.RegisterParticleProvidersEvent}.
 *
 * <p>Particle types are registered on the mod event bus during mod construction (same
 * timing as attributes) so they are available before client setup runs.
 */
public final class TutienParticles {

    private TutienParticles() {
    }

    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, Tutien.MODID);

    /** Green qi motes for meditating cultivators. */
    public static final RegistryObject<SimpleParticleType> QI_AURA =
            PARTICLE_TYPES.register("qi_aura", () -> new SimpleParticleType(false));

    /** Golden burst emitted on a successful breakthrough. */
    public static final RegistryObject<SimpleParticleType> BREAKTHROUGH =
            PARTICLE_TYPES.register("breakthrough", () -> new SimpleParticleType(false));

    /** Purple-gold glow emitted when learning a new body constitution. */
    public static final RegistryObject<SimpleParticleType> BODY_GLOW =
            PARTICLE_TYPES.register("body_glow", () -> new SimpleParticleType(false));

    /** Cyan-white trail left while flying. */
    public static final RegistryObject<SimpleParticleType> FLIGHT_TRAIL =
            PARTICLE_TYPES.register("flight_trail", () -> new SimpleParticleType(false));

    /** Dark aura pulsing during a heavenly tribulation. */
    public static final RegistryObject<SimpleParticleType> TRIBULATION =
            PARTICLE_TYPES.register("tribulation", () -> new SimpleParticleType(false));

    /** Warm sparkles emitted when enlightenment grows. */
    public static final RegistryObject<SimpleParticleType> ENLIGHTENMENT =
            PARTICLE_TYPES.register("enlightenment", () -> new SimpleParticleType(false));

    /** Register the particle DeferredRegister on the mod bus group. */
    public static void register(BusGroup modBusGroup) {
        PARTICLE_TYPES.register(modBusGroup);
    }
}
