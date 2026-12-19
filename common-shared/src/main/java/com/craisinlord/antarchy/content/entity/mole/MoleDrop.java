package com.craisinlord.antarchy.content.entity.mole;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public record MoleDrop(Vec3 floor, Vec3 up, int ceiling) {
    public static final double RADIUS = 1.15D;

    private static final double GRAVITY = 0.08D;
    private static final int DUG_ABOVE = 2;
    private static final int SOLID_ABOVE = 6;
    private static final int SOLID_BELOW = 5;
    private static final double SINK = 2.0D * MoleLane.NOSE + 0.6D;
    private static final int SINK_TICKS = 15;
    private static final int MIN_CEILING = 3;
    private static final int MAX_CEILING = 16;
    private static final int MOSTLY_SOLID = 7;
    private static final int LAYER = 9;

    @Nullable
    public static MoleDrop above(ServerLevel level, Vec3 target, Vec3 up) {
        Vec3 ground = MoleLane.floorUnder(level, target, up);
        if (ground == null || MolePit.rimAbove(level, ground, up) != null) {
            return null;
        }
        Vec3 floor = Vec3.atCenterOf(BlockPos.containing(ground.add(up.scale(0.5D)))).subtract(up.scale(0.5D));
        MoleDrop column = new MoleDrop(floor, up, 0);
        if (!hasWayOut(level, floor, up)) {
            return null;
        }
        for (int below = 1; below <= SOLID_BELOW; below++) {
            if (!column.isFirm(level, -below, below == 1)) {
                return null;
            }
        }
        for (int height = 0; height <= MAX_CEILING; height++) {
            int solid = column.countSolid(level, height, true);
            if (solid < 0) {
                return null;
            }
            if (solid >= MOSTLY_SOLID) {
                return height >= MIN_CEILING && column.isCeiling(level, height) ? new MoleDrop(floor, up, height) : null;
            }
        }
        return null;
    }

    public static double travelled(double age, double length) {
        double fall = length - SINK;
        double fallTicks = Math.sqrt(2.0D * fall / GRAVITY);
        if (age < fallTicks) {
            return 0.5D * GRAVITY * age * age;
        }
        double left = 1.0D - Math.min(1.0D, (age - fallTicks) / SINK_TICKS);
        return fall + SINK * (1.0D - left * left);
    }

    public Vec3 from() {
        return this.floor.add(this.up.scale(this.ceiling + DUG_ABOVE + MoleLane.NOSE));
    }

    public double length() {
        return this.ceiling + DUG_ABOVE + SINK;
    }

    public int ticks() {
        return (int) Math.ceil(Math.sqrt(2.0D * (this.ceiling + DUG_ABOVE) / GRAVITY)) + SINK_TICKS;
    }

    public double noseHeight(double travelled) {
        return this.ceiling + DUG_ABOVE - travelled;
    }

    public void dig(ServerLevel level, Entity digger, double travelled) {
        double nose = this.noseHeight(travelled);
        int lowest = nose <= 0.25D ? -1 : (int) Math.floor(nose - 0.25D);
        int highest = Math.min(this.ceiling + DUG_ABOVE - 1, lowest + 4);
        for (int height = lowest; height <= highest; height++) {
            for (BlockPos pos : this.layer(height)) {
                MoleDirt.dig(level, pos, digger);
            }
        }
    }

    public List<BlockPos> layer(int height) {
        Vec3 across = acrossOf(this.up);
        Vec3 along = this.up.cross(across);
        Vec3 middle = this.floor.add(this.up.scale(height + 0.5D));
        List<BlockPos> found = new ArrayList<>(LAYER);
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                found.add(BlockPos.containing(middle.add(across.scale(i)).add(along.scale(j))));
            }
        }
        return found;
    }

    private static Vec3 acrossOf(Vec3 up) {
        return Math.abs(up.y) > 0.5D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
    }

    private static boolean hasWayOut(ServerLevel level, Vec3 floor, Vec3 up) {
        Vec3 across = acrossOf(up);
        return MoleLane.hasDodgeRoom(level, floor, across, up) || MoleLane.hasDodgeRoom(level, floor, across.cross(up), up);
    }

    private boolean isCeiling(ServerLevel level, int height) {
        for (int above = 0; above < SOLID_ABOVE; above++) {
            if (!this.isFirm(level, height + above, above < DUG_ABOVE)) {
                return false;
            }
        }
        return true;
    }

    private boolean isFirm(ServerLevel level, int height, boolean dug) {
        return this.countSolid(level, height, dug) >= MOSTLY_SOLID
                && (!dug || !MoleDirt.isProtected(level, BlockPos.containing(this.floor.add(this.up.scale(height + 0.5D)))));
    }

    private int countSolid(ServerLevel level, int height, boolean mustDig) {
        int solid = 0;
        for (BlockPos pos : this.layer(height)) {
            if (!level.isLoaded(pos)) {
                return -1;
            }
            BlockState state = level.getBlockState(pos);
            if (MoleDirt.isOpen(level, pos, state)) {
                continue;
            }
            if (mustDig && !MoleDirt.isDiggable(level, pos, state)) {
                return -1;
            }
            solid++;
        }
        return solid;
    }
}
