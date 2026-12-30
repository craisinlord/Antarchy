package com.craisinlord.antarchy.content.entity.hercules;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.HerculesBeetleEntity;
import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.anthology.boss.ground.GroundSurface;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.IntConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class HerculesRun {
    static final double HALF_WIDTH = 2.0D;
    static final double SHORTEST_LANE = 14.0D;
    private static final double SPEED = 2.4D;
    private static final double TRENCH_SPILL = 1.0D;
    private static final double TRENCH_HALF_WIDTH = 1.4D;
    private static final double TRENCH_LAG = 3.0D;
    private static final double LONGEST_LANE = 29.0D;
    private static final double PAST_TARGET = 13.0D;
    private static final double STEP = 0.5D;
    private static final double THICKEST_WALL = 4.5D;
    private static final double POKE = 0.9D;
    private static final double TRIP_BEFORE_EDGE = 6.51D;
    private static final double LAND_PAST_EDGE = 7.68D;
    private static final double SLIDE = 1.1D;
    private static final double LEAST_ROOM_PAST_EDGE = 7.0D;
    private static final double SMALLEST_TRAP_RUN = 4.0D;
    private static final double HOP_HEIGHT = 2.6D;
    private static final double HOP_LANDING = 5.4D;
    private static final int WINDUP_TICKS = 20;
    private static final int SKID_TICKS = 16;
    private static final double[] TUMBLE = {-6.51D, -6.45D, -6.25D, -5.88D, -5.3D, -4.5D, -3.49D, -2.28D, -0.89D, 0.6D, 2.15D, 3.67D, 5.06D, 6.25D, 7.13D, 7.63D, 7.68D};

    private final HerculesFight fight;
    private final HerculesBeetleEntity boss;
    final Vec3 from;
    final double angle;
    private final double[] ground;
    private final boolean wall;
    final double clear;
    private double travel;
    private double lane;
    private Outcome outcome = Outcome.SKID;
    @Nullable
    private HerculesRockEntity trap;
    private double edge;
    private double tumbleScale = 1.0D;
    private final List<HerculesRockEntity> broken = new ArrayList<>();
    private double hopAt = -1.0D;
    @Nullable
    private BiConsumer<HerculesRockEntity, Double> onSmash;

    private HerculesRun(HerculesFight fight, Vec3 from, double angle, double limit) {
        this.fight = fight;
        this.boss = fight.boss();
        this.from = from;
        this.angle = angle;
        this.ground = new double[(int) (limit / STEP) + 2];
        double distance = 0.0D;
        double height = from.y;
        double thickness = 0.0D;
        boolean blocked = false;
        int index = 0;
        this.ground[0] = height;
        while (distance < limit) {
            double next = distance + STEP;
            Vec3 middle = HerculesFight.off(from, angle, next, 0.0D);
            double ahead = GroundSurface.height(fight.level(), Mth.floor(middle.x), Mth.floor(middle.z), height);
            boolean rises = !Double.isNaN(ahead) && ahead > height + 1.1D;
            if (Double.isNaN(ahead) && thickness <= 0.0D && this.open(middle, height) || !Double.isNaN(ahead) && ahead < height - 1.6D || Math.abs(height - from.y) > 3.0D) {
                blocked = true;
                break;
            }
            double level = rises || Double.isNaN(ahead) ? height : ahead;
            HerculesTerrain.Obstacle worst = HerculesTerrain.Obstacle.NONE;
            for (double side = -1.5D; side <= 1.5D; side += 1.5D) {
                Vec3 spot = HerculesFight.off(from, angle, next, side);
                HerculesTerrain.Obstacle here = fight.terrain().obstacleAt(spot.x, spot.z, Math.max(level, height));
                if (here.ordinal() > worst.ordinal()) {
                    worst = here;
                }
            }
            if (worst == HerculesTerrain.Obstacle.WALL) {
                blocked = true;
                break;
            }
            thickness = worst == HerculesTerrain.Obstacle.BREAKABLE ? thickness + STEP : 0.0D;
            if (thickness > THICKEST_WALL) {
                distance = Math.max(0.0D, distance - thickness + STEP);
                blocked = true;
                break;
            }
            height = level;
            distance = next;
            this.ground[++index] = height;
        }
        for (int i = index + 1; i < this.ground.length; i++) {
            this.ground[i] = height;
        }
        this.clear = distance;
        this.wall = blocked;
    }

    private boolean open(Vec3 at, double height) {
        return GroundSurface.shape(this.fight.level(), BlockPos.containing(at.x, height + 0.5D, at.z)).isEmpty();
    }

    @Nullable
    static HerculesRun plan(HerculesFight fight, Vec3 target) {
        Vec3 from = fight.spot();
        double distance = HerculesFight.flatDistance(from, target);
        double angle = distance < 0.5D ? fight.facing() : HerculesFight.angleTo(from, target);
        HerculesRun run = new HerculesRun(fight, from, angle, Math.clamp(distance + PAST_TARGET, 20.0D, LONGEST_LANE));
        run.resolve(distance);
        return run.lane >= SHORTEST_LANE || run.trap != null ? run : null;
    }

    @Nullable
    static HerculesRun through(HerculesFight fight, HerculesRockEntity rock, BiConsumer<HerculesRockEntity, Double> onSmash) {
        Vec3 from = fight.spot();
        double distance = HerculesFight.flatDistance(from, rock.base());
        HerculesRun run = new HerculesRun(fight, from, HerculesFight.angleTo(from, rock.base()), Math.min(LONGEST_LANE, Math.max(20.0D, distance + PAST_TARGET)));
        run.onSmash = onSmash;
        run.resolve(distance);
        return run.lane >= SHORTEST_LANE && run.broken.contains(rock) ? run : null;
    }

    private void resolve(double targetDistance) {
        this.travel = this.clear - (this.wall ? HerculesFight.HORN_DOWN : HerculesFight.HORN_LEVEL);
        this.lane = Math.min(this.clear, this.travel + HerculesFight.HORN_LEVEL);
        List<HerculesRockEntity> inLane = new ArrayList<>();
        for (HerculesRockShape shape : new HerculesRockShape[] {HerculesRockShape.SLAB, HerculesRockShape.LEDGE}) {
            for (HerculesRockEntity rock : this.fight.placed(shape)) {
                double along = this.along(rock);
                if (along > 1.0D && along < this.clear && Math.abs(this.across(rock)) < this.reachAcross(rock) + 0.2D) {
                    inLane.add(rock);
                }
            }
        }
        inLane.sort(Comparator.comparingDouble(this::along));
        HerculesRockEntity hopOver = null;
        for (HerculesRockEntity rock : inLane) {
            double along = this.along(rock);
            boolean between = along < targetDistance + 0.6D;
            boolean ledge = rock.shape() == HerculesRockShape.LEDGE;
            if (this.onSmash == null && between && (ledge ? this.canFlip(rock) : this.canStick(rock))) {
                if (hopOver != null && this.hopAt + HOP_LANDING >= this.travel) {
                    this.broken.add(hopOver);
                    this.hopAt = -1.0D;
                }
                return;
            }
            if (ledge && this.hopAt < 0.0D && along > 8.0D && along + HOP_LANDING < this.travel) {
                this.hopAt = along;
                hopOver = rock;
            } else {
                this.broken.add(rock);
            }
        }
    }

    private boolean canStick(HerculesRockEntity rock) {
        double stop = this.along(rock) - this.reachAlong(rock) + HerculesRockEntity.SLAB_HALF_THICKNESS - HerculesFight.HORN_LEVEL + POKE;
        if (this.fight.chooser().lastTrick() == HerculesChooser.Trick.ROCK || stop < SMALLEST_TRAP_RUN) {
            return false;
        }
        this.trap = rock;
        this.travel = stop;
        this.lane = this.along(rock) + 1.2D;
        this.outcome = this.boss.stage() >= 2 ? Outcome.HAMMER : Outcome.STUCK;
        return true;
    }

    private boolean canFlip(HerculesRockEntity rock) {
        double near = this.along(rock) - this.reachAlong(rock);
        double room = this.clear - near;
        if (this.fight.chooser().lastTrick() == HerculesChooser.Trick.LEDGE || near - TRIP_BEFORE_EDGE < SMALLEST_TRAP_RUN || room < LEAST_ROOM_PAST_EDGE) {
            return false;
        }
        this.trap = rock;
        this.edge = near;
        this.travel = near - TRIP_BEFORE_EDGE;
        this.tumbleScale = Math.clamp((room - 1.5D - SLIDE) / LAND_PAST_EDGE, 0.55D, 1.0D);
        this.lane = near + LAND_PAST_EDGE * this.tumbleScale + SLIDE + 1.6D;
        this.outcome = Outcome.FLIP;
        return true;
    }

    private double along(HerculesRockEntity rock) {
        Vec3 base = rock.base();
        return (base.x - this.from.x) * Math.sin(this.angle) + (base.z - this.from.z) * Math.cos(this.angle);
    }

    private double across(HerculesRockEntity rock) {
        Vec3 base = rock.base();
        return (base.x - this.from.x) * Math.cos(this.angle) - (base.z - this.from.z) * Math.sin(this.angle);
    }

    private double reachAcross(HerculesRockEntity rock) {
        double turn = rock.angle() - this.angle;
        return Math.abs(Math.cos(turn)) * halfWidth(rock) + Math.abs(Math.sin(turn)) * halfDepth(rock);
    }

    private double reachAlong(HerculesRockEntity rock) {
        double turn = rock.angle() - this.angle;
        return Math.abs(Math.cos(turn)) * halfDepth(rock) + Math.abs(Math.sin(turn)) * halfWidth(rock);
    }

    private static double halfWidth(HerculesRockEntity rock) {
        return rock.shape() == HerculesRockShape.LEDGE ? HerculesRockEntity.LEDGE_HALF_WIDTH : HerculesRockEntity.SLAB_HALF_WIDTH;
    }

    private static double halfDepth(HerculesRockEntity rock) {
        return rock.shape() == HerculesRockShape.LEDGE ? HerculesRockEntity.LEDGE_DEPTH * 0.5D : HerculesRockEntity.SLAB_HALF_THICKNESS;
    }

    boolean trapped() {
        return this.trap != null;
    }

    private double groundAt(double along) {
        return this.ground[Math.clamp((int) Math.round(along / STEP), 0, this.ground.length - 1)];
    }

    Vec3 pointAt(double along) {
        Vec3 at = HerculesFight.off(this.from, this.angle, along, 0.0D);
        return new Vec3(at.x, this.groundAt(along), at.z);
    }

    void schedule(HerculesAttack attack, int mark, int strike, IntConsumer done) {
        int length = Mth.ceil(this.travel / SPEED);
        int arrive = strike + length;
        int hold = length + (this.outcome == Outcome.FLIP ? TUMBLE.length : 1);
        attack.at(mark, () -> {
            this.fight.lane(this.from, this.angle, HALF_WIDTH, this.lane, attack.time(mark), attack.time(strike), hold, this.fight.runDamage(), this.boss::position);
            if (this.trap != null) {
                Vec3 ring = this.trap.base();
                this.fight.draw(GroundMark.trap(this.fight.floor().onGround(ring.x, ring.z),
                        this.outcome == Outcome.FLIP ? 3.5D : 2.6D, attack.time(mark), attack.time(arrive)));
            }
            this.fight.face(this.angle, 9.0F);
            this.boss.stay();
        });
        attack.at(Math.max(mark, strike - WINDUP_TICKS), () -> {
            this.boss.startAction(HerculesAction.WINDUP, attack.time(strike - WINDUP_TICKS));
            this.boss.sound(AntarchySoundEvents.HERCULES_BEETLE_CHARGE_START.get(), 1.6F, 0.75F);
        });
        for (int scrape : new int[] {strike - 20, strike - 9}) {
            attack.at(Math.max(mark, scrape), () -> {
                this.fight.effects().dust(this.boss.position(), 1.6D);
                this.boss.sound(BlockSounds.vanilla("block.gravel.break"), 2.0F, 0.5F);
            });
        }
        attack.at(strike, () -> {
            this.boss.startAction(HerculesAction.CHARGE, attack.time(strike));
            this.boss.follow(this.runPath(attack.time(strike), length));
            this.fight.effects().burst(this.boss.position(), 1.2D);
            this.boss.sound(AntarchySoundEvents.HERCULES_BEETLE_ATTACK.get(), 1.6F, 0.6F);
            this.fight.shake(this.boss.position(), 0.35F, length + 4);
        });
        if (this.hopAt > 0.0D) {
            int hop = strike + (int) Math.round(this.hopAt / SPEED - 6.6D);
            attack.at(hop, () -> this.boss.startAction(HerculesAction.HOP, attack.time(hop)));
            attack.at(hop + 10, () -> {
                this.fight.effects().burst(this.boss.position(), 1.6D);
                this.fight.shake(this.boss.position(), 0.5F, 6);
                if (hop + 11 < arrive) {
                    this.boss.startAction(HerculesAction.CHARGE, attack.time(hop + 10));
                }
            });
        }
        double[] progress = {-1.0D, HerculesFight.HORN_LEVEL - 1.0D};
        attack.each(strike, arrive + 1, tick -> this.plough(tick - strike, progress));
        attack.at(arrive, () -> {
            switch (this.outcome) {
                case SKID -> this.skid(attack, arrive, done);
                case STUCK -> this.stick(attack, arrive, done);
                case HAMMER -> HammerSwings.schedule(attack, this.fight, this.trap, arrive, done);
                case FLIP -> this.flip(attack, arrive, done);
            }
        });
    }

    private HerculesPath runPath(long start, int length) {
        MotionPath.Builder path = MotionPath.from(start, this.flat(0.0D, 0.0D));
        double hopStart = this.hopAt > 0.0D ? this.hopAt / SPEED - 6.6D + 3.0D : Double.MAX_VALUE;
        for (int tick = 1; tick <= length; tick++) {
            double along = Math.min(this.travel, tick * SPEED);
            double air = (tick - hopStart) / 7.0D;
            double height = tick == length || air <= 0.0D || air >= 1.0D ? 0.0D : HOP_HEIGHT * Math.sqrt(Math.sin(air * Math.PI));
            if (this.hopAt > 0.0D || tick == length) {
                path.to(tick == length ? this.travel / SPEED : tick, this.flat(along, height), MotionPath.Ease.LINEAR);
            }
        }
        if (this.outcome == Outcome.SKID && !this.wall) {
            path.to(length + 6.0D, this.flat(this.travel + 1.0D, 0.0D), MotionPath.Ease.OUT);
        }
        return HerculesPath.overGround(path.build());
    }

    private Vec3 flat(double along, double height) {
        Vec3 at = HerculesFight.off(this.from, this.angle, along, 0.0D);
        return new Vec3(at.x, height, at.z);
    }

    private void plough(int tick, double[] progress) {
        double middle = Math.min(this.travel, tick * SPEED);
        double rear = middle - 0.5D;
        double tip = Math.min(this.clear, Math.min(this.travel + HerculesFight.HORN_LEVEL, middle + HerculesFight.HORN_LEVEL + SPEED * 0.5D));
        boolean airborne = this.hopAt > 0.0D && Math.abs(middle - this.hopAt) < SPEED * 3.6D;
        if (tip > progress[1]) {
            for (double at = progress[1]; at < tip; at += 1.0D) {
                double until = Math.min(tip, at + 1.0D);
                List<Vec3> smashed = this.fight.terrain().smash(this.from, this.angle, at, until, HALF_WIDTH + TRENCH_SPILL, this.groundAt(until), 5);
                if (!smashed.isEmpty()) {
                    this.fight.shake(smashed.getFirst(), 0.4F, 5);
                }
            }
            progress[1] = tip;
        }
        if (rear > progress[0] && !airborne) {
            this.fight.effects().gallop(this.pointAt(Math.max(0.0D, rear)));
            for (double dug = Math.ceil(Math.max(0.0D, progress[0] - TRENCH_LAG)); dug < rear - TRENCH_LAG; dug += 1.0D) {
                this.fight.terrain().hole(this.pointAt(dug), TRENCH_HALF_WIDTH);
            }
        }
        progress[0] = Math.max(progress[0], rear);
        for (HerculesRockEntity rock : List.copyOf(this.broken)) {
            if (this.along(rock) - this.reachAlong(rock) <= tip) {
                if (this.onSmash != null && rock.shape() == HerculesRockShape.SLAB && !rock.isRemoved()) {
                    this.onSmash.accept(rock, this.angle);
                }
                rock.crumble();
                this.broken.remove(rock);
                this.fight.lookAgain();
            }
        }
    }

    private void skid(HerculesAttack attack, int arrive, IntConsumer done) {
        this.boss.startAction(HerculesAction.SKID, attack.time(arrive));
        this.fight.effects().dust(this.boss.position(), 2.4D);
        this.boss.sound(BlockSounds.vanilla("block.gravel.break"), 2.0F, 0.6F);
        attack.at(arrive + SKID_TICKS, () -> done.accept(arrive + SKID_TICKS));
    }

    private void stick(HerculesAttack attack, int jam, IntConsumer done) {
        HerculesRockEntity rock = this.trap;
        this.boss.startAction(HerculesAction.STUCK, attack.time(jam - 2));
        Vec3 face = rock.base().add(0.0D, 1.4D, 0.0D);
        this.fight.effects().knock(face, rock.block(5));
        this.fight.shake(face, 0.8F, 8);
        rock.jolt();
        for (int pull : new int[] {27, 41, 55}) {
            attack.at(jam + pull, () -> {
                rock.jolt();
                this.boss.soundAt(face, BlockSounds.vanilla("block.rooted_dirt.break"), 1.8F, 0.5F);
                this.fight.effects().dust(rock.base(), 1.2D);
            });
        }
        attack.at(jam + 76, () -> {
            rock.crumble();
            this.fight.shake(face, 0.45F, 6);
            this.fight.chooser().learn(HerculesChooser.Trick.ROCK);
            this.fight.lookAgain();
        });
        attack.at(jam + 96, () -> done.accept(jam + 96));
    }

    private void flip(HerculesAttack attack, int trip, IntConsumer done) {
        HerculesRockEntity ledge = this.trap;
        this.fight.face(this.angle, 0.0F);
        this.boss.startAction(HerculesAction.FLIP, attack.time(trip - 2));
        MotionPath.Builder path = MotionPath.from(attack.time(trip), this.flat(this.edge + TUMBLE[0], 0.0D));
        for (int i = 1; i < TUMBLE.length; i++) {
            double past = TUMBLE[i] > 0.0D ? TUMBLE[i] * this.tumbleScale : TUMBLE[i];
            path.to(i, this.flat(this.edge + past, 0.0D), MotionPath.Ease.LINEAR);
        }
        double rest = this.edge + LAND_PAST_EDGE * this.tumbleScale + SLIDE;
        path.to(TUMBLE.length - 1 + 7.0D, this.flat(rest, 0.0D), MotionPath.Ease.OUT);
        this.boss.follow(HerculesPath.overGround(path.build()));
        ledge.jolt();
        this.fight.effects().knock(this.pointAt(this.edge).add(0.0D, 0.8D, 0.0D), ledge.block(2));
        this.fight.shake(this.boss.position(), 0.7F, 8);
        Vec3 landing = this.pointAt(rest);
        attack.at(trip + 10, () -> {
            this.boss.sound(AntarchySoundEvents.HERCULES_BEETLE_HURT.get(), 2.0F, 0.6F);
            ledge.crumble();
            this.fight.lookAgain();
        });
        attack.at(trip + 16, () -> {
            this.fight.effects().burst(landing, 2.6D);
            this.fight.shake(landing, 1.0F, 12);
            this.fight.chooser().learn(HerculesChooser.Trick.LEDGE);
        });
        for (int kick = trip + 34; kick < trip + 92; kick += 9) {
            attack.at(kick, () -> this.boss.sound(SoundEvents.SPIDER_STEP, 1.6F, 0.6F));
        }
        int mark = trip + 91;
        int strike = trip + 118;
        attack.at(mark, () -> {
            this.boss.sound(AntarchySoundEvents.HERCULES_BEETLE_FLY.get(), 1.8F, 0.7F);
            this.fight.unmarked(landing, 3.3D, attack.time(mark), attack.time(strike), this.fight.slamDamage() * 0.7F, 1.2D, () -> {
                this.fight.effects().burst(landing, 1.8D);
                this.fight.shake(landing, 0.5F, 6);
            });
        });
        int over = trip - 2 + HerculesAction.FLIP_LENGTH;
        attack.at(over, () -> {
            this.boss.turnRound();
            this.boss.startAction(HerculesAction.RISEN, attack.time(over));
            this.fight.face(this.boss.facingAngle(), 0.0F);
        });
        attack.at(over + 6, () -> done.accept(over + 6));
    }

    enum Outcome {
        SKID,
        STUCK,
        HAMMER,
        FLIP
    }
}
