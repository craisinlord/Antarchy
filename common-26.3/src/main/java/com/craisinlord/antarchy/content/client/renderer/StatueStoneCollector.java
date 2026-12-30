package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.mixins.client.RenderSetupAccessor;
import com.craisinlord.antarchy.mixins.client.RenderSetupTextureBindingAccessor;
import com.craisinlord.antarchy.mixins.client.RenderTypeAccessor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.gizmos.DrawableGizmoPrimitives;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaternionf;

public class StatueStoneCollector implements OrderedSubmitNodeCollector {
    private static final String[] SKIPPED_NAMES = {"eyes", "energy_swirl", "emissive", "glint", "breeze_wind"};
    private static final String SAMPLER = "Sampler0";
    private static final Map<RenderType, Swap> SWAPS = new IdentityHashMap<>();

    private final OrderedSubmitNodeCollector delegate;

    protected StatueStoneCollector(OrderedSubmitNodeCollector delegate) {
        this.delegate = delegate;
    }

    public static SubmitNodeCollector wrap(SubmitNodeCollector delegate) {
        return new Root(delegate);
    }

    @Override
    public void submitShadow(PoseStack poseStack, float radius, List<EntityRenderState.ShadowPiece> pieces) {
        this.delegate.submitShadow(poseStack, radius, pieces);
    }

    @Override
    public void submitNameTag(PoseStack poseStack, Vec3 attachment, int offset, Component name, boolean seeThrough, int light, CameraRenderState camera) {
    }

    @Override
    public void submitTextBackground(PoseStack poseStack, float x0, float y0, float x1, float y1, int color, Font.DisplayMode mode, int light) {
    }

    @Override
    public void submitText(PoseStack poseStack, float x, float y, FormattedCharSequence text, boolean shadow, Font.DisplayMode mode, int light, int color, int background, int outline) {
    }

    @Override
    public void submitFlame(PoseStack poseStack, EntityRenderState state, Quaternionf rotation) {
    }

    @Override
    public void submitLeash(PoseStack poseStack, EntityRenderState.LeashState leash) {
    }

    @Override
    public <S> void submitModel(Model<? super S> model, S state, PoseStack poseStack, RenderType renderType, int light, int overlay, int color,
                                UvMapping mapping, int outline) {
        Swap swap = swap(renderType);
        if (swap.kind == Kind.SKIP) {
            return;
        }
        this.delegate.submitModel(model, state, poseStack, swap.target(renderType), light, overlay, StatueStoneTextures.greyscale(color), mapping, outline);
    }

    @Override
    public <S> void submitCrumblingOverlay(Model<? super S> model, S state, PoseStack poseStack, RenderType renderType, int light, int overlay, int color,
                                           ModelFeatureRenderer.CrumblingOverlay crumbling) {
        this.delegate.submitCrumblingOverlay(model, state, poseStack, renderType, light, overlay, color, crumbling);
    }

    @Override
    public void submitMovingBlock(PoseStack poseStack, MovingBlockRenderState state, int light) {
        this.delegate.submitMovingBlock(poseStack, state, light);
    }

    @Override
    public void submitBlockModel(PoseStack poseStack, RenderType renderType, List<BlockStateModelPart> parts, int[] tints, int light, int overlay, int outline) {
        Swap swap = swap(renderType);
        if (swap.kind == Kind.SKIP) {
            return;
        }
        this.delegate.submitBlockModel(poseStack, swap.target(renderType), parts, greyscale(tints), light, overlay, outline);
    }

    @Override
    public void submitBreakingBlockModel(PoseStack poseStack, List<BlockStateModelPart> parts, int progress, boolean flag) {
        this.delegate.submitBreakingBlockModel(poseStack, parts, progress, flag);
    }

    @Override
    public void submitShapeOutline(PoseStack poseStack, VoxelShape shape, RenderType renderType, int color, float width, boolean flag) {
        this.delegate.submitShapeOutline(poseStack, shape, renderType, color, width, flag);
    }

    @Override
    public void submitItem(PoseStack poseStack, ItemDisplayContext context, int light, int overlay, int outline, int[] tints, ItemQuads quads,
                           ItemStackRenderState.FoilType foil) {
        this.delegate.submitItem(poseStack, context, light, overlay, outline, greyscale(tints), quads, ItemStackRenderState.FoilType.NONE);
    }

