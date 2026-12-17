package com.craisinlord.antarchy.content.util;

import com.craisinlord.antarchy.Antarchy;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;

public final class BlockSounds {
    private BlockSounds() {
    }

    public static ResourceKey<BlockSoundSet> key(String path) {
        return ResourceKey.create(Registries.BLOCK_SOUND_SET, Antarchy.id(path));
    }

    public static SoundEvent vanilla(String path) {
        return SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(path));
    }

    public static SoundEvent breaking(Level level, BlockState state) {
        return state.getSounds(level).breakSound().map(Holder::value).orElseGet(() -> vanilla("block.stone.break"));
    }
}
