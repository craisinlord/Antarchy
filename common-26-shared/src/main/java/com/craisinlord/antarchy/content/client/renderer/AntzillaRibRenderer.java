package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.antzilla.AntzillaRibEntity;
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

public class AntzillaRibRenderer extends EntityRenderer<AntzillaRibEntity, AntzillaRibRenderer.RibRenderState> {
    private final BlockModelResolver blockModelResolver;

    public AntzillaRibRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
        this.blockModelResolver = context.getBlockModelResolver();
    }

    @Override
    public RibRenderState createRenderState() {
        return new RibRenderState();
    }

    @Override
    protected boolean affectedByCulling(AntzillaRibEntity rib) {
        return false;
    }

    @Override
    public void extractRenderState(AntzillaRibEntity rib, RibRenderState state, float partialTick) {
        super.extractRenderState(rib, state, partialTick);
        float down;
        boolean building = false;
        if (!rib.standing()) {
            down = rib.crumbled(partialTick);
        } else if (!rib.built()) {
            down = 1.0F - rib.risen(partialTick);
            building = down <= 0.0F;
        } else {
            state.pieces = List.of();
            return;
        }
        double sink = down * (rib.height() + Mth.floor(rib.getY()) - rib.bottom());
        List<PieceRenderState> pieces = new ArrayList<>();
        for (AntzillaRibEntity.Piece piece : rib.shape()) {
            BlockPos pos = piece.pos();
            if (pos.getY() - sink < rib.bottom() - 1.0D) {
                continue;
            }
            if (building && rib.level().getBlockState(pos) == piece.state()) {
                continue;
            }
            BlockModelRenderState model = new BlockModelRenderState();
            this.blockModelResolver.update(model, piece.state(), BlockDisplayContext.create());
            int light = LightCoordsUtil.pack(rib.level().getBrightness(LightLayer.BLOCK, pos), rib.level().getBrightness(LightLayer.SKY, pos));
            pieces.add(new PieceRenderState(pos.getX() - rib.getX(), pos.getY() - sink - rib.getY(), pos.getZ() - rib.getZ(), light, model));
        }
        state.pieces = List.copyOf(pieces);
    }

    @Override
    public void submit(RibRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        for (PieceRenderState piece : state.pieces) {
            poseStack.pushPose();
            poseStack.translate(piece.x, piece.y, piece.z);
            piece.model.submit(poseStack, collector, piece.light, OverlayTexture.NO_OVERLAY, state.outlineColor);
            poseStack.popPose();
        }
    }

    public static final class RibRenderState extends EntityRenderState {
        private List<PieceRenderState> pieces = List.of();
    }

    private record PieceRenderState(double x, double y, double z, int light, BlockModelRenderState model) {
    }
}
