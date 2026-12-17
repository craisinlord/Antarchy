package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageGround;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisIchorLakeFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ConfiguredFeature.class)
public abstract class QueenCageFeatureGuardMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void antarchy$keepOutOfQueenCages(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos pos,
            CallbackInfoReturnable<Boolean> cir) {
        if (!(((ConfiguredFeature<?, ?>) (Object) this).feature() instanceof ThoraxisIchorLakeFeature)
                && QueenCageGround.nearCage(level, pos, QueenCageGround.FEATURE_MARGIN)) {
            cir.setReturnValue(false);
        }
    }
}
