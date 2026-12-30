package com.craisinlord.antarchy.mixins.client;

import com.craisinlord.antarchy.content.client.renderer.StatueStoneTextures;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.renderer.texture.TextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TextureManager.class)
public abstract class StatueTextureReloadMixin {
    @Inject(method = "reload", at = @At("HEAD"))
    private void antarchy$forgetStatueTextures(CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        StatueStoneTextures.forget();
    }
}
