package com.craisinlord.antarchy.mixins.client;

import com.craisinlord.antarchy.content.client.renderer.CavarynSkyRenderer;
import com.craisinlord.antarchy.content.client.renderer.ElythiaSkyRenderer;
import com.craisinlord.antarchy.content.client.renderer.ThoraxisUndersideSkyRenderer;
import com.mojang.renderpearl.api.commands.RenderPass;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.dimension.DimensionType;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public abstract class ElythiaSkyMixin {
    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void antarchy$extractAntarchySky(ClientLevel level, float partialTicks, Camera camera, SkyRenderState state, CallbackInfo ci) {
        ThoraxisUndersideSkyRenderer.extract(level, camera, partialTicks, state);
        if (ThoraxisUndersideSkyRenderer.shouldRender(state)) {
            state.skybox = DimensionType.Skybox.OVERWORLD;
        }
        ElythiaSkyRenderer.extract(level, camera, partialTicks, state);
        CavarynSkyRenderer.extract(level, camera, partialTicks, state);
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void antarchy$renderAntarchySky(SkyRenderState state, RenderPass renderPass, Vector4f fogColor, CallbackInfo ci) {
        if (state == null) {
            return;
        }
        if (ThoraxisUndersideSkyRenderer.shouldRender(state)) {
            ci.cancel();
            ThoraxisUndersideSkyRenderer.render(renderPass, state);
        } else if (ElythiaSkyRenderer.shouldRender(state)) {
            ci.cancel();
            ElythiaSkyRenderer.render(renderPass, state);
        } else if (CavarynSkyRenderer.shouldRender(state)) {
            ci.cancel();
            CavarynSkyRenderer.render(renderPass, state);
        }
    }
}
