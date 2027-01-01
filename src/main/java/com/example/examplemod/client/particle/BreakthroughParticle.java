package com.example.examplemod.client.particle;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/**
 * Golden burst particle emitted when a breakthrough (đột cảnh) succeeds.
 *
 * <p>Emits outward with a strong radial velocity and fades quickly, producing the
 * classic "explosion of light" effect.
 */
public class BreakthroughParticle extends SingleQuadParticle {

    private final SpriteSet spriteSet;

    public BreakthroughParticle(ClientLevel level, double x, double y, double z, SpriteSet spriteSet) {
        super(level, x, y, z, spriteSet.first());
        this.spriteSet = spriteSet;
        this.setColor(0xFFFFD75A);
        this.setAlpha(1.0f);
        // Radial burst outward
        double speed = 0.12 + level.getRandom().nextDouble() * 0.22;
        double angle = level.getRandom().nextDouble() * Math.PI * 2;
        double slant = (level.getRandom().nextDouble() - 0.5) * Math.PI;
        this.xd = Math.cos(angle) * Math.cos(slant) * speed;
        this.yd = Math.sin(slant) * speed * 0.6 + 0.05;
        this.zd = Math.sin(angle) * Math.cos(slant) * speed;
        this.lifetime = 30;
    }

    @Override
    public void tick() {
        super.tick();
        this.setSpriteFromAge(spriteSet);
        // Fade out over the second half of life
        if (this.age > this.lifetime * 0.5) {
            this.setAlpha((float) (1.0 - (this.age - this.lifetime * 0.5) / (this.lifetime * 0.5)));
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
            return new BreakthroughParticle(level, x, y, z, spriteSet);
        }
    }
}
