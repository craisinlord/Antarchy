package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.entity.kraken.KrakenWaters;
import it.unimi.dsi.fastutil.objects.Object2DoubleMap;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class KrakenWaterMixin {
    @Shadow
    protected boolean wasTouchingWater;
    @Shadow
    protected boolean wasEyeInWater;
    @Shadow
    protected Object2DoubleMap<TagKey<Fluid>> fluidHeight;

    @Inject(method = "updateSwimming", at = @At("HEAD"), cancellable = true)
    private void antarchy$swimInKrakenWater(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        KrakenWaters.Immersion immersion = KrakenWaters.immerse(self);
        if (immersion == null) {
            return;
        }
        this.wasTouchingWater = true;
        this.wasEyeInWater = immersion.eye();
        this.fluidHeight.put(FluidTags.WATER, Math.max(this.fluidHeight.getDouble(FluidTags.WATER), Math.max(0.05D, immersion.depth())));
        self.resetFallDistance();
        self.clearFire();
        self.setSwimming(self.isSprinting() && !self.isPassenger());
        ci.cancel();
    }
}
