package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.entity.kraken.KrakenWaters;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class KrakenSwimMixin {
    @Shadow
    protected boolean wasUnderwater;

    @Inject(method = "updateIsUnderwater", at = @At("RETURN"), cancellable = true)
    private void antarchy$eyesInKrakenWater(CallbackInfoReturnable<Boolean> cir) {
        if (!this.wasUnderwater && KrakenWaters.coversEyes((Player) (Object) this)) {
            this.wasUnderwater = true;
            cir.setReturnValue(true);
        }
    }
}
