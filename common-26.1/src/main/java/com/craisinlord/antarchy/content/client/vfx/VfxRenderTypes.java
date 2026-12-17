package com.craisinlord.antarchy.content.client.vfx;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.renderer.AntarchySkyDraw;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;

final class VfxRenderTypes {
    private static final RenderType CRATER = ground("crater", Antarchy.id("textures/vfx/antzilla_death/crater.png"), RenderPipelines.WEATHER_NO_DEPTH_WRITE);
    private static final RenderType POOLS = ground("pools", Antarchy.id("textures/vfx/antzilla_death/pools.png"), RenderPipelines.WEATHER_NO_DEPTH_WRITE);
    private static final RenderType VENOM = ground("venom_pool", Antarchy.id("textures/vfx/emperor/venom_pool.png"), RenderPipelines.WEATHER_NO_DEPTH_WRITE);
    private static final RenderType VENOM_GLIMMER = ground("venom_pool_glimmer", Antarchy.id("textures/vfx/emperor/venom_pool_glimmer.png"), RenderPipelines.WEATHER_NO_DEPTH_WRITE);
    private static final RenderType SOLID = sheet("solid", TextureAtlas.LOCATION_PARTICLES, RenderPipelines.WEATHER_DEPTH_WRITE);
    private static final RenderType SOFT = sheet("soft", TextureAtlas.LOCATION_PARTICLES, RenderPipelines.WEATHER_NO_DEPTH_WRITE);

    private VfxRenderTypes() {
    }

    static RenderType of(VfxRenderType.Layer layer) {
        return switch (layer) {
            case CRATER -> CRATER;
            case POOLS -> POOLS;
            case VENOM -> VENOM;
            case VENOM_GLIMMER -> VENOM_GLIMMER;
            case SOLID -> SOLID;
            case SOFT -> SOFT;
            case GLOW -> AntarchySkyDraw.additiveTexture(TextureAtlas.LOCATION_PARTICLES);
        };
    }

    private static RenderType ground(String name, Identifier texture, RenderPipeline pipeline) {
        Minecraft.getInstance().getTextureManager().registerAndLoad(texture, new VfxGroundSheet(texture));
        return sheet(name, texture, pipeline);
    }

    private static RenderType sheet(String name, Identifier texture, RenderPipeline pipeline) {
        return RenderType.create("antarchy_vfx_" + name, RenderSetup.builder(pipeline)
                .withTexture("Sampler0", texture).useLightmap().createRenderSetup());
    }
}
