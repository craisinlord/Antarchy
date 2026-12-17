package com.craisinlord.antarchy.content.worldgen.elythia;

import com.craisinlord.antarchy.Antarchy;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

/** The court he fights in, in nine pieces on the boughs of his tree. */
public final class KingsCourtStructure {
    /** The middle of the floor, from the bottom of the tree. */
    public static final BlockPos CENTRE = new BlockPos(46, 176, 31);
    private static final int SIZE = 45;
    private static final int TALL = 31;
    private static final int UNDER = 25;
    private static final List<Piece> PIECES = List.of(new Piece("centre", 0, 0), new Piece("north", 0, -1), new Piece("south", 0, 1),
            new Piece("east", 1, 0), new Piece("west", -1, 0), new Piece("north_east", 1, -1), new Piece("north_west", -1, -1),
            new Piece("south_east", 1, 1), new Piece("south_west", -1, 1));
    private static final int[][] FLOOR = {{0, 10}, {20, 0}, {-20, 0}, {0, 20}, {0, -20}, {14, 14}, {-14, 14}, {14, -14}, {-14, -14}, {32, 0}, {-32, 0}, {0, 32}, {0, -32}};

    private KingsCourtStructure() {
    }

    private record Piece(String name, int x, int z) {
        private BlockPos corner(BlockPos treeBottom) {
            return treeBottom.offset(CENTRE).offset(this.x * SIZE - SIZE / 2, -UNDER, this.z * SIZE - SIZE / 2);
        }
    }

    public static int pieces() {
        return PIECES.size();
    }

    /** Trees from before he had a court don't have one yet. */
    public static boolean missing(ServerLevel level, BlockPos treeBottom) {
        for (int[] at : FLOOR) {
            if (level.getBlockState(treeBottom.offset(CENTRE).offset(at[0], -1, at[1])).isAir()) {
                return true;
            }
        }
        return false;
    }

    public static void place(ServerLevel level, BlockPos treeBottom, int piece) {
        place(level, level, treeBottom, PIECES.get(piece), settings(), level.getRandom(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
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
        server.getStructureManager().get(Antarchy.id("kings_court/" + piece.name()))
                .ifPresentOrElse(template -> template.placeInWorld(level, corner, corner, settings, random, flags),
                        () -> Antarchy.LOGGER.error("The King's court is missing its {} piece", piece.name()));
    }
}
