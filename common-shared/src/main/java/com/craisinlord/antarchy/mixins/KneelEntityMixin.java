package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.effect.KneelAccess;
import com.craisinlord.antarchy.content.effect.KneelFlag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class KneelEntityMixin implements KneelAccess {
    @Unique
    private static final float ANTARCHY_KNEEL_DOWN = 0.34F;
    @Unique
    private static final float ANTARCHY_KNEEL_UP = 0.125F;
    @Unique
    private static final double ANTARCHY_KNEEL_PULL = -0.5D;

    @Unique
    private int antarchy$kneelTicks;
    @Unique
    private float antarchy$kneel;
    @Unique
    private float antarchy$lastKneel;

    @Inject(method = "tick", at = @At("HEAD"))
    private void antarchy$tickKneel(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide()) {
            this.antarchy$lastKneel = this.antarchy$kneel;
            boolean kneeling = ((KneelFlag) self).antarchy$isKneeling() && self.isAlive();
            this.antarchy$kneel = Math.max(0.0F, Math.min(1.0F, this.antarchy$kneel + (kneeling ? ANTARCHY_KNEEL_DOWN : -ANTARCHY_KNEEL_UP)));
            return;
        }
        if (this.antarchy$kneelTicks <= 0) {
            return;
        }
        if (--this.antarchy$kneelTicks == 0) {
            ((KneelFlag) self).antarchy$setKneeling(false);
        } else if (!self.isPassenger()) {
            double fall = self.noPhysics ? 0.0D : Math.min(self.getDeltaMovement().y, ANTARCHY_KNEEL_PULL);
            self.setDeltaMovement(0.0D, fall, 0.0D);
        }
    }

    @Inject(method = "isImmobile", at = @At("HEAD"), cancellable = true)
    private void antarchy$stayKneeling(CallbackInfoReturnable<Boolean> cir) {
        if (this.antarchy$kneelTicks > 0) {
            cir.setReturnValue(true);
        }
    }

    @Override
    public void antarchy$kneel(int ticks) {
        this.antarchy$kneelTicks = ticks;
        ((KneelFlag) this).antarchy$setKneeling(ticks > 0);
    }

    @Override
    public float antarchy$kneelAmount(float partialTick) {
        return Mth.lerp(partialTick, this.antarchy$lastKneel, this.antarchy$kneel);
    }
}
