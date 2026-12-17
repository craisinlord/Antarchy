package com.craisinlord.antarchy.content.client.renderer;

import net.minecraft.client.renderer.RenderPassLayouts;
import java.util.EnumMap;
import java.util.Locale;

import com.craisinlord.antarchy.Antarchy;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.joml.Vector4fc;

public final class AntarchySkyDraw {
    static final Vector4fc WHITE = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
    private static final RenderPipeline.Snippet ADDITIVE_TEXTURE_SNIPPET = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withVertexShader(Antarchy.id("core/antarchy_additive_texture"))
            .withFragmentShader(Antarchy.id("core/antarchy_additive_texture"))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withCull(false)
            .buildSnippet();
    private static final RenderPipeline ADDITIVE_TEXTURE_PIPELINE = RenderPipeline.builder(ADDITIVE_TEXTURE_SNIPPET)
            .withLocation(Antarchy.id("pipeline/additive_texture"))
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            .build();
    private static final Map<OitStage, RenderPipeline> ADDITIVE_TEXTURE_OIT = additiveOitPipelines();
    private static final Map<Identifier, RenderType> ADDITIVE_TEXTURE_TYPES = new HashMap<>();
    private static final int INITIAL_BUFFER_SIZE = 786432;
    private static final long VERTEX_ALIGNMENT = 16L;

    @Nullable
    private static ByteBufferBuilder byteBuffer;
    @Nullable
    private static StaticMesh topSkyDisc;
    @Nullable
    private static StaticMesh bottomSkyDisc;

    private AntarchySkyDraw() {
    }

    public record StaticMesh(GpuBuffer vertices, int indexCount, PrimitiveTopology topology) {
    }

    public static BufferBuilder begin(PrimitiveTopology topology, VertexFormat format) {
        if (byteBuffer == null) {
            byteBuffer = new ByteBufferBuilder(INITIAL_BUFFER_SIZE);
        }
        return new BufferBuilder(byteBuffer, topology, format);
    }

    private static Map<OitStage, RenderPipeline> additiveOitPipelines() {
        Map<OitStage, RenderPipeline> pipelines = new EnumMap<>(OitStage.class);
        for (OitStage stage : OitStage.values()) {
            RenderPipeline.Snippet snippet = switch (stage) {
                case DEPTH_BOUNDS -> RenderPipelines.OIT_DEPTH_BOUNDS_SNIPPET;
                case TRANSMITTANCE -> RenderPipelines.OIT_TRANSMITTANCE_SNIPPET;
                case ACCUMULATE -> RenderPipelines.OIT_ACCUMULATE_SNIPPET;
            };
            pipelines.put(stage, RenderPipeline.builder(ADDITIVE_TEXTURE_SNIPPET)
                    .withSnippet(snippet)
                    .withShaderDefine("OIT_ADDITIVE")
                    .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
                    .withLocation(Antarchy.id("pipeline/additive_texture_" + stage.name().toLowerCase(Locale.ROOT)))
                    .build());
        }
        return pipelines;
    }

    public static RenderType additiveTexture(Identifier texture) {
        return ADDITIVE_TEXTURE_TYPES.computeIfAbsent(texture, id -> RenderType.create(
                "antarchy_additive_texture",
                RenderSetup.builder(stage -> stage == null ? ADDITIVE_TEXTURE_PIPELINE : ADDITIVE_TEXTURE_OIT.get(stage)).withTexture("Sampler0", id).createRenderSetup()));
    }

    public static StaticMesh upload(String label, MeshData mesh) {
        try (mesh) {
            GpuBuffer buffer = RenderSystem.getDevice().createBuffer(() -> label, GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer());
            return new StaticMesh(buffer, mesh.drawState().indexCount(), mesh.drawState().primitiveTopology());
        }
    }

    static StaticMesh topSkyDisc() {
        if (topSkyDisc == null) {
            topSkyDisc = buildSkyDisc("Antarchy top sky disc", 16.0F);
        }
        return topSkyDisc;
    }

    static StaticMesh bottomSkyDisc() {
        if (bottomSkyDisc == null) {
            bottomSkyDisc = buildSkyDisc("Antarchy bottom sky disc", -16.0F);
        }
        return bottomSkyDisc;
    }

    private static StaticMesh buildSkyDisc(String label, float yy) {
        BufferBuilder builder = begin(PrimitiveTopology.TRIANGLE_FAN, DefaultVertexFormat.POSITION);
        float x = Math.signum(yy) * 512.0F;
        builder.addVertex(0.0F, yy, 0.0F);
        for (int i = -180; i <= 180; i += 45) {
            builder.addVertex(x * Mth.cos(i * Mth.DEG_TO_RAD), yy, 512.0F * Mth.sin(i * Mth.DEG_TO_RAD));
        }
        return upload(label, builder.buildOrThrow());
    }

    public static Matrix4f modelView() {
        return RenderSystem.getModelViewMatrixCopy();
    }

    public static void draw(String label, RenderPipeline pipeline, MeshData mesh, Matrix4fc modelView, Vector4fc color, @Nullable Identifier texture) {
        try (mesh) {
            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
            GpuBufferSlice vertices = encoder.transientMemory().uploadGpu(mesh.vertexBuffer(), VERTEX_ALIGNMENT, GpuBuffer.USAGE_VERTEX);
            draw(label, pipeline, vertices, mesh.drawState().indexCount(), mesh.drawState().primitiveTopology(), modelView, color, texture, null);
        }
    }