    @Override
    public void submitCustomGeometry(PoseStack poseStack, RenderType renderType, SubmitNodeCollector.CustomGeometryRenderer renderer) {
        Swap swap = swap(renderType);
        if (swap.kind == Kind.SKIP) {
            return;
        }
        this.delegate.submitCustomGeometry(poseStack, swap.target(renderType), (pose, consumer) -> renderer.render(pose, new GreyscaleVertexConsumer(consumer)));
    }

    @Override
    public void submitQuadParticleGroup(QuadParticleRenderState state) {
        this.delegate.submitQuadParticleGroup(state);
    }

    @Override
    public void submitGizmoPrimitives(DrawableGizmoPrimitives.Group group, CameraRenderState camera, boolean flag) {
        this.delegate.submitGizmoPrimitives(group, camera, flag);
    }

    private static int[] greyscale(int[] tints) {
        if (tints == null || tints.length == 0) {
            return tints;
        }
        int[] result = new int[tints.length];
        for (int i = 0; i < tints.length; i++) {
            result[i] = StatueStoneTextures.greyscale(tints[i]);
        }
        return result;
    }

    private static Swap swap(RenderType renderType) {
        Swap swap = SWAPS.get(renderType);
        if (swap == null) {
            swap = resolve(renderType);
            if (swap.kind != Kind.SKIP) {
                SWAPS.put(renderType, swap);
            }
        }
        return swap;
    }

    static void forget() {
        SWAPS.clear();
    }

    private static Swap resolve(RenderType renderType) {
        String name = name(renderType);
        for (String skipped : SKIPPED_NAMES) {
            if (name.contains(skipped)) {
                return Swap.SKIP;
            }
        }
        Optional<Identifier> texture = texture(renderType);
        if (texture.isEmpty()) {
            return Swap.KEEP;
        }
        Optional<Identifier> stone = StatueStoneTextures.petrified(texture.get());
        if (stone.isEmpty()) {
            return Swap.KEEP;
        }
        RenderType stoneType = name.contains("translucent")
                ? RenderTypes.entityTranslucent(stone.get())
                : RenderTypes.entityCutout(stone.get());
        return new Swap(Kind.STONE, stoneType);
    }

    private static String name(RenderType renderType) {
        String name = ((RenderTypeAccessor) renderType).antarchy$name();
        return name == null ? "" : name;
    }

    private static Optional<Identifier> texture(RenderType renderType) {
        Map<String, Object> textures = ((RenderSetupAccessor) (Object) ((RenderTypeAccessor) renderType).antarchy$state()).antarchy$textures();
        if (textures == null) {
            return Optional.empty();
        }
        Object binding = textures.get(SAMPLER);
        if (binding == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(((RenderSetupTextureBindingAccessor) binding).antarchy$location());
    }

    private enum Kind {
        KEEP,
        SKIP,
        STONE
    }

    private record Swap(Kind kind, RenderType renderType) {
        static final Swap KEEP = new Swap(Kind.KEEP, null);
        static final Swap SKIP = new Swap(Kind.SKIP, null);

        RenderType target(RenderType original) {
            return this.kind == Kind.STONE ? this.renderType : original;
        }
    }

    private static final class Root extends StatueStoneCollector implements SubmitNodeCollector {
        private final SubmitNodeCollector root;

        private Root(SubmitNodeCollector root) {
            super(root);
            this.root = root;
        }

        @Override
        public OrderedSubmitNodeCollector order(int order) {
            return new StatueStoneCollector(this.root.order(order));
        }
    }

    private record GreyscaleVertexConsumer(VertexConsumer delegate) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.delegate.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            int grey = StatueStoneTextures.luminance(red, green, blue);
            this.delegate.setColor(grey, grey, grey, alpha);
            return this;
        }

        @Override
        public VertexConsumer setColor(int argb) {
            this.delegate.setColor(StatueStoneTextures.greyscale(argb));
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            this.delegate.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            this.delegate.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            this.delegate.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv3(float u, float v) {
            this.delegate.setUv3(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            this.delegate.setNormal(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            this.delegate.setLineWidth(width);
            return this;
        }
    }
}
