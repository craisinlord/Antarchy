package com.craisinlord.antarchy.content.brood;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.client.vfx.VfxOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public final class BroodVfx {
    private BroodVfx() {
    }

    public static void reward(ServerLevel level, BlockPos pos, Direction facing) {
        Vec3 mouth = Vec3.atBottomCenterOf(pos).relative(facing, 0.3D).add(0.0D, 1.55D, 0.0D);
        play(level, "brood_gust", mouth, 1.0F);
        play(level, "brood_droplets", mouth, 1.0F);
    }

    public static void hatch(ServerLevel level, Vec3 at) {
        play(level, "brood_gust", at, 0.38F);
        play(level, "brood_droplets", at, 0.5F);
    }

    private static void play(ServerLevel level, String effect, Vec3 at, float scale) {
        var options = new VfxOptions(AntarchyObjects.VFX.get(), effect, 0.0F, 0.0F, scale, false, 0, VfxOptions.SPAWN);
        level.sendParticles(options, at.x, at.y, at.z, 0, 0.0D, 0.0D, 0.0D, 0.0D);
    }
}
