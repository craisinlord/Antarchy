package com.craisinlord.antarchy.content.entity.mole;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public record MoleTunnel(Vec3 line, Vec3 forward, Vec3 up) {
    private static final double WALK_SPEED = 0.14D;
    private static final double SIDESTEP = 0.1D;
    private static final double ON_LINE = 0.25D;
    private static final double OFF_LINE_SPEED = 0.25D;
    private static final double FEET = 0.3D;
    private static final int REACH = 3;
    private static final int LOOK_AHEAD = 12;
    private static final int BODY_HEIGHT = 2;
    private static final int HEIGHT = 3;
    private static final int[] SHIFTS = {0, 1, -1};

    public enum Ahead { OPEN, DIRT, BLOCKED }

    @Nullable
    public static MoleTunnel along(ServerLevel level, Vec3 at, Vec3 look, Vec3 up) {
        Direction best = null;
        double most = 0.1D;
        for (Direction direction : Direction.values()) {
            Vec3 way = new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ());
            if (Math.abs(way.dot(up)) < 0.5D && way.dot(look) > most) {
                most = way.dot(look);
                best = direction;
            }
        }
        if (best == null) {
            return null;
        }
        Vec3 forward = new Vec3(best.getStepX(), best.getStepY(), best.getStepZ());
        Vec3 middle = Vec3.atCenterOf(BlockPos.containing(at.add(up.scale(FEET))));
        for (int shift : SHIFTS) {
            MoleTunnel tunnel = new MoleTunnel(middle.add(forward.cross(up).scale(shift)), forward, up);
            if (tunnel.ahead(level, at, LOOK_AHEAD) == Ahead.DIRT) {
                return tunnel;
            }
        }
        return null;
    }

    public Ahead ahead(ServerLevel level, Vec3 at) {
        return this.ahead(level, at, REACH);
    }

    private Ahead ahead(ServerLevel level, Vec3 at, int reach) {
        for (int along = 0; along <= reach; along++) {
            Ahead slice = this.slice(level, at, along);
            if (slice != Ahead.OPEN) {
                return slice;
            }
        }
        return Ahead.OPEN;
    }

    public boolean dig(ServerLevel level, Vec3 at, Entity digger) {
        for (int along = 0; along <= REACH + 1; along++) {
            Ahead slice = this.slice(level, at, along);
            if (slice == Ahead.BLOCKED) {
                return false;
            }
            if (slice == Ahead.DIRT) {
                boolean dug = false;
                for (BlockPos pos : this.cells(at, along)) {
                    dug |= MoleDirt.dig(level, pos, digger);
                }
                return dug;
            }
        }
        return false;
    }

    public Vec3 walk(Vec3 at) {
        Vec3 side = this.forward.cross(this.up);
        double off = this.line.subtract(at).dot(side);
        double speed = Math.abs(off) < ON_LINE ? WALK_SPEED : WALK_SPEED * OFF_LINE_SPEED;
        return this.forward.scale(speed).add(side.scale(Math.max(-SIDESTEP, Math.min(SIDESTEP, off))));
    }

    private Vec3 spot(Vec3 at, int along) {
        Vec3 side = this.forward.cross(this.up);
        return at.add(side.scale(this.line.subtract(at).dot(side))).add(this.forward.scale(along)).add(this.up.scale(FEET));
    }

    private List<BlockPos> cells(Vec3 at, int along) {
        Vec3 spot = this.spot(at, along);
        Vec3 side = this.forward.cross(this.up);
        List<BlockPos> cells = new ArrayList<>();
        for (int height = 0; height < HEIGHT; height++) {
            for (int across = -1; across <= 1; across++) {
                cells.add(BlockPos.containing(spot.add(side.scale(across)).add(this.up.scale(height))));
            }
        }
        return cells;
    }

    private Ahead slice(ServerLevel level, Vec3 at, int along) {
        Vec3 spot = this.spot(at, along);
        if (!level.isLoaded(BlockPos.containing(spot.add(this.forward)))) {
            return Ahead.BLOCKED;
        }
        boolean dirt = false;
        int cell = 0;
        for (BlockPos pos : this.cells(at, along)) {
            boolean inTheWay = cell++ < BODY_HEIGHT * 3;
            BlockState state = level.getBlockState(pos);
            if (!state.getFluidState().isEmpty()) {
                return Ahead.BLOCKED;
            }
            if (MoleDirt.isOpen(level, pos, state)) {
                continue;
            }
            if (MoleDirt.isDiggable(level, pos, state) && !MoleDirt.isProtected(level, pos)) {
                if (touchesLiquid(level, pos)) {
                    return Ahead.BLOCKED;
                }
                dirt = true;
            } else if (inTheWay) {
                return Ahead.BLOCKED;
            }
        }
        BlockPos under = BlockPos.containing(spot.subtract(this.up));
        BlockPos deeper = BlockPos.containing(spot.subtract(this.up.scale(2.0D)));
        if (!level.getFluidState(under).isEmpty()
                || MoleDirt.isOpen(level, under, level.getBlockState(under)) && (MoleDirt.isOpen(level, deeper, level.getBlockState(deeper)) || !level.getFluidState(deeper).isEmpty())) {
            return Ahead.BLOCKED;
        }
        return dirt ? Ahead.DIRT : Ahead.OPEN;
    }

    private static boolean touchesLiquid(ServerLevel level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            if (!level.getFluidState(pos.relative(side)).isEmpty()) {
                return true;
            }
        }
        return false;
    }
}
