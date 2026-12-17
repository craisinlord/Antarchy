package com.craisinlord.antarchy.mixins.client;

import com.craisinlord.antarchy.content.client.KneelRenderState;
import com.craisinlord.antarchy.content.effect.KneelAccess;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public abstract class KneelRenderStateExtractMixin {
    @Inject(
            method = "createRenderState(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;",
            at = @At("RETURN")
    )
    private void antarchy$extractKneel(Entity entity, float partialTick, CallbackInfoReturnable<EntityRenderState> cir) {
        if (!(cir.getReturnValue() instanceof KneelRenderState state)) {
            return;
        }
        float amount = entity instanceof KneelAccess access ? access.antarchy$kneelAmount(partialTick) : 0.0F;
        float yaw = amount > 0.0F && entity instanceof LivingEntity living
                ? Mth.rotLerp(partialTick, living.yBodyRotO, living.yBodyRot) : 0.0F;
        state.antarchy$setKneel(amount, yaw);
    }
}
