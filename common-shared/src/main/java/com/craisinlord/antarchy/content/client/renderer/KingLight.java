package com.craisinlord.antarchy.content.client.renderer;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;

public final class KingLight {
    private static final int OUT = 10;
    private static final int DOWN = 44;
    private static final int STEP = 4;
    private static final int BRIGHT = 14;

    private KingLight() {
    }

    public static int around(Level level, BlockPos eyes, LightLayer layer) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int best = level.getBrightness(layer, eyes);
        for (int down = 0; down <= DOWN; down += STEP) {
            for (int x = -OUT; x <= OUT; x += OUT) {
                for (int z = -OUT; z <= OUT; z += OUT) {
                    if (best >= BRIGHT) {
                        return best;
                    }
                    best = Math.max(best, level.getBrightness(layer, at.setWithOffset(eyes, x, -down, z)));
                }
            }
        }
        return best;
    }
}
