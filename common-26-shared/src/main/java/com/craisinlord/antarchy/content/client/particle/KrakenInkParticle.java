package com.craisinlord.antarchy.content.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public class KrakenInkParticle extends SingleQuadParticle {
    private static final float SLOW = 0.741F;
    private static final int LIFE = 26;

    private final SpriteSet sprites;

    protected KrakenInkParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites) {
        super(level, x, y, z, sprites.first());
        this.sprites = sprites;
        this.hasPhysics = false;
        this.friction = SLOW;
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        this.lifetime = LIFE - 2 + this.random.nextInt(5);
        this.quadSize = 1.0F + this.random.nextFloat() * 0.8F;
        this.roll = this.random.nextInt(4) * Mth.HALF_PI;
        this.oRoll = this.roll;
        this.setColor(0x33 / 255.0F, 0x40 / 255.0F, 0x5F / 255.0F);
        this.setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        this.setSpriteFromAge(this.sprites);
    }

    @Override
    public SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.TRANSLUCENT;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xd, double yd, double zd, RandomSource random) {
            return new KrakenInkParticle(level, x, y, z, xd, yd, zd, this.sprites);
        }
    }
}
