package com.craisinlord.antarchy.content.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class QueenCageSealBlock extends Block {
    private final boolean clear;
    private final MapCodec<QueenCageSealBlock> codec;

    public QueenCageSealBlock(boolean clear, Properties properties) {
        super(properties);
        this.clear = clear;
        this.codec = simpleCodec(ignored -> this);
    }

    @Override
    public MapCodec<QueenCageSealBlock> codec() {
        return this.codec;
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacent, Direction side) {
        return this.clear && adjacent.is(this) || super.skipRendering(state, adjacent, side);
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return this.clear ? 1.0F : super.getShadeBrightness(state, level, pos);
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return this.clear || super.propagatesSkylightDown(state, level, pos);
    }
}
