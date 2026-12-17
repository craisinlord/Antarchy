package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.antzilla.AntzillaRibEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class AntzillaRibRenderer extends EntityRenderer<AntzillaRibEntity> {
    private final Long2IntOpenHashMap lights = new Long2IntOpenHashMap();

    public AntzillaRibRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(AntzillaRibEntity rib, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        float down;
        boolean building = false;
        if (!rib.standing()) {
            down = rib.crumbled(partialTick);
        } else if (!rib.built()) {
            down = 1.0F - rib.risen(partialTick);
            building = down <= 0.0F;
        } else {
            return;
        }
        float sink = down * (rib.height() + Mth.floor(rib.getY()) - rib.bottom());
        BlockRenderDispatcher blocks = Minecraft.getInstance().getBlockRenderer();
        this.lights.clear();
        for (AntzillaRibEntity.Piece piece : rib.shape()) {
            BlockPos pos = piece.pos();
            if (pos.getY() - sink < rib.bottom() - 1.0D) {
                continue;
            }
            if (building && rib.level().getBlockState(pos) == piece.state()) {
                continue;
            }
            int light = this.lights.computeIfAbsent(pos.asLong(), key -> LevelRenderer.getLightColor(rib.level(), pos));
            poseStack.pushPose();
            poseStack.translate(pos.getX() - rib.getX(), pos.getY() - sink - rib.getY(), pos.getZ() - rib.getZ());
            blocks.renderSingleBlock(piece.state(), poseStack, bufferSource, light, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(AntzillaRibEntity rib) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
