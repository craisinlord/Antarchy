package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.block.ultimatetrial.UltimateTrialSpawner;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.monster.Monster;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Monster.class)
public abstract class MonsterUltimateTrialLightMixin {
    @ModifyReturnValue(method = "isDarkEnoughToSpawn", require = 0, at = @At("RETURN"))
    private static boolean antarchy$ultimateTrialIgnoresLight(boolean original) {
        return original || UltimateTrialSpawner.isCheckingSpawnRules();
    }
}
