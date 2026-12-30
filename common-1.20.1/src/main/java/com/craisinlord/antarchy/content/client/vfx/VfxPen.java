package com.craisinlord.antarchy.content.client.vfx;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.joml.Vector3f;

final class VfxPen {
    private static final String FOLDER = "antzilla_death/";
    private static final double FAINTEST = 0.01D;
    private static final Map<String, Ink> INKS = new HashMap<>();
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    private record Ink(ResourceLocation id, VfxRenderType layer, boolean lit, int frames, int rows) {
        static Ink of(String folder, String name) {
            if (folder.startsWith(QueenLaser.FOLDER)) {
                int sheet = switch (name) {
                    case "stream", "origin", "blast" -> 8;
                    case "explosion" -> 6;
                    case "after" -> 4;
                    default -> 1;
                };
                return new Ink(Antarchy.id("vfx/" + folder + name), name.equals("spark") ? VfxRenderType.GLOW : VfxRenderType.SOFT, false, sheet, sheet);
            }
            VfxRenderType layer = VfxRenderType.of(name, glows(name));
            int frames = switch (name) {
                case "green", "hot", "smoke", "ash" -> 24;
                case "arc", "burst", "pulse" -> 12;
                default -> 1;
            };
            return new Ink(Antarchy.id("vfx/" + folder + name), layer, VfxRenderType.lit(name, layer), frames, frames == 24 ? 32 : frames == 12 ? 16 : 1);
        }

        private static boolean glows(String name) {
            return name.startsWith("bolt") || name.startsWith("wave") || name.startsWith("ring") || switch (name) {
                case "arc", "burst", "pulse", "ember", "ray", "pillar", "glow" -> true;
                default -> false;
            };
        }
    }

    private final Vector3d right = new Vector3d();
    private final Vector3d up = new Vector3d();
    private final Vector3d toCamera = new Vector3d();
    private final BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
    private ClientLevel level;
    private VertexConsumer consumer;
    private TextureAtlas atlas;
    private Vec3 eye;
    private Vector3f cameraLeft;
    private Vector3f cameraUp;
    private VfxRenderType layer;
    private String folder = FOLDER;
    private double amount = 1.0D;

    private Ink ink;
    private boolean skipped;
    private double x;
    private double y;
    private double z;
    private double w;
    private double h;
    private double alpha;
    private double frame;
    private double turn;
    private double crop;

