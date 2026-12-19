package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.Antarchy;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = Aquifer.NoiseBasedAquifer.class, priority = 1500)
public abstract class AquiferSubstanceGuardMixin {
    @Unique
    private static boolean antarchy$warned;

    @WrapMethod(method = "computeSubstance")
    private BlockState antarchy$solidOnGridOverflow(DensityFunction.FunctionContext context, double density,
                                                   Operation<BlockState> original) {
        try {
            return original.call(context, density);
        } catch (ArrayIndexOutOfBoundsException e) {
            if (!antarchy$warned) {
                antarchy$warned = true;
                Antarchy.LOGGER.warn("Aquifer lookup went out of bounds, only logging this once", e);
            }
            return null;
        }
    }
}
