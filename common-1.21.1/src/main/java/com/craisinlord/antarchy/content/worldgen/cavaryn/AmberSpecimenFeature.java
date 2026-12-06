package com.craisinlord.antarchy.content.worldgen.cavaryn;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.block.entity.CrystallizedAmberBlockEntity;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public final class AmberSpecimenFeature extends Feature<NoneFeatureConfiguration> {
    private static final ResourceLocation AMBER_ID = ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "crystallized_amber");
    private static final CavarynBlockSet HOST = new CavarynBlockSet(Set.of(
            ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "myrmite"),
            ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "broodstone")
    ));
    private static final List<Specimen> SPECIMENS = List.of(
            new Specimen("crawling_blight", 4),
            new Specimen("skulking_fright", 4),
            new Specimen("spit_bug", 2),
            new Specimen("mantis", 1)
    );
    private static final int SEARCH_ATTEMPTS = 32;
    private static final float MIN_FILL = 0.75F;

    public AmberSpecimenFeature(Codec<NoneFeatureConfiguration> codec) {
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
        EntityType<?> type = pick(random);
        if (type == null) {
            return false;
        }
        SpawnEggItem egg = SpawnEggItem.byId(type);
        if (egg == null) {
            return false;
        }
        Vec3i size = new Vec3i(
                Math.max(1, Mth.ceil(type.getWidth())),
                Math.max(1, Mth.ceil(type.getHeight())),
                Math.max(1, Mth.ceil(type.getWidth())));
        BlockPos origin = context.origin();
        BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
        for (int attempt = 0; attempt < SEARCH_ATTEMPTS; attempt++) {
            probe.set(origin.getX() + random.nextInt(8) - random.nextInt(8), origin.getY() + random.nextInt(8) - random.nextInt(8), origin.getZ() + random.nextInt(8) - random.nextInt(8));
            if (!HOST.contains(level.getBlockState(probe))) {
                continue;
            }
            Direction open = openSide(level, probe, random);
            if (open == null) {
                continue;
            }
            BlockPos corner = corner(probe, open, size, random);
            List<BlockPos> members = hostBlocks(level, corner, size);
            if (members.size() < size.getX() * size.getY() * size.getZ() * MIN_FILL) {
                continue;
            }
            ItemStack stack = new ItemStack(egg);
            float yaw = random.nextFloat() * 360.0F;
            for (BlockPos member : members) {
                level.setBlock(member, amber.defaultBlockState(), Block.UPDATE_CLIENTS);
                if (level.getBlockEntity(member) instanceof CrystallizedAmberBlockEntity entity) {
                    entity.markSpecimen(corner, size, members.size(), stack, yaw);
                }
            }
            return true;
        }
        return false;
    }

    private static EntityType<?> pick(RandomSource random) {
        int total = 0;
        for (Specimen specimen : SPECIMENS) {
            total += specimen.weight();
        }
        int roll = random.nextInt(total);
        for (Specimen specimen : SPECIMENS) {
            roll -= specimen.weight();
            if (roll < 0) {
                return BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, specimen.id())).orElse(null);
            }
        }
        return null;
    }

    private static Direction openSide(WorldGenLevel level, BlockPos pos, RandomSource random) {
        List<Direction> open = new ArrayList<>();
        for (Direction direction : Direction.values()) {
            if (level.getBlockState(pos.relative(direction)).isAir()) {
                open.add(direction);
            }
        }
        return open.isEmpty() ? null : open.get(random.nextInt(open.size()));
    }

    private static BlockPos corner(BlockPos seed, Direction open, Vec3i size, RandomSource random) {
        int x = seed.getX() - random.nextInt(size.getX());
        int y = seed.getY() - random.nextInt(size.getY());
        int z = seed.getZ() - random.nextInt(size.getZ());
        switch (open) {
            case EAST -> x = seed.getX() - size.getX() + 1;
            case WEST -> x = seed.getX();
            case UP -> y = seed.getY() - size.getY() + 1;
            case DOWN -> y = seed.getY();
            case SOUTH -> z = seed.getZ() - size.getZ() + 1;
            case NORTH -> z = seed.getZ();
        }
        return new BlockPos(x, y, z);
    }

    private static List<BlockPos> hostBlocks(WorldGenLevel level, BlockPos corner, Vec3i size) {
        List<BlockPos> blocks = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = 0; x < size.getX(); x++) {
            for (int y = 0; y < size.getY(); y++) {
                for (int z = 0; z < size.getZ(); z++) {
                    cursor.setWithOffset(corner, x, y, z);
                    if (HOST.contains(level.getBlockState(cursor))) {
                        blocks.add(cursor.immutable());
                    }
                }
            }
        }
        return blocks;
    }

    private record Specimen(String id, int weight) {
    }
}
