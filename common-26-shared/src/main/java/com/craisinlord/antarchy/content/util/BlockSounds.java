package com.craisinlord.antarchy.content.util;

import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class BlockSounds {
    private BlockSounds() {
    }

    public static SoundEvent vanilla(String path) {
        return SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(path));
    }

    public static SoundEvent breaking(Level level, BlockState state) {
        return state.getSoundType().getBreakSound();
    }
}
