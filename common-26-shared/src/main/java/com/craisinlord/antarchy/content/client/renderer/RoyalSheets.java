package com.craisinlord.antarchy.content.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;

final class RoyalSheets {
    static final Identifier MAGMA = block("magma");
    static final Identifier PACKED_ICE = block("packed_ice");
    static final Identifier BLUE_ICE = block("blue_ice");
    private static final Identifier[] FLAMES = {block("fire_0"), block("fire_1")};

    private final KingMesh mesh;
    private final KingMesh flames;

    RoyalSheets(int light) {
        this.mesh = new KingMesh(light);
        this.flames = new KingMesh(light);
    }

    private static Identifier block(String name) {
        return Identifier.withDefaultNamespace("block/" + name);
    }

    private static TextureAtlasSprite sprite(Identifier name) {
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS).getSprite(name);
    }

    void top(Identifier name, double x, double y, double z) {
        this.mesh.top(sprite(name), x, y, z);
    }

    void flame(int which, double x, double y, double z, double half, double tall) {
        TextureAtlasSprite sprite = sprite(FLAMES[which]);
        this.flames.flame(sprite, x, y, z, half, tall);
        this.flames.flame(sprite, x, y, z, -half, tall);
    }

    void submit(PoseStack poseStack, SubmitNodeCollector collector) {
        if (!this.mesh.isEmpty()) {
            collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS), this.mesh::draw);
        }
        if (!this.flames.isEmpty()) {
            collector.submitCustomGeometry(poseStack, RenderTypes.entityCutoutCull(TextureAtlas.LOCATION_BLOCKS), this.flames::draw);
        }
    }
}
