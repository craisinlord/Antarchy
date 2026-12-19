package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.craisinlord.antarchy.content.worldgen.elythia.KingsTreeGridFeature;
import com.craisinlord.antarchy.content.worldgen.elythia.KingsTreeWatch;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class KingTree {
    private static final double TREE_REACH = 280.0D;
    private static final double PATROL_RADIUS = 120.0D;
    private static final double PATROL_HEIGHT = 197.0D;
    private static final int PATROL_SEGMENT_TICKS = 40;
    private static final float PATROL_TURN = 4.0F;
    private static final double CORNER_NEAR = 3.0D;
    private static final double OFF_COURSE = 24.0D;
    private static final double BACK_SPEED = 1.1D;
    private static final double[] RINGS = {80.0D, 100.0D, 125.0D, 150.0D, 200.0D, 230.0D};
    private static final double[] LEAVES = {0.0D, 0.5D, -0.5D};
    private static final double ARC = 0.35D;
    private static final double SWAY = 2.0D;
    private static final double PATROL_STEP = Mth.TWO_PI / 40.0D;

    private final KingFight fight;
    @Nullable
    private Vec3 center;
    private double base;
    private double patrolAngle;
    private Vec3 corner = Vec3.ZERO;
    private long cornerAt;

    KingTree(KingFight fight) {
        this.fight = fight;
    }

    public void setHome(Vec3 center, double minimumY, double angle) {
        this.center = new Vec3(center.x, 0.0D, center.z);
        this.base = minimumY - 24.0D;
        this.patrolAngle = angle;
    }

    public boolean isFor(Vec3 center) {
        return this.center != null && Math.abs(this.center.x - center.x) < 1.0D && Math.abs(this.center.z - center.z) < 1.0D;
    }

    public boolean hasHome() {
        return this.center != null;
    }

    public void report() {
        if (this.center != null) {
            KingsTreeWatch.seen(this.fight.level(), this.center, this.fight.boss().position(), this.fight.boss().landing());
        }
    }

    public void fell() {
        if (this.center != null) {
            KingsTreeWatch.fell(this.fight.level(), this.center);
        }
    }

    boolean here() {
        if (this.center == null) {
            return false;
        }
        Vec3 at = this.fight.boss().position();
        return Math.hypot(at.x - this.center.x, at.z - this.center.z) < TREE_REACH && at.y > this.base + 60.0D;
    }

    public void patrol(long now) {
        KingEntity boss = this.fight.boss();
        this.fight.measure();
        if (this.center == null) {
            return;
        }
        this.fight.place().keepPatrolling(now);
        Vec3 pace = this.fight.velocity();
        if (pace.horizontalDistance() > 0.1D) {
            boss.turnTo(Math.atan2(pace.x, pace.z), PATROL_TURN);
        }
        if (boss.hasPath()) {
            return;
        }
        Vec3 at = boss.position();
        boolean lost = this.reach(at) < PATROL_RADIUS - OFF_COURSE || Math.abs(at.y - this.base - PATROL_HEIGHT) > OFF_COURSE;
        if (lost) {
            this.patrolAngle = this.bearing(at);
        }
        this.patrolAngle += PATROL_STEP;
        Vec3 next = new Vec3(this.center.x + Math.sin(this.patrolAngle) * PATROL_RADIUS, this.base + PATROL_HEIGHT
                + Math.sin(this.patrolAngle * 3.0D) * SWAY, this.center.z + Math.cos(this.patrolAngle) * PATROL_RADIUS);
        if (lost) {
            this.goBack(now, at, next, pace);
            return;
        }
        Vec3 from = now == this.cornerAt && this.corner.distanceTo(boss.position()) < CORNER_NEAR ? this.corner : boss.position();
        double distance = from.distanceTo(next);
        int ticks = Math.max(PATROL_SEGMENT_TICKS, (int) (distance / 0.9D));
        this.corner = next;
        this.cornerAt = now + ticks;
        boss.setFlying(true);
        boss.followPath(new Glide(now, from, pace).to(ticks, next).build());
    }

    private void goBack(long now, Vec3 at, Vec3 next, Vec3 pace) {
        List<Vec3> way = this.around(at, next);
        double ticks = length(at, way) / BACK_SPEED;
        this.corner = next;
        this.cornerAt = now + Math.round(ticks);
        this.fight.boss().setFlying(true);
        this.fight.boss().followPath(new Glide(now, at, pace).along(way, 0.0D, ticks).build());
    }

    List<Vec3> around(Vec3 from, Vec3 to) {
        List<List<Vec3>> ways = new ArrayList<>();
        for (double ring : RINGS) {
            for (Climb climb : Climb.values()) {
                for (double leaves : LEAVES) {
                    ways.add(this.around(from, to, ring, climb, 1.0D, leaves));
                    ways.add(this.around(from, to, ring, climb, -1.0D, leaves));
                }
            }
        }
        ways.sort(Comparator.comparingDouble(way -> length(from, way)));
        return new KingRoute(this.fight.level(), KingRoute.KING).clearest(from, ways);
    }

    private List<Vec3> around(Vec3 from, Vec3 to, double ring, Climb climb, double side, double leaves) {
        double start = this.bearing(from) + leaves;
        double turn = Mth.positiveModulo((this.bearing(to) - start) * side, Mth.TWO_PI) * side;
        int arcs = Math.max(1, Mth.ceil(Math.abs(turn) / ARC));
        List<Vec3> way = new ArrayList<>();
        for (int i = 0; i <= arcs; i++) {
            double share = (double) i / arcs;
            double angle = start + turn * share;
            way.add(new Vec3(this.center.x + Math.sin(angle) * ring, Mth.lerp(climb.risen(share), from.y, to.y), this.center.z + Math.cos(angle) * ring));
        }
        way.add(to);
        return way;
    }

    private static double length(Vec3 from, List<Vec3> way) {
        double length = 0.0D;
        Vec3 last = from;
        for (Vec3 point : way) {
            length += point.distanceTo(last);
            last = point;
        }
        return length;
    }

    private enum Climb {
        EVENLY, EARLY, LATE;

        private static final double QUICK = 3.0D;

        double risen(double share) {
            return switch (this) {
                case EVENLY -> share;
                case EARLY -> Math.min(1.0D, share * QUICK);
                case LATE -> Math.max(0.0D, share * QUICK - QUICK + 1.0D);
            };
        }
    }

    private double reach(Vec3 at) {
        return Math.hypot(at.x - this.center.x, at.z - this.center.z);
    }

    private double bearing(Vec3 at) {
        return Math.atan2(at.x - this.center.x, at.z - this.center.z);
    }

    BlockPos bottom() {
        Vec3 center = this.center == null ? Vec3.ZERO : this.center;
        return BlockPos.containing(center.x, this.base + KingsTreeGridFeature.TREE_BOTTOM_Y, center.z);
    }

    Vec3 place(Vec3 spot) {
        Vec3 center = this.center == null ? Vec3.ZERO : this.center;
        return new Vec3(Math.floor(center.x + spot.x) + 0.5D, Math.floor(this.base + KingsTreeGridFeature.TREE_BOTTOM_Y + spot.y), Math.floor(center.z + spot.z) + 0.5D);
    }

    public void save(CompoundTag tag) {
        if (this.center == null) {
            return;
        }
        CompoundTag tree = new CompoundTag();
        tree.putDouble("X", this.center.x);
        tree.putDouble("Z", this.center.z);
        tree.putDouble("Base", this.base);
        tree.putDouble("Angle", this.patrolAngle);
        tag.put("KingTree", tree);
    }

    public void load(CompoundTag tag) {
        if (!tag.contains("KingTree")) {
            return;
        }
        CompoundTag tree = tag.getCompoundOrEmpty("KingTree");
        this.center = new Vec3(tree.getDoubleOr("X", 0.0D), 0.0D, tree.getDoubleOr("Z", 0.0D));
        this.base = tree.getDoubleOr("Base", 0.0D);
        this.patrolAngle = tree.getDoubleOr("Angle", 0.0D);
    }
}
