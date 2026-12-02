package com.craisinlord.antarchy.content.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.WaterloggedTransparentBlock;

public class MetalGrateBlock extends WaterloggedTransparentBlock {
    public static final MapCodec<MetalGrateBlock> CODEC = simpleCodec(MetalGrateBlock::new);

    public MetalGrateBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends MetalGrateBlock> codec() {
        return CODEC;
    }
}
