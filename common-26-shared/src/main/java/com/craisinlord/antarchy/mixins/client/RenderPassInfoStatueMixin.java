package com.craisinlord.antarchy.mixins.client;

import com.craisinlord.antarchy.content.client.renderer.StatueGeckoPoses;
import com.geckolib.renderer.base.RenderPassInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = RenderPassInfo.class, remap = false)
public abstract class RenderPassInfoStatueMixin {
    @Inject(method = "create", require = 0, at = @At("RETURN"))
    private static void antarchy$applyStatuePose(CallbackInfoReturnable<RenderPassInfo<?>> cir) {
        StatueGeckoPoses.attach(cir.getReturnValue());
    }
}
