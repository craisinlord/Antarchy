package com.craisinlord.antarchy.content.client.ultimatetrial;

import com.craisinlord.antarchy.content.block.ultimatetrial.UltimateVaultBlockEntity;
import com.craisinlord.antarchy.content.block.ultimatetrial.UltimateVaultClientData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class UltimateVaultRenderer implements BlockEntityRenderer<UltimateVaultBlockEntity> {
    private final ItemRenderer itemRenderer;
    private final RandomSource random = RandomSource.create();

    public UltimateVaultRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(UltimateVaultBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light, int overlay) {
        if (!UltimateVaultBlockEntity.Client.shouldDisplayActiveEffects(blockEntity.getSharedData())) {
            return;
        }
        Level level = blockEntity.getLevel();
        if (level == null) {
            return;
        }
        ItemStack stack = blockEntity.getSharedData().getDisplayItem();
        if (stack.isEmpty()) {
            return;
        }
        this.random.setSeed(UltimateTrialRendering.getSeedForItemStack(stack));
        UltimateVaultClientData clientData = blockEntity.getClientData();
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.4F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partialTick, clientData.previousSpin(), clientData.currentSpin())));
        UltimateTrialRendering.renderMultipleFromCount(this.itemRenderer, poseStack, buffer, light, stack, this.random, level);
        poseStack.popPose();
    }
}
