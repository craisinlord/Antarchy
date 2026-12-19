package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.boss.RisingGrowthEntity;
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

public class RisingGrowthRenderer extends EntityRenderer<RisingGrowthEntity> {
    private final Long2IntOpenHashMap lights = new Long2IntOpenHashMap();

    public RisingGrowthRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(RisingGrowthEntity growth, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        float down;
        boolean building = false;
        if (!growth.standing()) {
            down = growth.crumbled(partialTick);
        } else if (!growth.built()) {
            down = 1.0F - growth.risen(partialTick);
            building = down <= 0.0F;
        } else {
            return;
        }
        float sink = down * (growth.height() + Mth.floor(growth.getY()) - growth.bottom());
        BlockRenderDispatcher blocks = Minecraft.getInstance().getBlockRenderer();
        this.lights.clear();
        for (RisingGrowthEntity.Piece piece : growth.shape()) {
            BlockPos pos = piece.pos();
            if (pos.getY() - sink < growth.bottom() - 1.0D) {
                continue;
            }
            if (building && growth.level().getBlockState(pos) == piece.state()) {
                continue;
            }
            int light = this.lights.computeIfAbsent(pos.asLong(), key -> LevelRenderer.getLightColor(growth.level(), pos));
            poseStack.pushPose();
            poseStack.translate(pos.getX() - growth.getX(), pos.getY() - sink - growth.getY(), pos.getZ() - growth.getZ());
            blocks.renderSingleBlock(piece.state(), poseStack, bufferSource, light, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(RisingGrowthEntity growth) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
