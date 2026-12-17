package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.block.entity.BroodWombBlockEntity;
import com.craisinlord.antarchy.content.client.model.BroodWombModel;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

public final class BroodWombRenderer extends GeoBlockRenderer<BroodWombBlockEntity, BlockEntityRenderState> {
    private static final DataTicket<Float> FILL = DataTicket.create("antarchy_womb_fill", Float.class);
    private static final DataTicket<Integer> EGGS = DataTicket.create("antarchy_womb_eggs", Integer.class);
    private static final int MAX_EGGS = 6;
    private static final Identifier RED_FILL = Antarchy.id("textures/block/brood_womb_ready.png");
    private static final Identifier GREEN_FILL = Antarchy.id("textures/block/brood_womb_green_ready.png");

    public BroodWombRenderer(BlockEntityRendererProvider.Context context) {
        super(context, new BroodWombModel());
        this.withRenderLayer(new FillLayer(this));
    }

    public AABB getRenderBoundingBox(BroodWombBlockEntity womb) {
        BlockPos pos = womb.getBlockPos();
        return new AABB(pos.getX() - 0.25D, pos.getY(), pos.getZ() - 0.25D, pos.getX() + 1.25D, pos.getY() + 2.85D, pos.getZ() + 1.25D);
    }

    @Override
    public boolean shouldRenderOffScreen() { return true; }

    @Override
    public RenderType getRenderType(BlockEntityRenderState state, Identifier texture) {
        return RenderTypes.entityTranslucent(texture);
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<BlockEntityRenderState> pass, com.geckolib.renderer.base.BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(pass, snapshots);
        int eggs = pass.getOrDefaultGeckolibData(EGGS, 0);
        for (int egg = 1; egg <= MAX_EGGS; egg++) {
            boolean hidden = egg > eggs;
            snapshots.ifPresent("egg_" + egg, bone -> bone.skipRender(hidden));
        }
    }

    private static final class FillLayer extends GeoRenderLayer<BroodWombBlockEntity, Void, BlockEntityRenderState> {
        private FillLayer(GeoRenderer<BroodWombBlockEntity, Void, BlockEntityRenderState> renderer) { super(renderer); }

        @Override
        public void addRenderData(BroodWombBlockEntity womb, @Nullable Void related, BlockEntityRenderState state, float partialTick) {
            state.addGeckolibData(FILL, womb.renderedProgress(partialTick) * 22F / 16F);
            state.addGeckolibData(EGGS, womb.eggs());
        }

        @Override
        public void submitRenderTask(RenderPassInfo<BlockEntityRenderState> pass, SubmitNodeCollector collector) {
            float fill = pass.getOrDefaultGeckolibData(FILL, 0F);
            if (!pass.willRender() || fill <= 0) { return; }
            PoseStack stack = pass.poseStack();
            Matrix4f inverse = new Matrix4f(pass.getPreRenderMatrixState()).invert();
            collector.order(1).submitCustomGeometry(stack, RenderTypes.entityTranslucent(pass.getOrDefaultGeckolibData(BroodWombModel.HOSTILE, false) ? RED_FILL : GREEN_FILL), (pose, buffer) -> {
                stack.pushPose();
                stack.last().set(pose);
                try {
                    pass.renderPosed(() -> {
                        var clipped = new BroodWombFillConsumer(buffer, inverse, fill, pass.packedOverlay(), pass.renderColor());
                        pass.model().render(pass, clipped, 0xF000F0, pass.packedOverlay(), pass.renderColor());
                        clipped.finish();
                    });
                } finally {
                    stack.popPose();
                }
            });
        }
    }
}