    void begin(ClientLevel level, VertexConsumer consumer, Camera camera, VfxRenderType layer) {
        this.level = level;
        this.consumer = consumer;
        this.eye = camera.getPosition();
        this.cameraLeft = camera.getLeftVector();
        this.cameraUp = camera.getUpVector();
        this.layer = layer;
        this.folder = FOLDER;
        this.atlas = (TextureAtlas) Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES);
        this.amount = Math.min(1.0D, AntarchySettings.antzillaParticleScale());
    }

    VfxPen from(String folder) {
        this.folder = folder;
        return this;
    }

    int count(int wanted) {
        return Math.max(1, (int) Math.round(wanted * this.amount));
    }

    VfxPen at(String name, double x, double y, double z) {
        this.ink = INKS.computeIfAbsent(this.folder + name, key -> Ink.of(this.folder, name));
        this.skipped = this.ink.layer != this.layer;
        if (this.skipped) {
            return this;
        }
        this.x = x;
        this.y = y;
        this.z = z;
        this.w = this.h = 1.0D;
        this.alpha = 1.0D;
        this.frame = 0.0D;
        this.turn = 0.0D;
        this.crop = 1.0D;
        this.right.set(-this.cameraLeft.x(), -this.cameraLeft.y(), -this.cameraLeft.z());
        this.up.set(this.cameraUp.x(), this.cameraUp.y(), this.cameraUp.z());
        return this;
    }

    VfxPen at(String name, Vec3 at) {
        return this.at(name, at.x, at.y, at.z);
    }

    VfxPen size(double size) {
        return this.size(size, size);
    }

    VfxPen size(double w, double h) {
        this.w = w;
        this.h = h;
        return this;
    }

    VfxPen alpha(double alpha) {
        this.alpha = alpha;
        return this;
    }

    VfxPen frame(double share) {
        this.frame = share;
        return this;
    }

    VfxPen crop(double share) {
        this.crop = share;
        return this;
    }

    VfxPen turn(double degrees) {
        this.turn = degrees;
        return this;
    }

    VfxPen flat() {
        this.right.set(1.0D, 0.0D, 0.0D);
        this.up.set(0.0D, 0.0D, -1.0D);
        return this;
    }

    VfxPen facing(Vec3 direction) {
        if (this.skipped) {
            return this;
        }
        Vec3 d = direction.normalize();
        Vec3 across = Math.abs(d.y) > 0.98D ? new Vec3(1.0D, 0.0D, 0.0D) : UP.cross(d).normalize();
        Vec3 over = d.cross(across);
        this.right.set(across.x, across.y, across.z);
        this.up.set(over.x, over.y, over.z);
        return this;
    }

    VfxPen along(Vec3 direction) {
        if (!this.skipped) {
            this.lookFrom();
            this.right.set(direction.x, direction.y, direction.z).normalize();
            this.toCamera.cross(this.right, this.up).normalize();
        }
        return this;
    }

    VfxPen upright(Vec3 direction) {
        if (!this.skipped) {
            this.lookFrom();
            this.up.set(direction.x, direction.y, direction.z).normalize();
            this.up.cross(this.toCamera, this.right).normalize();
        }
        return this;
    }

    private void lookFrom() {
        this.toCamera.set(this.eye.x - this.x, this.eye.y - this.y, this.eye.z - this.z).normalize();
    }

    void draw() {
        if (this.skipped || this.alpha <= FAINTEST || this.w <= 0.0D || this.h <= 0.0D || !this.right.isFinite() || !this.up.isFinite()) {
            return;
        }
        double cos = Math.cos(Math.toRadians(this.turn));
        double sin = -Math.sin(Math.toRadians(this.turn));
        float rx = (float) ((this.right.x * cos + this.up.x * sin) * this.w);
        float ry = (float) ((this.right.y * cos + this.up.y * sin) * this.w);
        float rz = (float) ((this.right.z * cos + this.up.z * sin) * this.w);
        float ux = (float) ((this.up.x * cos - this.right.x * sin) * this.h);
        float uy = (float) ((this.up.y * cos - this.right.y * sin) * this.h);
        float uz = (float) ((this.up.z * cos - this.right.z * sin) * this.h);
        float cx = (float) (this.x - this.eye.x);
        float cy = (float) (this.y - this.eye.y);
        float cz = (float) (this.z - this.eye.z);
        TextureAtlasSprite sprite = this.atlas.getSprite(this.ink.id);
        int row = this.ink.frames == 1 ? 0 : (int) (Mth.clamp(this.frame, 0.0D, 0.999D) * this.ink.frames);
        float u0 = sprite.getU(0.0F);
        float u1 = sprite.getU(16.0F * (float) this.crop);
        float v0 = sprite.getV(16.0F * row / this.ink.rows);
        float v1 = sprite.getV(16.0F * (row + 1) / this.ink.rows);
        float a = (float) Math.min(1.0D, this.alpha);
        int light = this.light();
        this.corner(cx + rx - ux, cy + ry - uy, cz + rz - uz, u1, v1, a, light);
        this.corner(cx + rx + ux, cy + ry + uy, cz + rz + uz, u1, v0, a, light);
        this.corner(cx - rx + ux, cy - ry + uy, cz - rz + uz, u0, v0, a, light);
        this.corner(cx - rx - ux, cy - ry - uy, cz - rz - uz, u0, v1, a, light);
        if (this.layer != VfxRenderType.SOLID) {
            this.corner(cx - rx - ux, cy - ry - uy, cz - rz - uz, u0, v1, a, light);
            this.corner(cx - rx + ux, cy - ry + uy, cz - rz + uz, u0, v0, a, light);
            this.corner(cx + rx + ux, cy + ry + uy, cz + rz + uz, u1, v0, a, light);
            this.corner(cx + rx - ux, cy + ry - uy, cz + rz - uz, u1, v1, a, light);
        }
    }

    private int light() {
        if (!this.ink.lit) {
            return LightTexture.FULL_BRIGHT;
        }
        int light = LevelRenderer.getLightColor(this.level, this.probe.set(this.x, this.y, this.z));
        return LightTexture.pack(Math.max(VfxRenderType.DIMMEST, LightTexture.block(light)), LightTexture.sky(light));
    }

    private void corner(float x, float y, float z, float u, float v, float alpha, int light) {
        this.consumer.vertex(x, y, z).uv(u, v).color(1.0F, 1.0F, 1.0F, alpha).uv2(light).endVertex();
    }
}
