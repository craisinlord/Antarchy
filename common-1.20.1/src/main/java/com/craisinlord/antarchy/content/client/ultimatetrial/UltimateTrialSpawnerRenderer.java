package com.craisinlord.antarchy.content.client.ultimatetrial;

import com.craisinlord.antarchy.content.block.ultimatetrial.UltimateTrialSpawner;
import com.craisinlord.antarchy.content.block.ultimatetrial.UltimateTrialSpawnerBlockEntity;
import com.craisinlord.antarchy.content.block.ultimatetrial.UltimateTrialSpawnerData;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

public class UltimateTrialSpawnerRenderer implements BlockEntityRenderer<UltimateTrialSpawnerBlockEntity> {
    private final EntityRenderDispatcher entityRenderer;

    public UltimateTrialSpawnerRenderer(BlockEntityRendererProvider.Context context) {
        this.entityRenderer = context.getEntityRenderer();
    }

    @Override
    public void render(UltimateTrialSpawnerBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light, int overlay) {
        Level level = blockEntity.getLevel();
        if (level == null) {
            return;
        }
        UltimateTrialSpawner spawner = blockEntity.getTrialSpawner();
        UltimateTrialSpawnerData data = spawner.getData();
        Entity entity = data.getOrCreateDisplayEntity(spawner, level, spawner.getState());
        if (entity != null) {
            UltimateTrialRendering.renderEntityInSpawner(partialTick, poseStack, buffer, light, entity, this.entityRenderer, data.getOSpin(), data.getSpin());
        }
    }
}
