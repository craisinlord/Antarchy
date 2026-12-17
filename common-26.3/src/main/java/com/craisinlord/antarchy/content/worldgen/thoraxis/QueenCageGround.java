package com.craisinlord.antarchy.content.worldgen.thoraxis;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import com.craisinlord.antarchy.content.AntarchyObjects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

public final class QueenCageGround {
    public static final int RING = 24;
    public static final int FEATURE_MARGIN = 28;
    private static final int TOP_CLEAR = 100;
    private static final int UNDER_CLEAR = 76;
    private static final int FLAT = 5;
    private static final int TOP_RIM = 6;
    private static final int UNDER_RIM = 31;
    private static final int LAKE_SURFACE = 8;
    private static final int OPEN_AIR = 6;
    private static final int HEADROOM = 12;

    private QueenCageGround() {
    }

    public static int outside(QueenCageLayout cage, int x, int z) {
        return Math.min(outsideThrone(cage, x, z), outsideCrown(cage, x, z));
    }

    public static int outsideThrone(QueenCageLayout cage, int x, int z) {
        double across = Math.abs(x - cage.centerX() + 0.5D);
        double south = z - cage.centerZ() + 0.5D;
        double castle = Math.max(across - 70.0D, Math.max(south - 70.0D, -south - 104.0D));
        double gateStairs = Math.max(across - 9.0D, south - 77.0D);
        return Mth.ceil(Math.min(castle, Math.max(gateStairs, -south)));
    }

    public static int outsideCrown(QueenCageLayout cage, int x, int z) {
        double across = Math.abs(x - cage.centerX() + 0.5D);
        double along = Math.abs(z - cage.centerZ() + 0.5D);
        double wall = Math.max(Math.max(across, along), (across + along) * Math.sqrt(2.0D) * 0.5D) - 67.0D;
        double stairs = Math.max(Math.min(across, along) - 38.0D, Math.max(across, along) - 72.0D);
        return Mth.ceil(Math.min(wall, stairs));
    }

    public static boolean nearCage(WorldGenLevel level, BlockPos pos, int margin) {
        return nearCage(nearbyCages(level), pos.getX(), pos.getZ(), margin);
    }

    static boolean nearCage(List<QueenCageLayout> cages, int x, int z, int margin) {
        for (QueenCageLayout cage : cages) {
            if (outside(cage, x, z) <= margin) {
                return true;
            }
        }
        return false;
    }

    static List<QueenCageLayout> nearbyCages(WorldGenLevel level) {
        if (!(level instanceof WorldGenRegion region) || !ThoraxisUndersideManager.isThoraxis(region.getLevel())) {
            return List.of();
        }
        Structure structure = region.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(QueenCageStructure.KEY).map(holder -> holder.value()).orElse(null);
        if (structure == null) {
            return List.of();
        }
        ChunkPos center = region.getCenter();
        LongOpenHashSet seen = null;
        List<QueenCageLayout> cages = List.of();
        for (int x = center.x() - 1; x <= center.x() + 1; x++) {
            for (int z = center.z() - 1; z <= center.z() + 1; z++) {
                for (long reference : region.getChunk(x, z, ChunkStatus.STRUCTURE_REFERENCES).getReferencesForStructure(structure)) {
                    if (seen == null) {
                        seen = new LongOpenHashSet();
                        cages = new ArrayList<>();
                    }
                    if (!seen.add(reference)) {
                        continue;
                    }
                    ChunkPos origin = new ChunkPos((int) reference, (int) (reference >>> 32));
                    if (Math.max(Math.abs(origin.x() - center.x()), Math.abs(origin.z() - center.z())) > ChunkStatus.MAX_STRUCTURE_DISTANCE) {
                        continue;
                    }
                    StructureStart start = region.getChunk(origin.x(), origin.z(), ChunkStatus.STRUCTURE_STARTS).getStartForStructure(structure);
                    QueenCageLayout cage = start == null ? null : QueenCageStructure.cageOf(start);
                    if (cage != null) {
                        cages.add(cage);
                    }
                }
            }
        }
        return cages;
    }

