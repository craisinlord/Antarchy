package com.craisinlord.antarchy.content.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

final class KingMesh {
    private static final int PER_VERTEX = 6;
    private static final int STARTS_WITH = 1024;

    private final int light;
    private final float red;
    private final float green;
    private final float blue;
    private float[] values = new float[STARTS_WITH];
    private int size;

    KingMesh(int light) {
        this(light, 1.0F, 1.0F, 1.0F);
    }

    KingMesh(int light, float red, float green, float blue) {
        this.light = light;
        this.red = red;
        this.green = green;
        this.blue = blue;
    }

    void top(TextureAtlasSprite sprite, double x, double y, double z) {
        this.corner(x - 0.5D, y, z - 0.5D, sprite.getU0(), sprite.getV0(), 1.0F);
        this.corner(x - 0.5D, y, z + 0.5D, sprite.getU0(), sprite.getV1(), 1.0F);
        this.corner(x + 0.5D, y, z + 0.5D, sprite.getU1(), sprite.getV1(), 1.0F);
        this.corner(x + 0.5D, y, z - 0.5D, sprite.getU1(), sprite.getV0(), 1.0F);
    }

    void sides(TextureAtlasSprite sprite, double x, double y, double z, double height) {
        float top = sprite.getV((float) (1.0D - height));
        this.sheet(sprite, x - 0.5D, z - 0.5D, x + 0.5D, z - 0.5D, y, height, top, 0.8F);
        this.sheet(sprite, x - 0.5D, z + 0.5D, x + 0.5D, z + 0.5D, y, height, top, 0.8F);
        this.sheet(sprite, x - 0.5D, z - 0.5D, x - 0.5D, z + 0.5D, y, height, top, 0.65F);
        this.sheet(sprite, x + 0.5D, z - 0.5D, x + 0.5D, z + 0.5D, y, height, top, 0.65F);
    }

    void flame(TextureAtlasSprite sprite, double x, double y, double z, double half, double tall) {
        this.sheet(sprite, x - half, z - half, x + half, z + half, y, tall, sprite.getV0(), 1.0F);
        this.sheet(sprite, x - half, z + half, x + half, z - half, y, tall, sprite.getV0(), 1.0F);
    }

    private void sheet(TextureAtlasSprite sprite, double ax, double az, double bx, double bz, double y, double tall, float top, float shade) {
        this.corner(ax, y, az, sprite.getU0(), sprite.getV1(), shade);
        this.corner(bx, y, bz, sprite.getU1(), sprite.getV1(), shade);
        this.corner(bx, y + tall, bz, sprite.getU1(), top, shade);
        this.corner(ax, y + tall, az, sprite.getU0(), top, shade);
    }

    void corner(double x, double y, double z, double u, double v, float shade) {
        if (this.size + PER_VERTEX > this.values.length) {
            this.values = Arrays.copyOf(this.values, this.values.length * 2);
        }
        this.values[this.size++] = (float) x;
        this.values[this.size++] = (float) y;
        this.values[this.size++] = (float) z;
        this.values[this.size++] = (float) u;
        this.values[this.size++] = (float) v;
        this.values[this.size++] = shade;
    }

    boolean isEmpty() {
        return this.size == 0;
    }

    void draw(PoseStack.Pose pose, VertexConsumer buffer) {
        for (int i = 0; i < this.size; i += PER_VERTEX) {
            float shade = this.values[i + 5];
            buffer.addVertex(pose, this.values[i], this.values[i + 1], this.values[i + 2])
                    .setColor(this.red * shade, this.green * shade, this.blue * shade, 1.0F).setUv(this.values[i + 3], this.values[i + 4])
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(this.light).setNormal(0.0F, 1.0F, 0.0F);
        }
    }
}
