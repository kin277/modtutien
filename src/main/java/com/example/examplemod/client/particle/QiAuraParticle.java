package com.example.examplemod.client.particle;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/**
 * Green qi mote (khí) that drifts gently upward around a meditating cultivator.
 * Used by the ambient meditation VFX and the {@code QI_AURA} burst.
 */
public class QiAuraParticle extends SingleQuadParticle {

    private final SpriteSet spriteSet;

    public QiAuraParticle(ClientLevel level, double x, double y, double z, SpriteSet spriteSet) {
        super(level, x, y, z, spriteSet.first());
        this.spriteSet = spriteSet;
        this.setColor(0xFF70DC8C);
        this.setAlpha(0.85f);
        // Gentle upward drift + slight horizontal swirl
        this.xd = (level.getRandom().nextDouble() - 0.5) * 0.02;
        this.yd = 0.015 + level.getRandom().nextDouble() * 0.01;
        this.zd = (level.getRandom().nextDouble() - 0.5) * 0.02;
        this.lifetime = 40;
    }

    @Override
    public void tick() {
        super.tick();
        this.setSpriteFromAge(spriteSet);
        // Fade out near end of life
        if (this.age > this.lifetime * 0.7) {
            this.setAlpha(0.85f * (1.0f - (this.age - this.lifetime * 0.7f) / (this.lifetime * 0.3f)));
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
            return new QiAuraParticle(level, x, y, z, spriteSet);
        }
    }
}
