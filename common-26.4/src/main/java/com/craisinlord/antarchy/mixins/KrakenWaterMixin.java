package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.entity.kraken.KrakenFluidAccess;
import com.craisinlord.antarchy.content.entity.kraken.KrakenWaters;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityFluidInteraction;
import org.spongepowered.asm.mixin.Final;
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
    @Final
    protected EntityFluidInteraction fluidInteraction;

    @Unique
    private boolean antarchy$inKrakenWater;
    @Unique
    private boolean antarchy$eyeInKrakenWater;

    @Inject(method = "updateFluidInteraction", at = @At("HEAD"))
    private void antarchy$leaveKrakenWater(CallbackInfoReturnable<Boolean> cir) {
        this.antarchy$inKrakenWater = false;
        this.antarchy$eyeInKrakenWater = false;
    }

    @Inject(method = "updateSwimming", at = @At("HEAD"), cancellable = true)
    private void antarchy$swimInKrakenWater(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        KrakenWaters.Immersion immersion = KrakenWaters.immerse(self);
        if (immersion == null) {
            return;
        }
        this.antarchy$inKrakenWater = true;
        this.antarchy$eyeInKrakenWater = immersion.eye();
        ((KrakenFluidAccess) this.fluidInteraction).antarchy$fillWater(Math.max(0.05D, immersion.depth()));
        self.resetFallDistance();
        self.clearFire();
        self.setSwimming(self.isSprinting() && !self.isPassenger());
        ci.cancel();
    }

    @ModifyReturnValue(method = "isUnderWater", at = @At("RETURN"))
    private boolean antarchy$eyeInKrakenWater(boolean under) {
        return this.antarchy$inKrakenWater ? this.antarchy$eyeInKrakenWater : under;
    }
}
