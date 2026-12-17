package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.entity.kraken.KrakenWaters;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class KrakenWaterMixin {
    @Shadow
    protected boolean wasTouchingWater;
    @Shadow
    protected boolean wasEyeInWater;

    @Unique
    private double antarchy$krakenDepth;

    @Inject(method = "updateFluidInteraction", at = @At("HEAD"))
    private void antarchy$leaveKrakenWater(CallbackInfoReturnable<Boolean> cir) {
        this.antarchy$krakenDepth = 0.0D;
    }

    @Inject(method = "updateSwimming", at = @At("HEAD"), cancellable = true)
    private void antarchy$swimInKrakenWater(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        KrakenWaters.Immersion immersion = KrakenWaters.immerse(self);
        if (immersion == null) {
            return;
        }
        this.wasTouchingWater = true;
        this.wasEyeInWater = immersion.eye();
        this.antarchy$krakenDepth = Math.max(0.05D, immersion.depth());
        self.resetFallDistance();
        self.clearFire();
        self.setSwimming(self.isSprinting() && !self.isPassenger());
        ci.cancel();
    }

    @ModifyReturnValue(method = "getFluidHeight(Lnet/minecraft/tags/TagKey;)D", at = @At("RETURN"))
    private double antarchy$krakenWaterHeight(double height, TagKey<Fluid> fluid) {
        return this.antarchy$krakenDepth > height && Fluids.WATER.defaultFluidState().is(fluid) ? this.antarchy$krakenDepth : height;
    }
}
