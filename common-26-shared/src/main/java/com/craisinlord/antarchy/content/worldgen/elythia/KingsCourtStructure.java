package com.craisinlord.antarchy.content.worldgen.elythia;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.block.SignalSavingBulbBlock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

public final class KingsCourtStructure {
    public static final BlockPos CENTRE = new BlockPos(46, 176, 31);
    private static final int SIZE = 45;
    private static final int TALL = 31;
    private static final int UNDER = 25;
    private static final int SLICES = 3;
    private static final int SLICE = (SIZE + SLICES - 1) / SLICES;
    private static final List<Piece> PIECES = List.of(new Piece("centre", 0, 0), new Piece("north", 0, -1), new Piece("south", 0, 1),
            new Piece("east", 1, 0), new Piece("west", -1, 0), new Piece("north_east", 1, -1), new Piece("north_west", -1, -1),
            new Piece("south_east", 1, 1), new Piece("south_west", -1, 1));
    private static final BlockPos LAMP = new BlockPos(10, -1, 0);
    private static final int LAMP_LIGHT = 15;
    private static final int[] OLD_LIGHTS = {1, 6, 11, 16};
    private static final int[][] FLOOR = {{0, 10}, {20, 0}, {-20, 0}, {0, 20}, {0, -20}, {14, 14}, {-14, 14}, {14, -14}, {-14, -14}, {32, 0}, {-32, 0}, {0, 32}, {0, -32}};

    private KingsCourtStructure() {
    }

    private record Piece(String name, int x, int z) {
        private BlockPos corner(BlockPos treeBottom) {
            return treeBottom.offset(CENTRE).offset(this.x * SIZE - SIZE / 2, -UNDER, this.z * SIZE - SIZE / 2);
        }
    }

    public static int pieces() {
        return PIECES.size() * SLICES * SLICES;
    }

    public static boolean missing(ServerLevel level, BlockPos treeBottom) {
        for (int[] at : FLOOR) {
            if (level.getBlockState(treeBottom.offset(CENTRE).offset(at[0], -1, at[1])).isAir()) {
                return true;
            }
        }
        BlockState lamp = level.getBlockState(treeBottom.offset(CENTRE).offset(LAMP));
        return !(lamp.getBlock() instanceof SignalSavingBulbBlock) || lamp.getValue(SignalSavingBulbBlock.BRIGHTNESS) < LAMP_LIGHT;
    }

    public static void place(ServerLevel level, BlockPos treeBottom, int step) {
        Piece piece = PIECES.get(step / (SLICES * SLICES));
        int slice = step % (SLICES * SLICES);
        BlockPos from = piece.corner(treeBottom).offset(slice % SLICES * SLICE, 0, slice / SLICES * SLICE);
        BoundingBox box = BoundingBox.fromCorners(from, from.offset(SLICE - 1, TALL - 1, SLICE - 1));
        place(level, level, treeBottom, piece, settings().setBoundingBox(box), level.getRandom(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        clearOldLights(level, from);
    }

    private static void clearOldLights(ServerLevel level, BlockPos from) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int up : OLD_LIGHTS) {
            for (int x = 0; x < SLICE; x++) {
                for (int z = 0; z < SLICE; z++) {
                    BlockState state = level.getBlockState(pos.setWithOffset(from, x, UNDER + up, z));
                    if (state.is(Blocks.LIGHT) && state.getValue(LightBlock.LEVEL) == LightBlock.MAX_LEVEL) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                }
            }
        }
    }

    static void generate(ServerLevelAccessor level, BlockPos treeBottom, BoundingBox chunk, RandomSource random) {
        for (Piece piece : PIECES) {
            BlockPos corner = piece.corner(treeBottom);
            if (chunk.intersects(BoundingBox.fromCorners(corner, corner.offset(SIZE - 1, TALL - 1, SIZE - 1)))) {
                place(level, level.getLevel(), treeBottom, piece, settings().setBoundingBox(chunk), random, Block.UPDATE_CLIENTS);
            }
        }
    }

    private static StructurePlaceSettings settings() {
        return new StructurePlaceSettings().setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING).addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);
    }

    private static void place(ServerLevelAccessor level, ServerLevel server, BlockPos treeBottom, Piece piece, StructurePlaceSettings settings, RandomSource random, int flags) {
        BlockPos corner = piece.corner(treeBottom);
        KingsTreeGridFeature.templates(server).get(Antarchy.id("kings_court/" + piece.name()))
                .ifPresentOrElse(template -> template.placeInWorld(level, corner, corner, settings, random, flags),
                        () -> Antarchy.LOGGER.error("The King's court is missing its {} piece", piece.name()));
    }
}
