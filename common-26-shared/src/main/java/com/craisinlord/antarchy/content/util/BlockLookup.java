package com.craisinlord.antarchy.content.util;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

public final class BlockLookup {
    private BlockLookup() {
    }

    public static Block getBlock(Identifier id) {
        return BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
    }
}
