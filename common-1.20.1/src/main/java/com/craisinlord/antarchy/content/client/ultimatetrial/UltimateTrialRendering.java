package com.craisinlord.antarchy.content.client.ultimatetrial;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class UltimateTrialRendering {
    private UltimateTrialRendering() {
    }

    public static void renderEntityInSpawner(float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light, Entity entity,
                                             EntityRenderDispatcher dispatcher, double oSpin, double spin) {
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.0F, 0.5F);
        float scale = 0.53125F;
        float size = Math.max(entity.getBbWidth(), entity.getBbHeight());
        if (size > 1.0D) {
            scale /= size;
        }
        poseStack.translate(0.0F, 0.4F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees((float) Mth.lerp(partialTick, oSpin, spin) * 10.0F));
        poseStack.translate(0.0F, -0.2F, 0.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(-30.0F));
        poseStack.scale(scale, scale, scale);
        dispatcher.render(entity, 0.0D, 0.0D, 0.0D, 0.0F, partialTick, poseStack, buffer, light);
        poseStack.popPose();
    }

    public static long getSeedForItemStack(ItemStack stack) {
        return stack.isEmpty() ? 187 : Item.getId(stack.getItem()) + stack.getDamageValue();
    }

    private static int getRenderedAmount(int count) {
        if (count > 48) {
            return 5;
        }
        if (count > 32) {
            return 4;
        }
        if (count > 16) {
            return 3;
        }
        return count > 1 ? 2 : 1;
    }

    public static void renderMultipleFromCount(ItemRenderer itemRenderer, PoseStack poseStack, MultiBufferSource buffer, int light,
                                               ItemStack stack, RandomSource random, Level level) {
        BakedModel model = itemRenderer.getModel(stack, level, null, 0);
        boolean gui3d = model.isGui3d();
        int amount = getRenderedAmount(stack.getCount());
        float scaleX = model.getTransforms().getTransform(ItemDisplayContext.GROUND).scale.x();
        float scaleY = model.getTransforms().getTransform(ItemDisplayContext.GROUND).scale.y();
        float scaleZ = model.getTransforms().getTransform(ItemDisplayContext.GROUND).scale.z();
        if (!gui3d) {
            float offsetX = -0.0F * (amount - 1) * 0.5F * scaleX;
            float offsetY = -0.0F * (amount - 1) * 0.5F * scaleY;
            float offsetZ = -0.09375F * (amount - 1) * 0.5F * scaleZ;
            poseStack.translate(offsetX, offsetY, offsetZ);
        }
        for (int i = 0; i < amount; i++) {
            poseStack.pushPose();
            if (i > 0) {
                if (gui3d) {
                    float x = (random.nextFloat() * 2.0F - 1.0F) * 0.15F;
                    float y = (random.nextFloat() * 2.0F - 1.0F) * 0.15F;
                    float z = (random.nextFloat() * 2.0F - 1.0F) * 0.15F;
                    poseStack.translate(x, y, z);
                } else {
                    float x = (random.nextFloat() * 2.0F - 1.0F) * 0.15F * 0.5F;
                    float y = (random.nextFloat() * 2.0F - 1.0F) * 0.15F * 0.5F;
                    poseStack.translate(x, y, 0.0F);
                }
            }
            itemRenderer.render(stack, ItemDisplayContext.GROUND, false, poseStack, buffer, light, OverlayTexture.NO_OVERLAY, model);
            poseStack.popPose();
            if (!gui3d) {
                poseStack.translate(0.0F, 0.0F, 0.09375F * scaleZ);
            }
        }
    }
}