    public static void draw(String label, RenderPipeline pipeline, StaticMesh mesh, Matrix4fc modelView, Vector4fc color, @Nullable Identifier texture) {
        draw(label, pipeline, mesh.vertices().slice(), mesh.indexCount(), mesh.topology(), modelView, color, texture, null);
    }

    public static void draw(String label, RenderPipeline pipeline, StaticMesh mesh, Matrix4fc modelView, Vector4fc color, @Nullable Identifier texture, @Nullable RenderTarget target) {
        draw(label, pipeline, mesh.vertices().slice(), mesh.indexCount(), mesh.topology(), modelView, color, texture, target);
    }

    public static void draw(String label, RenderPipeline pipeline, MeshData mesh, Matrix4fc modelView, Vector4fc color,
                            @Nullable Identifier texture, RenderPass renderPass) {
        try (mesh) {
            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
            GpuBufferSlice vertices = encoder.transientMemory().uploadGpu(mesh.vertexBuffer(), VERTEX_ALIGNMENT, GpuBuffer.USAGE_VERTEX);
            drawInPass(label, pipeline, vertices, mesh.drawState().indexCount(), mesh.drawState().primitiveTopology(), modelView, color, texture, renderPass);
        }
    }

    public static void draw(String label, RenderPipeline pipeline, StaticMesh mesh, Matrix4fc modelView, Vector4fc color,
                            @Nullable Identifier texture, RenderPass renderPass) {
        drawInPass(label, pipeline, mesh.vertices().slice(), mesh.indexCount(), mesh.topology(), modelView, color, texture, renderPass);
    }

    private static void drawInPass(String label, RenderPipeline pipeline, GpuBufferSlice vertices, int indexCount, PrimitiveTopology topology,
                                   Matrix4fc modelView, Vector4fc color, @Nullable Identifier texture, RenderPass renderPass) {
        if (indexCount <= 0) {
            return;
        }
        RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(topology);
        GpuBuffer indexBuffer = indices.getBuffer(indexCount);
        GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
                .writeTransform(new Matrix4f(modelView), new Vector4f(color), new Vector3f(), new Matrix4f());
        renderPass.pushDebugGroup(() -> label);
        renderPass.setPipeline(RenderSystem.getCompiledPipeline(pipeline, renderPass.activeSubpass()));
        RenderSystem.bindDefaultUniforms(renderPass);
        renderPass.setUniform("DynamicTransforms", transforms);
        if (texture != null) {
            TextureHandle abstractTexture = Minecraft.getInstance().getTextureManager().getTexture(texture);
            renderPass.setUniform("Sampler0", abstractTexture.textureView(), abstractTexture.sampler());
        }
        renderPass.setVertexBuffer(0, vertices);
        renderPass.setIndexBuffer(indexBuffer, indices.type());
        renderPass.drawIndexed(indexCount, 1, 0, 0, 0);
        renderPass.popDebugGroup();
    }

    public static void draw(String label, RenderPipeline pipeline, StaticMesh mesh, Matrix4fc modelView, Vector4fc color, Vector3f modelOffset, @Nullable RenderTarget target) {
        draw(label, pipeline, mesh.vertices().slice(), mesh.indexCount(), mesh.topology(), modelView, color, modelOffset, null, target);
    }

    private static void draw(
            String label,
            RenderPipeline pipeline,
            GpuBufferSlice vertices,
            int indexCount,
            PrimitiveTopology topology,
            Matrix4fc modelView,
            Vector4fc color,
            @Nullable Identifier texture,
            @Nullable RenderTarget target
    ) {
        draw(label, pipeline, vertices, indexCount, topology, modelView, color, new Vector3f(), texture, target);
    }

    private static void draw(
            String label,
            RenderPipeline pipeline,
            GpuBufferSlice vertices,
            int indexCount,
            PrimitiveTopology topology,
            Matrix4fc modelView,
            Vector4fc color,
            Vector3f modelOffset,
            @Nullable Identifier texture,
            @Nullable RenderTarget target
    ) {
        if (indexCount <= 0) {
            return;
        }
        RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(topology);
        GpuBuffer indexBuffer = indices.getBuffer(indexCount);
        GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
                .writeTransform(new Matrix4f(modelView), new Vector4f(color), modelOffset, new Matrix4f());
        TextureHandle abstractTexture = texture != null ? Minecraft.getInstance().getTextureManager().getTexture(texture) : null;
        if (target == null) {
            target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        }
        try (RenderPass renderPass = RenderSystem.getDevice()
                .createCommandEncoder()
                .createRenderPass(() -> label, target.hasDepth() ? RenderPassLayouts.COLOR_DEPTH : RenderPassLayouts.COLOR_ONLY, target.getColorTextureView(), Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty())) {
            renderPass.setPipeline(RenderSystem.getCompiledPipeline(pipeline, renderPass.activeSubpass()));
            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("DynamicTransforms", transforms);
            if (abstractTexture != null) {
                renderPass.setUniform("Sampler0", abstractTexture.textureView(), abstractTexture.sampler());
            }
            renderPass.setVertexBuffer(0, vertices);
            renderPass.setIndexBuffer(indexBuffer, indices.type());
            renderPass.drawIndexed(indexCount, 1, 0, 0, 0);
        }
    }
}
