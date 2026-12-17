package com.craisinlord.antarchy.content.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class QueenCageSealBlock extends Block {
    private final boolean clear;

    public QueenCageSealBlock(boolean clear, Properties properties) {
        super(properties);
        this.clear = clear;
    }

    @Override
    public boolean skipRendering(BlockState state, BlockState adjacent, Direction side) {
        return this.clear && adjacent.is(this) || super.skipRendering(state, adjacent, side);
    }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return this.clear ? 1.0F : super.getShadeBrightness(state, level, pos);
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return this.clear || super.propagatesSkylightDown(state, level, pos);
    }
}
