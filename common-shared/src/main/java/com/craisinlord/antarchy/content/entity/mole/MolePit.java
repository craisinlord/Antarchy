package com.craisinlord.antarchy.content.entity.mole;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public record MolePit(BlockPos top, int stepX, int stepZ) {
    public static final int TICKS = 27;
    public static final int CREW = 3;

    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);
    private static final double RING = 2.0D;
    private static final double SWEEP = Mth.TWO_PI * 0.7D;
    private static final double STANDING = 0.3D;
    private static final int DEPTH = 2;
    private static final int HEADROOM = 3;
    private static final int WAYS_OUT = 2;
    private static final int RIM_REACH = 3;

    @Nullable
    public static MolePit under(ServerLevel level, Vec3 target, RandomSource random) {
        Vec3 floor = MoleLane.floorUnder(level, target, UP);
        if (floor == null || target.y - floor.y > STANDING || rimAbove(level, floor, UP) != null) {
            return null;
        }
        BlockPos top = BlockPos.containing(floor.subtract(0.0D, 0.5D, 0.0D));
        int ways = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (isStandable(level, top.relative(side, 2)) && isStandable(level, top.relative(side, 3))) {
                ways++;
            }
        }
        if (ways < WAYS_OUT) {
            return null;
        }
        int first = random.nextInt(4);
        for (int i = 0; i < 4; i++) {
            int corner = (first + i) % 4;
            int x = corner % 2 == 0 ? 1 : -1;
            int z = corner < 2 ? 1 : -1;
            if (isStandable(level, top.offset(2 * x, 0, z)) || isStandable(level, top.offset(x, 0, 2 * z))) {
                MolePit pit = new MolePit(top, x, z);
                return pit.canBeDug(level) ? pit : null;
            }
        }
        return null;
    }

    @Nullable
    public static Vec3 rimAbove(ServerLevel level, Vec3 floor, Vec3 up) {
        Vec3 across = Math.abs(up.y) > 0.5D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 along = up.cross(across);
        Vec3[] sides = {across, across.scale(-1.0D), along, along.scale(-1.0D)};
        for (int height = 1; height <= DEPTH; height++) {
            Vec3 rim = floor.add(up.scale(height));
            boolean all = true;
            for (Vec3 side : sides) {
                all &= meetsRim(level, rim, side, up);
            }
            if (all) {
                return rim;
            }
        }
        return null;
    }

    private static boolean meetsRim(ServerLevel level, Vec3 rim, Vec3 side, Vec3 up) {
        for (int far = 1; far <= RIM_REACH; far++) {
            Vec3 here = rim.add(side.scale(far));
            if (!isOpen(level, BlockPos.containing(here.add(up.scale(0.5D))))) {
                return false;
            }
            if (!isOpen(level, BlockPos.containing(here.subtract(up.scale(0.5D))))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isStandable(ServerLevel level, BlockPos ground) {
        return !isOpen(level, ground) && isOpen(level, ground.above()) && isOpen(level, ground.above(2));
    }

    private static boolean isOpen(ServerLevel level, BlockPos pos) {
        return MoleDirt.isOpen(level, pos, level.getBlockState(pos));
    }

    private boolean canBeDug(ServerLevel level) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                for (int up = 1; up <= HEADROOM; up++) {
                    if (!isOpen(level, this.top.offset(x, up, z))) {
                        return false;
                    }
                }
                if (isOpen(level, this.top.offset(x, -1, z)) || isOpen(level, this.top.offset(x, -DEPTH, z))) {
                    return false;
                }
            }
        }
        for (BlockPos pos : this.cells()) {
            BlockState state = level.getBlockState(pos);
            if (!MoleDirt.isDiggable(level, pos, state) || MoleDirt.isProtected(level, pos)) {
                return false;
            }
            for (Direction side : Direction.values()) {
                if (!level.getFluidState(pos.relative(side)).isEmpty()) {
                    return false;
                }
            }
        }
        return true;
    }

    public List<BlockPos> cells() {
        List<BlockPos> cells = new ArrayList<>();
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                cells.add(this.top.offset(x, 0, z));
                if (x != this.stepX || z != this.stepZ) {
                    cells.add(this.top.offset(x, -1, z));
                }
            }
        }
        return cells;
    }

    public void dig(ServerLevel level, Entity digger) {
        for (BlockPos pos : this.cells()) {
            MoleDirt.dig(level, pos, digger);
        }
    }

    public Vec3 middle() {
        return new Vec3(this.top.getX() + 0.5D, this.top.getY() + 1.0D, this.top.getZ() + 0.5D);
    }

    public Vec3 ringSpot(int digger, double age) {
        double turn = digger * Mth.TWO_PI / CREW + SWEEP * Math.min(1.0D, age / TICKS);
        return this.middle().add(Math.cos(turn) * RING, 0.0D, Math.sin(turn) * RING);
    }
}
