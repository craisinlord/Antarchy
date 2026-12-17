package com.craisinlord.antarchy.content.client.vfx;

import com.craisinlord.antarchy.Antarchy;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Arrays;
import java.util.Comparator;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;

public final class VfxRenderType implements ParticleRenderType {
    public static final VfxRenderType CRATER;
    public static final VfxRenderType POOLS;
    public static final VfxRenderType VENOM;
    public static final VfxRenderType VENOM_GLIMMER;
    public static final VfxRenderType SOLID;
    public static final VfxRenderType SOFT;
    public static final VfxRenderType GLOW;
    static final int DIMMEST = 9;

    static {

        VfxRenderType[] types = {new VfxRenderType(), new VfxRenderType(), new VfxRenderType(), new VfxRenderType(), new VfxRenderType(),
                new VfxRenderType(), new VfxRenderType()};
        Arrays.sort(types, Comparator.comparingInt(System::identityHashCode));
        CRATER = types[0].on("antzilla_death/crater");
        POOLS = types[1].on("antzilla_death/pools");
        VENOM = types[2].on("emperor/venom_pool");
        VENOM_GLIMMER = types[3].on("emperor/venom_pool_glimmer");
        SOLID = types[4];
        SOFT = types[5];
        GLOW = types[6];
    }

    private ResourceLocation sheet = TextureAtlas.LOCATION_PARTICLES;
    private boolean unloaded;

    private VfxRenderType() {
    }

    private VfxRenderType on(String texture) {
        this.sheet = Antarchy.id("textures/vfx/" + texture + ".png");
        this.unloaded = true;
        return this;
    }

    static VfxRenderType ground(String texture) {
        return switch (texture) {
            case "crater" -> CRATER;
            case "venom_pool" -> VENOM;
            case "venom_pool_glimmer" -> VENOM_GLIMMER;
            default -> POOLS;
        };
    }

    static VfxRenderType of(String texture, boolean additive) {
        if (additive) {
            return GLOW;
        }
        return texture.contains("ring") || texture.contains("wave") || texture.contains("wind") || texture.contains("glow") ? SOFT : SOLID;
    }

    static boolean lit(String texture, VfxRenderType type) {
        return type != GLOW && !texture.equals("hot") && !texture.equals("green");
    }

    @Override
    public void begin(BufferBuilder builder, TextureManager textureManager) {
        if (this.unloaded) {
            this.unloaded = false;
            textureManager.register(this.sheet, new VfxGroundSheet(this.sheet));
        }
        RenderSystem.depthMask(this == SOLID);
        RenderSystem.setShaderTexture(0, this.sheet);
        RenderSystem.enableBlend();
        if (this == GLOW) {
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        } else {
            RenderSystem.defaultBlendFunc();
        }
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
    }

    @Override
    public void end(Tesselator tesselator) {
        tesselator.end();
    }

    @Override
    public String toString() {
        return "ANTARCHY_VFX_" + (this == CRATER ? "CRATER" : this == POOLS ? "POOLS" : this == VENOM ? "VENOM" : this == VENOM_GLIMMER ? "VENOM_GLIMMER" : this == SOLID ? "SOLID" : this == SOFT ? "SOFT" : "GLOW");
    }
}
