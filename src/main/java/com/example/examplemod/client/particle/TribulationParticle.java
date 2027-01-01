package com.example.examplemod.client.particle;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/**
 * Dark red-purple aura particle pulsing around a player during a heavenly tribulation
 * (thiên kiếp).
 *
 * <p>Unlike the burst particles, these drift slowly in a tight orbit and pulse in
 * brightness to convey the ominous, oppressive atmosphere of the tribulation.
 */
public class TribulationParticle extends SingleQuadParticle {

    private final SpriteSet spriteSet;

    public TribulationParticle(ClientLevel level, double x, double y, double z, SpriteSet spriteSet) {
        super(level, x, y, z, spriteSet.first());
        this.spriteSet = spriteSet;
        this.setColor(0xFFAA2846);
        this.setAlpha(0.7f);
        // Tight orbital drift
        double speed = 0.03 + level.getRandom().nextDouble() * 0.03;
        double angle = level.getRandom().nextDouble() * Math.PI * 2;
        this.xd = Math.cos(angle) * speed;
        this.yd = (level.getRandom().nextDouble() - 0.5) * 0.02;
        this.zd = Math.sin(angle) * speed;
        this.lifetime = 35;
    }

    @Override
    public void tick() {
        super.tick();
        this.setSpriteFromAge(spriteSet);
        // Pulsing brightness: oscillate alpha around the base value
        float pulse = 0.5f + 0.5f * (float) Math.sin(this.age * 0.4);
        this.setAlpha(0.7f * pulse);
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
            return new TribulationParticle(level, x, y, z, spriteSet);
        }
    }
}
