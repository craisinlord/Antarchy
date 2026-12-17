package com.craisinlord.antarchy.content.client.vfx;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.renderer.AntarchySkyDraw;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.ParticleRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;

final class VfxRenderTypes {
    private static final ParticleRenderPipelineVariant DEPTH_WRITE = new ParticleRenderPipelineVariant(
            "antarchy_vfx_solid", new ColorTargetState(BlendFunction.TRANSLUCENT), DepthStencilState.DEFAULT, true, false);
    private static final RenderType CRATER = ground("crater", Antarchy.id("textures/vfx/antzilla_death/crater.png"), ParticleRenderPipelineVariant.WEATHER);
    private static final RenderType POOLS = ground("pools", Antarchy.id("textures/vfx/antzilla_death/pools.png"), ParticleRenderPipelineVariant.WEATHER);
    private static final RenderType VENOM = ground("venom_pool", Antarchy.id("textures/vfx/emperor/venom_pool.png"), ParticleRenderPipelineVariant.WEATHER);
    private static final RenderType VENOM_GLIMMER = ground("venom_pool_glimmer", Antarchy.id("textures/vfx/emperor/venom_pool_glimmer.png"), ParticleRenderPipelineVariant.WEATHER);
    private static final RenderType SOLID = sheet("solid", TextureAtlas.LOCATION_PARTICLES, DEPTH_WRITE);
    private static final RenderType SOFT = sheet("soft", TextureAtlas.LOCATION_PARTICLES, ParticleRenderPipelineVariant.WEATHER);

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

    private static RenderType ground(String name, Identifier texture, ParticleRenderPipelineVariant variant) {
        Minecraft.getInstance().getTextureManager().registerProvider(texture, new VfxGroundSheet());
        return sheet(name, texture, variant);
    }

    private static RenderType sheet(String name, Identifier texture, ParticleRenderPipelineVariant variant) {
        return RenderType.create("antarchy_vfx_" + name, RenderSetup.builder(stage -> RenderPipelines.particle(new RenderPipelines.ParticleParameters(variant, stage)))
                .withTexture("Sampler0", texture).useLightmap().createRenderSetup());
    }
}
