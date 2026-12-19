package com.craisinlord.antarchy.content.util;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

public final class BlockBreakPermission {
    private static Check check = (level, player, pos, state) -> true;
    private static boolean asking;

    private BlockBreakPermission() {
    }

    public static void bind(Check loaderCheck) {
        check = loaderCheck;
    }

    public static boolean ask(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state) {
        asking = true;
        try {
            return check.allows(level, player, pos, state);
        } finally {
            asking = false;
        }
    }

    public static boolean isAsking() {
        return asking;
    }

    public interface Check {
        boolean allows(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state);
    }
}
