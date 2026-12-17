package com.craisinlord.antarchy.content.client.particle;

import net.minecraft.client.renderer.pipeline.variant.ParticleRenderPipelineVariant;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlas;

public final class GroundMistRenderType {
    private static final ParticleRenderPipelineVariant MIST = new ParticleRenderPipelineVariant(
            "antarchy_ground_mist", new ColorTargetState(BlendFunction.TRANSLUCENT),
            new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false), true, true);
    public static final SingleQuadParticle.Layer INSTANCE = new SingleQuadParticle.Layer(
            true, TextureAtlas.LOCATION_PARTICLES,
            stage -> RenderPipelines.particle(new RenderPipelines.ParticleParameters(MIST, stage)));

    private GroundMistRenderType() {
    }
}