    public static BoundingBox bounds(QueenCageLayout cage) {
        return new BoundingBox(cage.centerX() - 75, -1 - UNDER_CLEAR, cage.centerZ() - 104, cage.centerX() + 74, TOP_CLEAR,
                cage.centerZ() + 76).inflatedBy(RING, 0, RING);
    }

    public static void prepare(WorldGenLevel level, QueenCageLayout cage, BoundingBox area) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BoundingBox bounds = bounds(cage);
        for (int x = Math.max(area.minX(), bounds.minX()); x <= Math.min(area.maxX(), bounds.maxX()); x++) {
            for (int z = Math.max(area.minZ(), bounds.minZ()); z <= Math.min(area.maxZ(), bounds.maxZ()); z++) {
                int throne = outsideThrone(cage, x, z);
                int crown = outsideCrown(cage, x, z);
                if (Math.min(throne, crown) > RING) {
                    continue;
                }
                fill(level, cursor.set(x, 0, z), ground(1));
                fill(level, cursor.set(x, -1, z), ground(-1));
                if (throne < 1) {
                    clear(level, x, z, 0, 1, 1, TOP_CLEAR);
                } else if (throne <= RING) {
                    int slope = slope(throne);
                    shape(level, x, z, 0, 1, Math.min(LAKE_SURFACE, TOP_RIM + slope), TOP_RIM + slope, TOP_CLEAR, TOP_CLEAR - throne * 2);
                }
                if (crown < 1) {
                    clear(level, x, z, -1, -1, 1, UNDER_CLEAR);
                } else if (crown <= RING) {
                    int slope = slope(crown);
                    shape(level, x, z, -1, -1, UNDER_RIM - slope, UNDER_RIM + slope, UNDER_CLEAR, UNDER_CLEAR - crown * 2);
                }
            }
        }
    }

    private static int slope(int outside) {
        return Math.max(0, outside - FLAT);
    }

    private static BlockState ground(int side) {
        return (side > 0 ? AntarchyObjects.NYXITE : AntarchyObjects.DREAM_SANDSTONE).get().defaultBlockState();
    }

    private static void fill(WorldGenLevel level, BlockPos pos, BlockState ground) {
        if (!solid(level.getBlockState(pos))) {
            level.setBlock(pos, ground, Block.UPDATE_CLIENTS);
        }
    }

    private static void shape(WorldGenLevel level, int x, int z, int face, int side, int lowest, int highest, int ceiling,
            int overhang) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int found = 0;
        for (int height = 1; height <= ceiling && height - found <= OPEN_AIR; height++) {
            if (solid(level.getBlockState(cursor.set(x, face + side * height, z)))) {
                found = height;
            }
        }
        BlockState surface = level.getBlockState(cursor.set(x, face + side * found, z));
        if (side < 0 && surface.getBlock() instanceof FallingBlock) {
            surface = ground(side);
        }
        int top = Math.max(lowest, Math.min(highest, found));
        for (int height = 0; height <= top; height++) {
            fill(level, cursor.set(x, face + side * height, z), ground(side));
        }
        if (top != found) {
            level.setBlock(cursor.set(x, face + side * top, z), surface, Block.UPDATE_CLIENTS);
        }
        clear(level, x, z, face, side, top + 1, found > highest ? ceiling : Math.max(overhang, top + HEADROOM));
    }

    private static void clear(WorldGenLevel level, int x, int z, int face, int side, int from, int to) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int height = from; height <= to; height++) {
            if (!level.getBlockState(cursor.set(x, face + side * height, z)).isAir()) {
                level.setBlock(cursor, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    private static boolean solid(BlockState state) {
        return state.isSolid() && state.getFluidState().isEmpty();
    }
}
