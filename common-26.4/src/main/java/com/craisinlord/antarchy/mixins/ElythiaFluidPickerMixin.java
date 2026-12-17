package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaAquifer;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaHydrology;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NoiseBasedChunkGenerator.class)
public abstract class ElythiaFluidPickerMixin {
    @ModifyReturnValue(method = "createFluidPicker", at = @At("RETURN"))
    private static Aquifer.FluidPicker antarchy$carryElythiaHydrology(Aquifer.FluidPicker original, NoiseGeneratorSettings settings) {
        for (NoiseGeneratorSettings.DebugFunctionEntry entry : settings.debugFunctions().functions()) {
            if (entry.function() instanceof ElythiaHydrology hydrology) {
                return new ElythiaAquifer.GeneratorFluidPicker(original, hydrology, settings.noiseRouter().chunkSurfaceLevel());
            }
        }
        return original;
    }
}
