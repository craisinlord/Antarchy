package com.craisinlord.antarchy.content.client.ultimatetrial;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class UltimateTrialParticles {
    private UltimateTrialParticles() {
    }

    public static class Detection extends TextureSheetParticle {
        private final SpriteSet sprites;

        protected Detection(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, float scale, SpriteSet sprites) {
            super(level, x, y, z, 0.0D, 0.0D, 0.0D);
            this.sprites = sprites;
            this.friction = 0.96F;
            this.gravity = -0.1F;
            this.speedUpWhenYMotionIsBlocked = true;
            this.xd *= 0.0D;
            this.yd *= 0.9D;
            this.zd *= 0.0D;
            this.xd += xd;
            this.yd += yd;
            this.zd += zd;
            this.quadSize *= 0.75F * scale;
            this.lifetime = (int) (8.0F / Mth.randomBetween(this.random, 0.5F, 1.0F) * scale);
            this.lifetime = Math.max(this.lifetime, 1);
            this.setSpriteFromAge(sprites);
            this.hasPhysics = true;
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
        }

        @Override
        public int getLightColor(float partialTick) {
            return 240;
        }

        @Override
        public void tick() {
            super.tick();
            this.setSpriteFromAge(this.sprites);
        }

        @Override
        public float getQuadSize(float partialTick) {
            return this.quadSize * Mth.clamp((this.age + partialTick) / this.lifetime * 32.0F, 0.0F, 1.0F);
        }

        @Override
        public void render(VertexConsumer buffer, Camera camera, float partialTick) {
            Vec3 cameraPos = camera.getPosition();
            float x = (float) (Mth.lerp(partialTick, this.xo, this.x) - cameraPos.x());
            float y = (float) (Mth.lerp(partialTick, this.yo, this.y) - cameraPos.y());
            float z = (float) (Mth.lerp(partialTick, this.zo, this.z) - cameraPos.z());
            Quaternionf rotation = new Quaternionf(0.0F, camera.rotation().y, 0.0F, camera.rotation().w);
            if (this.roll != 0.0F) {
                rotation.rotateZ(Mth.lerp(partialTick, this.oRoll, this.roll));
            }
            Vector3f[] corners = new Vector3f[]{new Vector3f(-1.0F, -1.0F, 0.0F), new Vector3f(-1.0F, 1.0F, 0.0F), new Vector3f(1.0F, 1.0F, 0.0F), new Vector3f(1.0F, -1.0F, 0.0F)};
            float size = this.getQuadSize(partialTick);
            for (Vector3f corner : corners) {
                corner.rotate(rotation);
                corner.mul(size);
                corner.add(x, y, z);
            }
            float u0 = this.getU0();
            float u1 = this.getU1();
            float v0 = this.getV0();
            float v1 = this.getV1();
            int light = this.getLightColor(partialTick);
            buffer.vertex(corners[0].x(), corners[0].y(), corners[0].z()).uv(u1, v1).color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(light).endVertex();
            buffer.vertex(corners[1].x(), corners[1].y(), corners[1].z()).uv(u1, v0).color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(light).endVertex();
            buffer.vertex(corners[2].x(), corners[2].y(), corners[2].z()).uv(u0, v0).color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(light).endVertex();
            buffer.vertex(corners[3].x(), corners[3].y(), corners[3].z()).uv(u0, v1).color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(light).endVertex();
        }
    }

    public static class DetectionProvider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public DetectionProvider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
            return new Detection(level, x, y, z, xd, yd, zd, 1.5F, this.sprites);
        }
    }

    public static class VaultConnection extends TextureSheetParticle {
        private static final float START_ALPHA = 0.0F;
        private static final float END_ALPHA = 0.6F;
        private static final float START_AT = 0.25F;
        private static final float END_AT = 1.0F;
        private final double xStart;
        private final double yStart;
        private final double zStart;

        protected VaultConnection(ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
            super(level, x, y, z);
            this.setAlpha(START_ALPHA);
            this.xd = xd;
            this.yd = yd;
            this.zd = zd;
            this.xStart = x;
            this.yStart = y;
            this.zStart = z;
            this.xo = x + xd;
            this.yo = y + yd;
            this.zo = z + zd;
            this.x = this.xo;
            this.y = this.yo;
            this.z = this.zo;
            this.quadSize = 0.1F * (this.random.nextFloat() * 0.5F + 0.2F);
            float brightness = this.random.nextFloat() * 0.6F + 0.4F;
            this.rCol = 0.9F * brightness;
            this.gCol = 0.9F * brightness;
            this.bCol = brightness;
            this.hasPhysics = false;
            this.lifetime = (int) (Math.random() * 10.0D) + 30;
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }

        @Override
        public void move(double dx, double dy, double dz) {
            this.setBoundingBox(this.getBoundingBox().move(dx, dy, dz));
            this.setLocationFromBoundingbox();
        }

        @Override
        public int getLightColor(float partialTick) {
            return 240;
        }

        @Override
        public void tick() {
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;
            if (this.age++ >= this.lifetime) {
                this.remove();
                return;
            }
            float remaining = 1.0F - (float) this.age / this.lifetime;
            float fall = 1.0F - remaining;
            fall *= fall;
            fall *= fall;
            this.x = this.xStart + this.xd * remaining;
            this.y = this.yStart + this.yd * remaining - fall * 1.2F;
            this.z = this.zStart + this.zd * remaining;
        }

        @Override
        public void render(VertexConsumer buffer, Camera camera, float partialTick) {
            float progress = Mth.inverseLerp((this.age + partialTick) / this.lifetime, START_AT, END_AT);
            this.setAlpha(Mth.clampedLerp(START_ALPHA, END_ALPHA, progress));
            super.render(buffer, camera, partialTick);
        }
    }

    public static class VaultConnectionProvider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprite;

        public VaultConnectionProvider(SpriteSet sprite) {
            this.sprite = sprite;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
            VaultConnection particle = new VaultConnection(level, x, y, z, xd, yd, zd);
            particle.scale(1.5F);
            particle.pickSprite(this.sprite);
            return particle;
        }
    }

    public static class OminousSpawning extends TextureSheetParticle {
        private final double xStart;
        private final double yStart;
        private final double zStart;
        private final int startColor;
        private final int endColor;

        protected OminousSpawning(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, int startColor, int endColor) {
            super(level, x, y, z);
            this.xd = xd;
            this.yd = yd;
            this.zd = zd;
            this.xStart = x;
            this.yStart = y;
            this.zStart = z;
            this.xo = x + xd;
            this.yo = y + yd;
            this.zo = z + zd;
            this.x = this.xo;
            this.y = this.yo;
            this.z = this.zo;
            this.quadSize = 0.1F * (this.random.nextFloat() * 0.5F + 0.2F);
            this.hasPhysics = false;
            this.lifetime = (int) (Math.random() * 5.0D) + 25;
            this.startColor = startColor;
            this.endColor = endColor;
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
        }

        @Override
        public void move(double dx, double dy, double dz) {
        }

        @Override
        public int getLightColor(float partialTick) {
            return 240;
        }

        @Override
        public void tick() {
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;
            if (this.age++ >= this.lifetime) {
                this.remove();
                return;
            }
            float progress = (float) this.age / this.lifetime;
            float remaining = 1.0F - progress;
            this.x = this.xStart + this.xd * remaining;
            this.y = this.yStart + this.yd * remaining;
            this.z = this.zStart + this.zd * remaining;
            int color = lerpColor(progress, this.startColor, this.endColor);
            this.setColor((color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F);
            this.setAlpha((color >>> 24) / 255.0F);
        }

        private static int lerpColor(float delta, int from, int to) {
            int a = Mth.lerpInt(delta, from >>> 24, to >>> 24);
            int r = Mth.lerpInt(delta, from >> 16 & 0xFF, to >> 16 & 0xFF);
            int g = Mth.lerpInt(delta, from >> 8 & 0xFF, to >> 8 & 0xFF);
            int b = Mth.lerpInt(delta, from & 0xFF, to & 0xFF);
            return a << 24 | r << 16 | g << 8 | b;
        }
    }

    public static class OminousSpawningProvider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprite;

        public OminousSpawningProvider(SpriteSet sprite) {
            this.sprite = sprite;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
            OminousSpawning particle = new OminousSpawning(level, x, y, z, xd, yd, zd, -12210434, -1);
            particle.scale(Mth.randomBetween(level.getRandom(), 3.0F, 5.0F));
            particle.pickSprite(this.sprite);
            return particle;
        }
    }
}
