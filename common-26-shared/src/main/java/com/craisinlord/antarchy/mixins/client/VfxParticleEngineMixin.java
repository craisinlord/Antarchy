package com.craisinlord.antarchy.mixins.client;

import com.craisinlord.antarchy.content.client.vfx.VfxParticleGroup;
import com.craisinlord.antarchy.content.client.vfx.VfxParticleTypes;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.ParticlesRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleEngine.class)
abstract class VfxParticleEngineMixin {
    @Shadow
    @Final
    private Map<ParticleRenderType, ParticleGroup<?>> particles;

    @Inject(method = "createParticleGroup", at = @At("HEAD"), cancellable = true)
    private void antarchy$createVfxGroup(ParticleRenderType type, CallbackInfoReturnable<ParticleGroup<?>> callback) {
        if (type.equals(VfxParticleTypes.GROUP)) {
            callback.setReturnValue(new VfxParticleGroup((ParticleEngine) (Object) this));
        }
    }

    @Inject(method = "extract", at = @At("TAIL"))
    private void antarchy$extractVfx(ParticlesRenderState state, Frustum frustum, Camera camera, float partialTick, CallbackInfo callback) {
        ParticleGroup<?> group = this.particles.get(VfxParticleTypes.GROUP);
        if (group != null && !group.isEmpty()) {
            state.add(group.extractRenderState(frustum, camera, partialTick));
        }
    }
}
