package com.example.examplemod.client.particle;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/**
 * Purple-gold glow emitted when a new body constitution (thể chất) is learned.
 *
 * <p>Rises slowly with a gentle sway and fades over a moderate lifetime, giving a
 * sense of a sacred aura settling over the cultivator.
 */
public class BodyGlowParticle extends SingleQuadParticle {

    private final SpriteSet spriteSet;

    public BodyGlowParticle(ClientLevel level, double x, double y, double z, SpriteSet spriteSet) {
        super(level, x, y, z, spriteSet.first());
        this.spriteSet = spriteSet;
        this.setColor(0xFFB478FF);
        this.setAlpha(0.9f);
        // Slow rise with a gentle horizontal sway
        this.xd = (level.getRandom().nextDouble() - 0.5) * 0.01;
        this.yd = 0.02 + level.getRandom().nextDouble() * 0.01;
        this.zd = (level.getRandom().nextDouble() - 0.5) * 0.01;
        this.lifetime = 50;
    }

    @Override
    public void tick() {
        super.tick();
        this.setSpriteFromAge(spriteSet);
        if (this.age > this.lifetime * 0.6) {
            this.setAlpha(0.9f * (1.0f - (this.age - this.lifetime * 0.6f) / (this.lifetime * 0.4f)));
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
            return new BodyGlowParticle(level, x, y, z, spriteSet);
        }
    }
}
