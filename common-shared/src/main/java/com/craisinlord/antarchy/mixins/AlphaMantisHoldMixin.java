package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.entity.AlphaMantisEntity;
import com.craisinlord.antarchy.content.entity.SpringbugEntity;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
public abstract class AlphaMantisHoldMixin {
    @ModifyReturnValue(method = "wantsToStopRiding", at = @At("RETURN"))
    private boolean antarchy$stayInTheClaws(boolean wants) {
        Entity holder = ((Player) (Object) this).getVehicle();
        return wants && !(holder instanceof AlphaMantisEntity) && !(holder instanceof SpringbugEntity);
    }
}
