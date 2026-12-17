package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageGround;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisIchorLakeFeature;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.FeaturePlacer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FeaturePlacer.class)
public abstract class QueenCageFeatureGuardMixin {
    @WrapOperation(method = "place(Lnet/minecraft/world/level/levelgen/placement/PlacedFeature;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;Z)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/feature/Feature;place(Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean antarchy$keepOutOfQueenCages(Feature feature, WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos pos,
            Operation<Boolean> original) {
        return (feature instanceof ThoraxisIchorLakeFeature || !QueenCageGround.nearCage(level, pos, QueenCageGround.FEATURE_MARGIN))
                && original.call(feature, level, generator, random, pos);
    }
}
