package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.entity.AlphaMantisEntity;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
public abstract class AlphaMantisHoldMixin {
    @ModifyReturnValue(method = "wantsToStopRiding", at = @At("RETURN"))
    private boolean antarchy$stayInTheClaws(boolean wants) {
        return wants && !(((Player) (Object) this).getVehicle() instanceof AlphaMantisEntity);
    }
}
