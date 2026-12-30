package com.craisinlord.antarchy.content.client.ultimatetrial;

import com.craisinlord.antarchy.content.block.ultimatetrial.UltimateOminousItemSpawner;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class UltimateOminousItemSpawnerRenderer extends EntityRenderer<UltimateOminousItemSpawner> {
    private static final float ROTATION_SPEED = 40.0F;
    private static final int TICKS_SCALING = 50;
    private final ItemRenderer itemRenderer;

    public UltimateOminousItemSpawnerRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public ResourceLocation getTextureLocation(UltimateOminousItemSpawner entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(UltimateOminousItemSpawner entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light) {
        ItemStack stack = entity.getItem();
        if (stack.isEmpty()) {
            return;
        }
        poseStack.pushPose();
        if (entity.tickCount <= TICKS_SCALING) {
            float scale = Math.min(entity.tickCount + partialTick, (float) TICKS_SCALING) / TICKS_SCALING;
            poseStack.scale(scale, scale, scale);
        }
        Level level = entity.level();
        float previous = Mth.wrapDegrees((float) ((level.getGameTime() - 1L) % 360L)) * ROTATION_SPEED;
        float current = Mth.wrapDegrees((float) (level.getGameTime() % 360L)) * ROTATION_SPEED;
        poseStack.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partialTick, previous, current)));
        UltimateTrialRendering.renderMultipleFromCount(this.itemRenderer, poseStack, buffer, 15728880, stack, level.random, level);
        poseStack.popPose();
    }
}
