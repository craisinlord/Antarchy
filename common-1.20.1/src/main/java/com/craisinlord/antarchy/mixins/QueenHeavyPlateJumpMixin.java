package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCagePlates;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class QueenHeavyPlateJumpMixin {
    @Shadow
    protected abstract float getJumpPower();

    @Shadow
    public abstract float getJumpBoostPower();

    @ModifyReturnValue(method = "getJumpPower", at = @At("RETURN"))
    private float antarchy$heldDownJumpPower(float original) {
        return QueenCagePlates.heldDown((LivingEntity) (Object) this) ? this.getJumpBoostPower() : original;
    }

    @Inject(method = "jumpFromGround", at = @At("HEAD"), cancellable = true)
    private void antarchy$heldDownJump(CallbackInfo ci) {
        if (QueenCagePlates.heldDown((LivingEntity) (Object) this) && this.getJumpPower() <= 1.0E-5F) {
            ci.cancel();
        }
    }
}
