package com.craisinlord.antarchy.content.worldgen.cavaryn;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.block.entity.CrystallizedAmberBlockEntity;
import com.mojang.serialization.Codec;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public final class CrystallizedAmberLumpFeature extends Feature<NoneFeatureConfiguration> {
    private static final ResourceLocation AMBER_ID = ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "crystallized_amber");
    private static final CavarynBlockSet HOST = new CavarynBlockSet(Set.of(
            ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "myrmite"),
            ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "broodstone")
    ));
    private static final int SEARCH_ATTEMPTS = 24;
    private static final int MIN_SIZE = 5;
    private static final int MAX_SIZE = 12;

    public CrystallizedAmberLumpFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (!AntarchySettings.fossilsEnabled()) {
            return false;
        }
        Block amber = BuiltInRegistries.BLOCK.getOptional(AMBER_ID).orElse(null);
        if (amber == null) {
            return false;
        }
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
        BlockPos seed = null;
        for (int attempt = 0; attempt < SEARCH_ATTEMPTS && seed == null; attempt++) {
            probe.set(origin.getX() + random.nextInt(8) - random.nextInt(8), origin.getY() + random.nextInt(6) - random.nextInt(6), origin.getZ() + random.nextInt(8) - random.nextInt(8));
            if (HOST.contains(level.getBlockState(probe)) && exposed(level, probe)) {
                seed = probe.immutable();
            }
        }
        if (seed == null) {
            return false;
        }
        int size = MIN_SIZE + random.nextInt(MAX_SIZE - MIN_SIZE + 1);
        BlockPos cursor = seed;
        int placed = 0;
        for (int step = 0; step < size * 4 && placed < size; step++) {
            if (HOST.contains(level.getBlockState(cursor))) {
                level.setBlock(cursor, amber.defaultBlockState(), 2);
                if (level.getBlockEntity(cursor) instanceof CrystallizedAmberBlockEntity entity) {
                    entity.markNatural();
                }
                placed++;
            }
            BlockPos next = cursor.relative(Direction.getRandom(random));
            if (next.distManhattan(seed) <= 4) {
                cursor = next;
            }
        }
        return placed > 0;
    }

    private static boolean exposed(WorldGenLevel level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            if (level.getBlockState(pos.relative(direction)).isAir()) {
                return true;
            }
        }
        return false;
    }
}
