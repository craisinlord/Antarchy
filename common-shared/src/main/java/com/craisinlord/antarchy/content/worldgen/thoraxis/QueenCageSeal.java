package com.craisinlord.antarchy.content.worldgen.thoraxis;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

final class QueenCageSeal {
    private static final String SEALED = "antarchy:sealed_";
    private static final String GLASS = "antarchy:seal_glass";
    private static final String PLAIN_GLASS = "minecraft:magenta_stained_glass";
    private static Map<Block, Block> opens = Map.of();
    private static Map<Block, Block> closes = Map.of();

    private QueenCageSeal() {
    }

    static void update(ServerLevel level, QueenCageLayout cage, boolean open) {
        QueenCages cages = QueenCages.get(level);
        if (cages.isUnsealed(cage.id()) == open || QueenCagePlates.of(level, cage).moving() || !loaded(level, cage)) {
            return;
        }
        pair();
        Map<Block, Block> swaps = open ? opens : closes;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = cage.centerX() + cage.low(); x <= cage.centerX() + cage.high(); x++) {
            for (int z = cage.centerZ() + cage.low(); z <= cage.centerZ() + cage.high(); z++) {
                for (int y = -1; y <= 0; y++) {
                    BlockState state = level.getBlockState(pos.set(x, y, z));
                    Block other = swaps.get(state.getBlock());
                    if (other != null) {
                        level.setBlock(pos, other.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        cages.setUnsealed(cage.id(), open);
    }

    private static boolean loaded(ServerLevel level, QueenCageLayout cage) {
        for (int x = cage.centerX() + cage.low() >> 4; x <= cage.centerX() + cage.high() >> 4; x++) {
            for (int z = cage.centerZ() + cage.low() >> 4; z <= cage.centerZ() + cage.high() >> 4; z++) {
                if (level.getChunkSource().getChunkNow(x, z) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    private static void pair() {
        if (!opens.isEmpty()) {
            return;
        }
        Map<String, Block> named = new HashMap<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            named.put(BuiltInRegistries.BLOCK.getKey(block).toString(), block);
        }
        Map<Block, Block> opening = new HashMap<>();
        Map<Block, Block> closing = new HashMap<>();
        named.forEach((name, block) -> {
            Block plain = name.equals(GLASS) ? named.get(PLAIN_GLASS)
                    : name.startsWith(SEALED) ? named.get("antarchy:" + name.substring(SEALED.length())) : null;
            if (plain != null) {
                opening.put(block, plain);
                closing.put(plain, block);
            }
        });
        opens = opening;
        closes = closing;
    }
}
