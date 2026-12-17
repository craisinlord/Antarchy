package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.entity.swarm.AntWaveRide;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class AntWavePlayerMixin {
    @Unique
    private static final float ANTARCHY$WAVE_HUNGER = 0.3F;

    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void antarchy$rideAntWave(Vec3 input, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (self.level().isClientSide() && self.isLocalPlayer() && AntWaveRide.travel(self, input)) {
            ci.cancel();
        }
    }

    @ModifyVariable(method = "causeFoodExhaustion", at = @At("HEAD"), argsOnly = true)
    private float antarchy$antsDoTheRunning(float exhaustion) {
        return AntWaveRide.under((Player) (Object) this) != null ? exhaustion * ANTARCHY$WAVE_HUNGER : exhaustion;
    }
}
