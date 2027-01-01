package com.example.examplemod.client.particle;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/**
 * Warm golden sparkle emitted when enlightenment (minh họa) grows.
 *
 * <p>Rises gently with a subtle twinkle, conveying a sense of spiritual
 * awakening rather than a violent burst.
 */
public class EnlightenmentParticle extends SingleQuadParticle {

    private final SpriteSet spriteSet;

    public EnlightenmentParticle(ClientLevel level, double x, double y, double z, SpriteSet spriteSet) {
        super(level, x, y, z, spriteSet.first());
        this.spriteSet = spriteSet;
        this.setColor(0xFFFFEB96);
        this.setAlpha(0.8f);
        // Gentle rise + small sway
        this.xd = (level.getRandom().nextDouble() - 0.5) * 0.015;
        this.yd = 0.018 + level.getRandom().nextDouble() * 0.012;
        this.zd = (level.getRandom().nextDouble() - 0.5) * 0.015;
        this.lifetime = 45;
    }

    @Override
    public void tick() {
        super.tick();
        this.setSpriteFromAge(spriteSet);
        // Twinkle: oscillate alpha for a sparkle effect
        float twinkle = 0.6f + 0.4f * (float) Math.sin(this.age * 0.6 + this.x + this.z);
        this.setAlpha(0.8f * twinkle);
        if (this.age > this.lifetime * 0.7) {
            this.setAlpha(0.8f * twinkle * (1.0f - (this.age - this.lifetime * 0.7f) / (this.lifetime * 0.3f)));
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
            return new EnlightenmentParticle(level, x, y, z, spriteSet);
        }
    }
}
