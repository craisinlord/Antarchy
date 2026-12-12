package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.block.entity.BroodWombBlockEntity;
import com.craisinlord.antarchy.content.client.model.BroodWombModel;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

public final class BroodWombRenderer extends GeoBlockRenderer<BroodWombBlockEntity, BlockEntityRenderState> {
    private static final DataTicket<Float> FILL = DataTicket.create("antarchy_womb_fill", Float.class);
    private static final DataTicket<Boolean> ELDER = DataTicket.create("antarchy_womb_green", Boolean.class);
    private static final Identifier FILL_TEXTURE = Antarchy.id("textures/block/brood_womb_ready.png");

    public BroodWombRenderer(BlockEntityRendererProvider.Context context) {
        super(context, new BroodWombModel());
        this.withRenderLayer(new FillLayer(this));
    }

    @Override
    public boolean shouldRenderOffScreen() { return true; }

    @Override
    public RenderType getRenderType(BlockEntityRenderState state, Identifier texture) {
        return RenderTypes.entityTranslucent(texture);
    }

    private static final class FillLayer extends GeoRenderLayer<BroodWombBlockEntity, Void, BlockEntityRenderState> {
        private FillLayer(GeoRenderer<BroodWombBlockEntity, Void, BlockEntityRenderState> renderer) { super(renderer); }

        @Override
        public void addRenderData(BroodWombBlockEntity womb, @Nullable Void related, BlockEntityRenderState state, float partialTick) {
            state.addGeckolibData(FILL, womb.renderedProgress(partialTick) * 22F / 16F);
            state.addGeckolibData(ELDER, BroodWombTextures.elder(womb));
        }

        @Override
        public void submitRenderTask(RenderPassInfo<BlockEntityRenderState> pass, SubmitNodeCollector collector) {
            float fill = pass.getOrDefaultGeckolibData(FILL, 0F);
            if (!pass.willRender() || fill <= 0) { return; }
            PoseStack stack = pass.poseStack();
            Matrix4f inverse = new Matrix4f(pass.getPreRenderMatrixState()).invert();
            collector.order(1).submitCustomGeometry(stack, RenderTypes.entityTranslucent(pass.getOrDefaultGeckolibData(ELDER, false) ? BroodWombTextures.texture(true) : FILL_TEXTURE), (pose, buffer) -> {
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
