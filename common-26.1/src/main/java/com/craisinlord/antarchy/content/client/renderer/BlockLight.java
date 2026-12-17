package com.craisinlord.antarchy.content.client.renderer;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;

final class BlockLight {
    private BlockLight() {
    }

    static int at(ClientLevel level, BlockPos pos) {
        return LevelRenderer.getLightCoords(level, pos);
    }
}
