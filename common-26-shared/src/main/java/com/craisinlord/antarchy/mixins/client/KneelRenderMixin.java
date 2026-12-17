package com.craisinlord.antarchy.mixins.client;

import com.craisinlord.antarchy.content.client.KneelPose;
import com.craisinlord.antarchy.content.client.KneelRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
public abstract class KneelRenderMixin {
    @Inject(method = "submit", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V"))
    private void antarchy$startKneel(EntityRenderState state, CameraRenderState camera, double x, double y, double z,
            PoseStack poseStack, SubmitNodeCollector collector, CallbackInfo ci) {
        KneelRenderState kneel = (KneelRenderState) state;
        if (kneel.antarchy$kneelAmount() > 0.0F) {
            poseStack.pushPose();
            KneelPose.apply(poseStack, kneel.antarchy$kneelAmount(), kneel.antarchy$kneelYaw(), state.boundingBoxHeight);
        }
    }

    @Inject(method = "submit", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", shift = At.Shift.AFTER))
    private void antarchy$endKneel(EntityRenderState state, CameraRenderState camera, double x, double y, double z,
            PoseStack poseStack, SubmitNodeCollector collector, CallbackInfo ci) {
        if (((KneelRenderState) state).antarchy$kneelAmount() > 0.0F) {
            poseStack.popPose();
        }
    }
}
