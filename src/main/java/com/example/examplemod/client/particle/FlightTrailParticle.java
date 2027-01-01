package com.example.examplemod.client.particle;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/**
 * Cyan-white trail particle left behind while a cultivator flies (phi hành).
 *
 * <p>Spawned with a small backwards drift relative to flight and fades quickly so
 * the trail reads as a stream of light rather than a lingering cloud.
 */
public class FlightTrailParticle extends SingleQuadParticle {

    private final SpriteSet spriteSet;

    public FlightTrailParticle(ClientLevel level, double x, double y, double z, SpriteSet spriteSet) {
        super(level, x, y, z, spriteSet.first());
        this.spriteSet = spriteSet;
        this.setColor(0xFF8CDCFF);
        this.setAlpha(0.7f);
        // Gentle drift; the trail spawns slightly behind the player so it appears to lag
        this.xd = (level.getRandom().nextDouble() - 0.5) * 0.02;
        this.yd = (level.getRandom().nextDouble() - 0.5) * 0.01;
        this.zd = (level.getRandom().nextDouble() - 0.5) * 0.02;
        this.lifetime = 18;
    }

    @Override
    public void tick() {
        super.tick();
        this.setSpriteFromAge(spriteSet);
        // Fade out over the second half of life
        if (this.age > this.lifetime * 0.5) {
            this.setAlpha(0.7f * (1.0f - (this.age - this.lifetime * 0.5f) / (this.lifetime * 0.5f)));
        }
    }

    @Override
    protected SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet spriteSet;

        public Provider(SpriteSet spriteSet) {
            this.spriteSet = spriteSet;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                      double x, double y, double z,
                                      double xd, double yd, double zd, RandomSource random) {
            return new FlightTrailParticle(level, x, y, z, spriteSet);
        }
    }
}
