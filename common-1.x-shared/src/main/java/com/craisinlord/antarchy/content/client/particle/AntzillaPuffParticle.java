package com.craisinlord.antarchy.content.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

public class AntzillaPuffParticle extends TextureSheetParticle {
    private static final int FULL_BRIGHT = 0xF000F0;

    private final SpriteSet sprites;
    private final boolean glows;
    private final float startSize;

    protected AntzillaPuffParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd,
                                   SpriteSet sprites, Style style) {
        super(level, x, y, z);
        this.hasPhysics = false;
        this.sprites = sprites;
        this.glows = style.glows;
        this.xd = xd + (this.random.nextDouble() - 0.5D) * 0.02D;
        this.yd = yd + style.rise;
        this.zd = zd + (this.random.nextDouble() - 0.5D) * 0.02D;
        this.friction = 0.86F;
        this.gravity = 0.0F;
        this.lifetime = style.lifetime + this.random.nextInt(style.lifetime / 3 + 1);
        this.startSize = style.size * (0.75F + this.random.nextFloat() * 0.5F);
        this.quadSize = this.startSize;
        this.roll = this.random.nextInt(4) * Mth.HALF_PI;
        this.oRoll = this.roll;
        this.setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.removed) {
            this.setSpriteFromAge(this.sprites);
            this.quadSize = this.startSize * (1.0F + 0.5F * this.age / (float) this.lifetime);
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return this.glows ? FULL_BRIGHT : super.getLightColor(partialTick);
    }

    private enum Style {
        ACID(0.45F, 16, 0.01D, true),
        HOT(0.55F, 12, 0.03D, true),
        SMOKE(0.8F, 28, 0.02D, false);

        private final float size;
        private final int lifetime;
        private final double rise;
        private final boolean glows;

        Style(float size, int lifetime, double rise, boolean glows) {
            this.size = size;
            this.lifetime = lifetime;
            this.rise = rise;
            this.glows = glows;
        }
    }

    private record Provider(SpriteSet sprites, Style style) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xd, double yd, double zd) {
            return new AntzillaPuffParticle(level, x, y, z, xd, yd, zd, this.sprites, this.style);
        }
    }

    public static ParticleProvider<SimpleParticleType> acid(SpriteSet sprites) {
        return new Provider(sprites, Style.ACID);
    }

    public static ParticleProvider<SimpleParticleType> hot(SpriteSet sprites) {
        return new Provider(sprites, Style.HOT);
    }

    public static ParticleProvider<SimpleParticleType> smoke(SpriteSet sprites) {
        return new Provider(sprites, Style.SMOKE);
    }
}
