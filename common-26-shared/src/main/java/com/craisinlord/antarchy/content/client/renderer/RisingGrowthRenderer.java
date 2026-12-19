package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.boss.RisingGrowthEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;

public class RisingGrowthRenderer extends EntityRenderer<RisingGrowthEntity, RisingGrowthRenderer.GrowthRenderState> {
    private final BlockModelResolver blockModelResolver;

    public RisingGrowthRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
        this.blockModelResolver = context.getBlockModelResolver();
    }

    @Override
    public GrowthRenderState createRenderState() {
        return new GrowthRenderState();
    }

    @Override
    protected boolean affectedByCulling(RisingGrowthEntity growth) {
        return false;
    }

    @Override
    public void extractRenderState(RisingGrowthEntity growth, GrowthRenderState state, float partialTick) {
        super.extractRenderState(growth, state, partialTick);
        float down;
        boolean building = false;
        if (!growth.standing()) {
            down = growth.crumbled(partialTick);
        } else if (!growth.built()) {
            down = 1.0F - growth.risen(partialTick);
            building = down <= 0.0F;
        } else {
            state.pieces = List.of();
            return;
        }
        double sink = down * (growth.height() + Mth.floor(growth.getY()) - growth.bottom());
        List<PieceRenderState> pieces = new ArrayList<>();
        for (RisingGrowthEntity.Piece piece : growth.shape()) {
            BlockPos pos = piece.pos();
            if (pos.getY() - sink < growth.bottom() - 1.0D) {
                continue;
            }
            if (building && growth.level().getBlockState(pos) == piece.state()) {
                continue;
            }
            BlockModelRenderState model = new BlockModelRenderState();
            this.blockModelResolver.update(model, piece.state(), BlockDisplayContext.create());
            int light = LightCoordsUtil.pack(growth.level().getBrightness(LightLayer.BLOCK, pos), growth.level().getBrightness(LightLayer.SKY, pos));
            pieces.add(new PieceRenderState(pos.getX() - growth.getX(), pos.getY() - sink - growth.getY(), pos.getZ() - growth.getZ(), light, model));
        }
        state.pieces = List.copyOf(pieces);
    }

    @Override
    public void submit(GrowthRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        for (PieceRenderState piece : state.pieces) {
            poseStack.pushPose();
            poseStack.translate(piece.x, piece.y, piece.z);
            piece.model.submit(poseStack, collector, piece.light, OverlayTexture.NO_OVERLAY, state.outlineColor);
            poseStack.popPose();
        }
    }

    public static final class GrowthRenderState extends EntityRenderState {
        private List<PieceRenderState> pieces = List.of();
    }

    private record PieceRenderState(double x, double y, double z, int light, BlockModelRenderState model) {
    }
}
