package com.craisinlord.antarchy.content.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;

final class RoyalSheets {
    static final ResourceLocation MAGMA = block("magma");
    static final ResourceLocation PACKED_ICE = block("packed_ice");
    static final ResourceLocation BLUE_ICE = block("blue_ice");
    private static final ResourceLocation[] FLAMES = {block("fire_0"), block("fire_1")};

    private final PoseStack.Pose pose;
    private final VertexConsumer buffer;
    private final int light;

    RoyalSheets(PoseStack.Pose pose, MultiBufferSource buffers, int light) {
        this.pose = pose;
        this.buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS));
        this.light = light;
    }

    private static ResourceLocation block(String name) {
        return ResourceLocation.withDefaultNamespace("block/" + name);
    }

    private static TextureAtlasSprite sprite(ResourceLocation name) {
        return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(name);
    }

    void top(ResourceLocation name, double x, double y, double z, double half) {
        TextureAtlasSprite sprite = sprite(name);
        this.corner(x - half, y, z - half, sprite.getU0(), sprite.getV0());
        this.corner(x - half, y, z + half, sprite.getU0(), sprite.getV1());
        this.corner(x + half, y, z + half, sprite.getU1(), sprite.getV1());
        this.corner(x + half, y, z - half, sprite.getU1(), sprite.getV0());
    }

    void flame(int which, double x, double y, double z, double half, double tall) {
        TextureAtlasSprite sprite = sprite(FLAMES[which]);
        this.sheet(sprite, x - half, z - half, x + half, z + half, y, tall);
        this.sheet(sprite, x - half, z + half, x + half, z - half, y, tall);
    }

    private void sheet(TextureAtlasSprite sprite, double ax, double az, double bx, double bz, double y, double tall) {
        this.corner(ax, y, az, sprite.getU0(), sprite.getV1());
        this.corner(bx, y, bz, sprite.getU1(), sprite.getV1());
        this.corner(bx, y + tall, bz, sprite.getU1(), sprite.getV0());
        this.corner(ax, y + tall, az, sprite.getU0(), sprite.getV0());
    }

    private void corner(double x, double y, double z, float u, float v) {
        this.buffer.addVertex(this.pose, (float) x, (float) y, (float) z).setColor(1.0F, 1.0F, 1.0F, 1.0F).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(this.light).setNormal(0.0F, 1.0F, 0.0F);
    }
}
