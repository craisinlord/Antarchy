package com.craisinlord.antarchy.mixins.client;

import com.craisinlord.antarchy.content.client.KneelPose;
import com.craisinlord.antarchy.content.effect.KneelAccess;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
public abstract class KneelRenderMixin {
    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void antarchy$startKneel(Entity entity, double x, double y, double z, float yaw, float partialTick,
            PoseStack poseStack, MultiBufferSource buffers, int light, CallbackInfo ci) {
        float amount = antarchy$amount(entity, partialTick);
        if (amount > 0.0F && entity instanceof LivingEntity living) {
            poseStack.pushPose();
            KneelPose.apply(poseStack, amount, Mth.rotLerp(partialTick, living.yBodyRotO, living.yBodyRot), living.getBbHeight());
        }
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", shift = At.Shift.AFTER))
    private void antarchy$endKneel(Entity entity, double x, double y, double z, float yaw, float partialTick,
            PoseStack poseStack, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (antarchy$amount(entity, partialTick) > 0.0F) {
            poseStack.popPose();
        }
    }

    @Unique
    private static float antarchy$amount(Entity entity, float partialTick) {
        return entity instanceof KneelAccess access ? access.antarchy$kneelAmount(partialTick) : 0.0F;
    }
}
