package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.mixins.client.CompositeRenderTypeAccessor;
import com.craisinlord.antarchy.mixins.client.CompositeStateAccessor;
import com.craisinlord.antarchy.mixins.client.EmptyTextureStateShardAccessor;
import com.craisinlord.antarchy.mixins.client.RenderStateShardAccessor;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

public final class StatueStoneBufferSource implements MultiBufferSource {
    private static final String[] SKIPPED_NAMES = {"eyes", "energy_swirl", "emissive", "glint", "breeze_wind"};
    private static final Map<RenderType, Swap> SWAPS = new IdentityHashMap<>();

    private final MultiBufferSource delegate;

    private StatueStoneBufferSource(MultiBufferSource delegate) {
        this.delegate = delegate;
    }

    public static MultiBufferSource wrap(MultiBufferSource delegate) {
        return new StatueStoneBufferSource(delegate);
    }

    @Override
    public VertexConsumer getBuffer(RenderType renderType) {
        Swap swap = SWAPS.get(renderType);
        if (swap == null) {
            swap = resolve(renderType);
            if (swap.kind != Kind.SKIP) {
                SWAPS.put(renderType, swap);
            }
        }
        return switch (swap.kind) {
            case PASS -> this.delegate.getBuffer(renderType);
            case SKIP -> NoOpVertexConsumer.INSTANCE;
            case STONE -> new GreyscaleVertexConsumer(this.delegate.getBuffer(swap.renderType));
            case TINT -> new GreyscaleVertexConsumer(this.delegate.getBuffer(renderType));
        };
    }

    static void forget() {
        SWAPS.clear();
    }

    private static Swap resolve(RenderType renderType) {
        String name = name(renderType);
        if (name.contains("shadow")) {
            return Swap.PASS;
        }
        for (String skipped : SKIPPED_NAMES) {
            if (name.contains(skipped)) {
                return Swap.SKIP;
            }
        }
        // letters dont fill the entity vertex format so a floating name would crash
        if (name.startsWith("text")) {
            return Swap.SKIP;
        }
        if (renderType.format() != DefaultVertexFormat.NEW_ENTITY) {
            return Swap.PASS;
        }
        Optional<ResourceLocation> texture = texture(renderType);
        if (texture.isEmpty()) {
            return Swap.PASS;
        }
        Optional<ResourceLocation> stone = StatueStoneTextures.petrified(texture.get());
        if (stone.isEmpty()) {
            return Swap.TINT;
        }
        RenderType stoneType = name.contains("translucent")
                ? RenderType.entityTranslucent(stone.get())
                : RenderType.entityCutoutNoCull(stone.get());
        return new Swap(Kind.STONE, stoneType);
    }

    private static String name(RenderType renderType) {
        String name = ((RenderStateShardAccessor) renderType).antarchy$name();
        return name == null ? "" : name;
    }

    private static Optional<ResourceLocation> texture(RenderType renderType) {
        if (!(renderType instanceof CompositeRenderTypeAccessor composite)) {
            return Optional.empty();
        }
        RenderType.CompositeState state = composite.antarchy$state();
        RenderStateShard.EmptyTextureStateShard textureState = ((CompositeStateAccessor) (Object) state).antarchy$textureState();
        if (textureState == null) {
            return Optional.empty();
        }
        return ((EmptyTextureStateShardAccessor) textureState).antarchy$cutoutTexture();
    }

    private enum Kind {
        PASS,
        SKIP,
        STONE,
        TINT
    }

    private record Swap(Kind kind, RenderType renderType) {
        static final Swap PASS = new Swap(Kind.PASS, null);
        static final Swap SKIP = new Swap(Kind.SKIP, null);
        static final Swap TINT = new Swap(Kind.TINT, null);
    }

    private record GreyscaleVertexConsumer(VertexConsumer delegate) implements VertexConsumer {
        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            this.delegate.vertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            int grey = StatueStoneTextures.luminance(red, green, blue);
            this.delegate.color(grey, grey, grey, alpha);
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            this.delegate.uv(u, v);
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            this.delegate.overlayCoords(u, v);
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            this.delegate.uv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            this.delegate.normal(x, y, z);
            return this;
        }

        @Override
        public void endVertex() {
            this.delegate.endVertex();
        }

        @Override
        public void defaultColor(int red, int green, int blue, int alpha) {
            int grey = StatueStoneTextures.luminance(red, green, blue);
            this.delegate.defaultColor(grey, grey, grey, alpha);
        }

        @Override
        public void unsetDefaultColor() {
            this.delegate.unsetDefaultColor();
        }
    }

    private enum NoOpVertexConsumer implements VertexConsumer {
        INSTANCE;

        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            return this;
        }

        @Override
        public void endVertex() {
        }

        @Override
        public void defaultColor(int red, int green, int blue, int alpha) {
        }

        @Override
        public void unsetDefaultColor() {
        }
    }
}
