package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import com.craisinlord.anthology.boss.MotionPath;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class QueenPose {
    private static final double PLUNGE_FROM = 0.65D;
    private static final double PLUNGE_UNTIL = 1.4D;
    private static final double PEEK_THROUGH = 0.64D;
    private static final double PEEK_GONE = 0.36D;
    private static final double PEEK_TURNS = 0.4D;
    private static final double SNOUT = 4.4D;
    private static final double SNOUT_RISE = 0.43D;
    private static final double THROAT = 1.9D;
    private static final double THROAT_DROP = -0.7D;
    private static final double SKULL = 2.1D;
    private static final double NECK_SHARE = 0.5D;
    private static final double MOST_YAW = 60.0D;
    private static final double MOST_UP = 25.0D;
    private static final double MOST_DOWN = 35.0D;
    private static final double AIM_FROM = 0.25D;
    private static final double AIMED = 0.5D;
    private static final double AIM_UNTIL = 1.9D;
    private static final double AIM_GONE = 2.3D;
    private static final double AIM_MOST_YAW = 55.0D;
    private static final double AIM_MOST_UP = 30.0D;
    private static final double AIM_MOST_DOWN = 75.0D;
    private static final double SIDE_AHEAD = 24.0D;
    private static final double SIDE_UP = 6.0D;
    private static final double SIDE_OUT = 4.2D;

    private QueenPose() {
    }

    public static boolean plunging(QueenEntity queen, QueenHead head, double time) {
        QueenTrack track = QueenTrack.of(head);
        QueenMove move = queen.move(track);
        double played = queen.moveTime(track, time);
        return move == QueenMove.PINNED && move.playing(played) || move == QueenMove.PLUNGE && played >= PLUNGE_FROM && played <= PLUNGE_UNTIL;
    }

    public static boolean peeking(QueenEntity queen, QueenHead head, double time) {
        QueenTrack track = QueenTrack.of(head);
        double played = queen.moveTime(track, time);
        return switch (queen.move(track)) {
            case PEEK -> played >= PEEK_THROUGH;
            case PEEK_FIRE -> played >= 0.0D && played < QueenMove.PEEK_FIRE.length();
            case PEEK_DOWN -> played >= 0.0D && played < PEEK_GONE;
            default -> false;
        };
    }

    public static double peekShare(QueenMove move, double played) {
        double share = switch (move) {
            case PEEK -> (played - PEEK_THROUGH) / PEEK_TURNS;
            case PEEK_FIRE -> 1.0D;
            case PEEK_DOWN -> 1.0D - played / PEEK_GONE;
            default -> 0.0D;
        };
        return Mth.smoothstep((float) Math.clamp(share, 0.0D, 1.0D));
    }

    public static Vec3 peekJoint(QueenHead head) {
        return new Vec3(head.peekOut(), head.peekUp(), head.peekAhead());
    }

    public static Vec3 peekAngles(QueenHead head, Vec3 at) {
        Vec3 way = at.subtract(peekJoint(head));
        return new Vec3(Math.clamp(Math.toDegrees(Math.atan2(way.x, -way.z)), -MOST_YAW, MOST_YAW),
                Math.clamp(Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z))), -MOST_UP, MOST_DOWN), 0.0D);
    }

    public static Vec3 peekWay(QueenEntity queen, QueenHead head) {
        Vec3 angles = queen.lookThrough(head);
        return peekWay(angles.x, angles.y);
    }

    public static Vec3 peekWay(double yawDegrees, double pitchDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        double pitch = Math.toRadians(pitchDegrees);
        return new Vec3(Math.sin(yaw) * Math.cos(pitch), Math.sin(pitch), -Math.cos(yaw) * Math.cos(pitch));
    }

    public static double aimShare(QueenMove move, double played) {
        double share = switch (move) {
            case STREAM -> Math.min((played - AIM_FROM) / (AIMED - AIM_FROM), (AIM_GONE - played) / (AIM_GONE - AIM_UNTIL));
            case DRAG -> (played - AIMED) / (QueenMove.DRAG_LOW - AIMED);
            default -> 0.0D;
        };
        return Mth.smoothstep((float) Math.clamp(share, 0.0D, 1.0D));
    }

    private static boolean aiming(QueenEntity queen, QueenHead head, double time) {
        QueenTrack track = QueenTrack.of(head);
        QueenMove move = queen.move(track);
        double played = queen.moveTime(track, time);
        return move.aims() && move.playing(played) && aimShare(move, played) >= 1.0D;
    }

    private static Vec3 aimJoint(QueenMove move, QueenHead head) {
        if (move == QueenMove.DRAG) {
            return new Vec3(0.0D, 2.7D, 14.17D);
        }
        return head == QueenHead.CENTER ? new Vec3(0.0D, 12.02D, 19.4D) : new Vec3(10.05D * head.side(), 9.34D, 18.26D);
    }

    public static Vec3 aimAngles(QueenEntity queen, QueenHead head, Vec3 at) {
        Vec3 way = at.subtract(aimJoint(queen.move(QueenTrack.of(head)), head));
        return new Vec3(Math.clamp(Math.toDegrees(Math.atan2(way.x, way.z)), -AIM_MOST_YAW, AIM_MOST_YAW),
                Math.clamp(Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z))), -AIM_MOST_DOWN, AIM_MOST_UP), 0.0D);
    }

    public static Vec3 aimWay(double yawDegrees, double pitchDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        double pitch = Math.toRadians(pitchDegrees);
        return new Vec3(Math.sin(yaw) * Math.cos(pitch), Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
    }

    public static Vec3 headWay(QueenEntity queen, QueenHead head, double time) {
        if (peeking(queen, head, time)) {
            return peekWay(queen, head);
        }
        Vec3 angles = queen.lookThrough(head);
        return aimWay(angles.x, angles.y);
    }

    @Nullable
    private static Vec3 onHead(QueenEntity queen, QueenHead head, double time, double ahead, double above) {
        boolean peeks = peeking(queen, head, time);
        if (!peeks && !aiming(queen, head, time)) {
            return null;
        }
        Vec3 way = headWay(queen, head, time);
        Vec3 crown = new Vec3(0.0D, peeks ? -1.0D : 1.0D, 0.0D);
        Vec3 rise = crown.subtract(way.scale(way.dot(crown))).normalize();
        return (peeks ? peekJoint(head) : aimJoint(queen.move(QueenTrack.of(head)), head)).add(way.scale(ahead)).add(rise.scale(above));
    }

    @Nullable
    public static Vec3 skull(QueenEntity queen, QueenHead head, double time) {
        return onHead(queen, head, time, SKULL, SNOUT_RISE);
    }

    @Nullable
    public static Vec3 risenNeck(QueenEntity queen, QueenHead head, double time) {
        return peeking(queen, head, time) ? peekJoint(head).multiply(1.0D, NECK_SHARE, 1.0D) : null;
    }

    public static Vec3 throat(QueenEntity queen, QueenHead head, double time) {
        Vec3 throat = onHead(queen, head, time, THROAT, THROAT_DROP);
        return throat == null ? mouth(queen, head, time) : throat;
    }

    public static boolean turned(QueenEntity queen, QueenHead head, double time) {
        return peeking(queen, head, time) || aiming(queen, head, time);
    }

    public static Vec3 mouth(QueenEntity queen, QueenHead head, double time) {
        Vec3 snout = onHead(queen, head, time, SNOUT, SNOUT_RISE);
        if (snout != null) {
            return snout;
        }
        if (plunging(queen, head, time)) {
            return lean(queen, new Vec3(head.plungeOut(), head.plungeUp(), head.plungeAhead()), time);
        }
        Vec3 rest = new Vec3(head.mouthOut(), head.mouthUp(), head.mouthAhead());
        Lean lean = queen.lean();
        if (lean == null || head == QueenHead.CENTER) {
            return lean(queen, rest, time);
        }
        Vec3 tucked = new Vec3(SIDE_OUT * head.side(), SIDE_UP, SIDE_AHEAD);
        return lean(queen, rest.lerp(tucked, lean.share(time)), time);
    }

    public static Vec3 lean(QueenEntity queen, Vec3 local, double time) {
        Lean lean = queen.lean();
        return lean == null ? local : lean.apply(local, time);
    }

    public record Lean(float from, float to, long start, long end, boolean under) {
        private static final double MOST = Math.PI * 0.5D;

        public double pitch(double time) {
            double part = Math.clamp((time - this.start) / Math.max(1.0D, this.end - this.start), 0.0D, 1.0D);
            return Mth.lerp(MotionPath.Ease.SMOOTH.apply(part), this.from, this.to);
        }

        public double share(double time) {
            return Math.abs(this.to) > MOST + 0.01D ? 0.0D : Math.clamp(this.pitch(time) / MOST, 0.0D, 1.0D);
        }

        public Vec3 apply(Vec3 local, double time) {
            double pitch = this.pitch(time);
            double sin = Math.sin(pitch);
            double cos = Math.cos(pitch);
            return new Vec3(local.x, local.y * cos - local.z * sin, local.z * cos + local.y * sin);
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putFloat("From", this.from);
            tag.putFloat("To", this.to);
            tag.putLong("Start", this.start);
            tag.putLong("End", this.end);
            tag.putBoolean("Under", this.under);
            return tag;
        }

        @Nullable
        public static Lean load(CompoundTag tag) {
            return tag.contains("To") ? new Lean(tag.getFloatOr("From", 0.0F), tag.getFloatOr("To", 0.0F), tag.getLongOr("Start", 0L), tag.getLongOr("End", 0L), tag.getBooleanOr("Under", false)) : null;
        }
    }
}
