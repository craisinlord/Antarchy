package com.craisinlord.antarchy.content.entity.mole;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public record MoleLane(Vec3 from, Vec3 forward, Vec3 up, double face, double length, boolean intoWall) {
    public static final double SPEED = 0.75D;
    public static final double NOSE = 1.9D;
    public static final double WALL_DEPTH = 4.0D;
    public static final double COAST = 1.4D;

    private static final double STEP = 0.5D;
    private static final double HALF_WIDTH = 1.45D;
    private static final double HEIGHT = 3.0D;
    private static final double HOLE_DEPTH = 2.0D;
    private static final double MAX_CHARGE = 24.0D;
    private static final double MIN_FACE = 3.0D;
    private static final double MAX_FACE = 16.0D;
    private static final double MAX_PAST = 20.0D;
    private static final double STOP_PAST = 1.5D;
    private static final double MIN_CHARGE = 2.5D;
    private static final double DODGE_ROOM = 2.2D;
    private static final int ANGLES = 16;
    private static final int MAX_GAP_STEPS = 6;
    private static final int MAX_PIT_STEPS = 10;
    private static final int MOSTLY_SOLID = 9;
    private static final double[] ACROSS = {-1.2D, -0.6D, 0.0D, 0.6D, 1.2D};

    private enum Stop { WALL, BLOCKED, RANGE }

    private record Section(int solid, boolean blocked) {
    }

    private record End(Stop stop, double at) {
    }

    public Vec3 at(double travelled) {
        return this.from.add(this.forward.scale(travelled));
    }

    public Vec3 side() {
        return this.forward.cross(this.up);
    }

    @Nullable
    public static MoleLane charge(ServerLevel level, Vec3 from, Vec3 forward, Vec3 up, double toTarget) {
        if (!hasDodgeRoom(level, from.add(forward.scale(toTarget)), forward, up)) {
            return null;
        }
        End end = scan(new Ground(level), from, forward, up, NOSE, MAX_CHARGE);
        if (end.stop == Stop.WALL) {
            return end.at + 0.5D < toTarget ? null : new MoleLane(from, forward, up, 0.0D, end.at + WALL_DEPTH, true);
        }
        double length = stopBefore(end);
        while (length >= MIN_CHARGE && !restsOnFloor(level, from.add(forward.scale(length + COAST)), forward, up)) {
            length -= STEP;
        }
        return length < MIN_CHARGE || end.at < toTarget ? null : new MoleLane(from, forward, up, 0.0D, length, false);
    }

    @Nullable
    public static MoleLane throughWall(ServerLevel level, Vec3 target, Vec3 anyForward, Vec3 up, boolean last, RandomSource random) {
        Vec3 floor = floorUnder(level, target, up);
        if (floor == null) {
            return null;
        }
        Vec3 rim = MolePit.rimAbove(level, floor, up);
        if (rim != null) {
            floor = rim;
        }
        Vec3 anySide = anyForward.cross(up);
        double turn = random.nextDouble() * Mth.TWO_PI;
        Ground ground = new Ground(level);
        List<MoleLane> stopping = new ArrayList<>();
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < ANGLES; i++) {
            order.add(random.nextInt(order.size() + 1), i);
        }
        for (int i : order) {
            double angle = turn + i * Mth.TWO_PI / ANGLES;
            Vec3 forward = anyForward.scale(Math.cos(angle)).add(anySide.scale(Math.sin(angle)));
            if (!hasDodgeRoom(level, floor, forward, up)) {
                continue;
            }
            End behind = scan(ground, floor, forward.scale(-1.0D), up, 0.0D, MAX_FACE);
            if (behind.stop != Stop.WALL || behind.at < MIN_FACE) {
                continue;
            }
            Vec3 from = floor.subtract(forward.scale(behind.at + WALL_DEPTH));
            double toTarget = behind.at + WALL_DEPTH;
            End ahead = scan(ground, floor, forward, up, 0.0D, MAX_PAST);
            if (!last && ahead.stop == Stop.WALL) {
                return new MoleLane(from, forward, up, WALL_DEPTH, toTarget + ahead.at + WALL_DEPTH, true);
            }
            double room = stopBefore(ahead);
            double past = Math.min(room, STOP_PAST);
            while (past <= room && !restsOnFloor(level, floor.add(forward.scale(past + COAST)), forward, up)) {
                past += STEP;
            }
            if (room >= 0.0D && past <= room) {
                stopping.add(new MoleLane(from, forward, up, WALL_DEPTH, toTarget + past, false));
            }
        }
        return stopping.isEmpty() ? null : stopping.get(0);
    }

    private static boolean restsOnFloor(ServerLevel level, Vec3 at, Vec3 forward, Vec3 up) {
        for (double along = -1.0D; along <= 1.0D; along++) {
            Vec3 here = at.add(forward.scale(along));
            if (isOpen(level, here.subtract(up.scale(0.5D))) && isOpen(level, here.subtract(up.scale(1.5D)))) {
                return false;
            }
        }
        return true;
    }

    private static double stopBefore(End end) {
        return end.at - NOSE - COAST - (end.stop == Stop.RANGE ? 0.0D : 0.5D);
    }

    @Nullable
    static Vec3 floorUnder(ServerLevel level, Vec3 at, Vec3 up) {
        for (double down = 0.1D; down <= 3.1D; down += 0.5D) {
            BlockPos pos = BlockPos.containing(at.subtract(up.scale(down)));
            BlockState state = level.getBlockState(pos);
            if (!state.getFluidState().isEmpty()) {
                return null;
            }
            if (!MoleDirt.isOpen(level, pos, state)) {
                double height = Vec3.atCenterOf(pos).subtract(at).dot(up) + 0.5D;
                return at.add(up.scale(height));
            }
        }
        return null;
    }

    static boolean hasDodgeRoom(ServerLevel level, Vec3 floor, Vec3 forward, Vec3 up) {
        Vec3 side = forward.cross(up);
        return isWalkable(level, floor, side, up) || isWalkable(level, floor, side.scale(-1.0D), up);
    }

    private static boolean isWalkable(ServerLevel level, Vec3 floor, Vec3 side, Vec3 up) {
        for (double across = 0.7D; across <= DODGE_ROOM + 0.01D; across += 0.75D) {
            boolean clear = false;
            for (double step = 0.0D; step <= 1.0D && !clear; step++) {
                Vec3 feet = floor.add(side.scale(across)).add(up.scale(step + 0.5D));
                clear = isOpen(level, feet) && isOpen(level, feet.add(up));
            }
            if (!clear) {
                return false;
            }
        }
        return true;
    }

    private static boolean isOpen(ServerLevel level, Vec3 at) {
        BlockPos pos = BlockPos.containing(at);
        return MoleDirt.isOpen(level, pos, level.getBlockState(pos));
    }

    private static End scan(Ground ground, Vec3 floor, Vec3 forward, Vec3 up, double start, double most) {
        ServerLevel level = ground.level;
        Ray ray = new Ray(ground, forward, up);
        int gap = 0;
        int step = -1;
        for (double at = start; at <= most; at += STEP) {
            step++;
            Vec3 here = floor.add(forward.scale(at));
            if (!level.isLoaded(BlockPos.containing(here.add(forward.scale(WALL_DEPTH))))) {
                return new End(Stop.BLOCKED, at);
            }
            Section section = ray.section(step, here);
            if (section.solid >= MOSTLY_SOLID && ray.isDeepWall(step, here)) {
                return new End(Stop.WALL, at);
            }
            if (section.blocked) {
                return new End(Stop.BLOCKED, at);
            }
            gap = section.solid < MOSTLY_SOLID && isOpen(level, here.subtract(up.scale(0.5D))) && isOpen(level, here.subtract(up.scale(1.5D))) ? gap + 1 : 0;
            if (gap > (isOpen(level, here.subtract(up.scale(2.5D))) ? MAX_GAP_STEPS : MAX_PIT_STEPS)) {
                return new End(Stop.BLOCKED, at - gap * STEP);
            }
        }
        return new End(Stop.RANGE, most);
    }

    private static final class Ground {
        private final ServerLevel level;
        private final Map<Long, Boolean> nearProtected = new HashMap<>();

        private Ground(ServerLevel level) {
            this.level = level;
        }

        private boolean isProtected(BlockPos pos) {
            return this.nearProtected.computeIfAbsent(BlockPos.asLong(pos.getX() >> 4, 0, pos.getZ() >> 4), chunk -> MoleDirt.nearProtected(this.level, pos))
                    && MoleDirt.isProtected(this.level, pos);
        }
    }

    private static final class Ray {
        private final Ground ground;
        private final Vec3 forward;
        private final Vec3 up;
        private final List<Section> seen = new ArrayList<>();

        private Ray(Ground ground, Vec3 forward, Vec3 up) {
            this.ground = ground;
            this.forward = forward;
            this.up = up;
        }

        private Section section(int step, Vec3 here) {
            while (this.seen.size() <= step) {
                this.seen.add(null);
            }
            Section section = this.seen.get(step);
            if (section == null) {
                section = MoleLane.section(this.ground, here, this.forward, this.up);
                this.seen.set(step, section);
            }
            return section;
        }

        private boolean isDeepWall(int step, Vec3 face) {
            for (double deep = 0.0D; deep < WALL_DEPTH + NOSE; deep += STEP) {
                Section section = this.section(step++, face.add(this.forward.scale(deep)));
                if (section.solid < MOSTLY_SOLID || deep < HOLE_DEPTH + STEP && section.blocked) {
                    return false;
                }
            }
            return !this.ground.isProtected(BlockPos.containing(face.add(this.forward).add(this.up)));
        }
    }

    private static Section section(Ground ground, Vec3 floor, Vec3 forward, Vec3 up) {
        ServerLevel level = ground.level;
        Vec3 side = forward.cross(up);
        int solid = 0;
        boolean blocked = false;
        boolean dirt = false;
        for (double height = 0.5D; height < HEIGHT; height++) {
            for (double across : ACROSS) {
                BlockPos pos = BlockPos.containing(floor.add(side.scale(across)).add(up.scale(height)));
                BlockState state = level.getBlockState(pos);
                if (MoleDirt.isOpen(level, pos, state)) {
                    continue;
                }
                solid++;
                if (MoleDirt.isDiggable(level, pos, state)) {
                    dirt = true;
                } else {
                    blocked = true;
                }
            }
        }
        if (dirt && !blocked && ground.isProtected(BlockPos.containing(floor.add(up)))) {
            blocked = true;
        }
        return new Section(solid, blocked);
    }

    public void dig(ServerLevel level, Entity digger, double travelled) {
        double reach = travelled + NOSE;
        double limit = this.intoWall ? this.length - WALL_DEPTH + HOLE_DEPTH : this.length + COAST + NOSE;
        for (BlockPos pos : this.blocks(Math.max(travelled - 1.5D, this.face - HOLE_DEPTH), Math.min(reach + 0.5D, limit))) {
            MoleDirt.dig(level, pos, digger);
        }
    }

    public List<BlockPos> blocks(double start, double end) {
        List<BlockPos> found = new ArrayList<>();
        if (end <= start) {
            return found;
        }
        Vec3 side = this.side();
        Vec3 middle = this.at((start + end) * 0.5D).add(this.up.scale(HEIGHT * 0.5D));
        int reach = Mth.ceil((end - start) * 0.5D + 2.0D);
        BlockPos centre = BlockPos.containing(middle);
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-reach, -reach, -reach), centre.offset(reach, reach, reach))) {
            Vec3 offset = Vec3.atCenterOf(pos).subtract(this.from);
            double along = offset.dot(this.forward);
            double height = offset.dot(this.up);
            if (along >= start && along < end && height > 0.0D && height < HEIGHT && Math.abs(offset.dot(side)) < HALF_WIDTH) {
                found.add(pos.immutable());
            }
        }
        return found;
    }
}
