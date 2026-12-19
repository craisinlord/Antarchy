package com.craisinlord.antarchy.content.client.particle;

import com.craisinlord.antarchy.content.effect.InkedMobEffect;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;

public class KrakenInkCloudParticle extends KrakenInkParticle {
    private static final double NEAR = 4.5D;

    protected KrakenInkCloudParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites) {
        super(level, x, y, z, xd, yd, zd, sprites);
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.options.getCameraType().isFirstPerson() && minecraft.player.hasEffect(InkedMobEffect.holder())
                && camera.getPosition().distanceToSqr(this.x, this.y, this.z) < NEAR * NEAR) {
            return;
        }
        super.render(buffer, camera, partialTick);
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
            return new KrakenInkCloudParticle(level, x, y, z, xd, yd, zd, this.sprites);
        }
    }
}
