package com.craisinlord.antarchy.content.entity.hercules;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.antarchy.content.entity.hercules.HerculesPath.Knot;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class AirRaid extends HerculesAttack {
    private static final double HALF_WIDTH = 2.2D;
    private static final double SWOOP_LENGTH = 23.0D;
    private static final double LANDING_LENGTH = 20.5D;
    private static final double SPEED = 1.68D;
    private static final double GRAB_REACH = 2.95D;
    private static final double[] GRAB_DISTANCES = {13.4D, 11.5D, 9.5D};
    private static final double LEAST_HEADROOM = 7.0D;
    private static final double CRUISE = 5.4D;
    private static final double BODY_HEIGHT = 4.5D;
    private static final double ORBIT = 10.0D;
    private static final double MOST_LIFT = 8.0D;
    private static final double LIFT_STEP = 2.0D;
    private static final int LANDINGS_TRIED = 8;
    private static final int[] FAR_APART_FIRST = {0, 4, 2, 6, 1, 3, 5, 7};
    private static final int LEAVE = 18;
    private static final int SWOOP_MARK = 28;
    private static final int SWOOP = 62;
    private static final int CLIMB = 86;
    private static final int DROP_MARK = 123;
    private static final int RELEASE = 145;
    private static final int DROP = 157;
    private static final int LAND_MARK = 178;
    private static final int LAND = 212;
    private static final int END = 250;

    private Vec3 swoopFrom;
    private double swoopAngle;
    private double grabAt;
    @Nullable
    private HerculesRockEntity rock;
    private double forcedAngle = Double.NaN;
    private List<Knot> approach = List.of();

    AirRaid(HerculesFight fight) {
        super(fight);
    }

    @Override
    boolean prepare() {
        Vec3 here = this.fight.spot();
        if (this.fight.terrain().headroom(here.x, here.z, here.y, LEAST_HEADROOM) < LEAST_HEADROOM || !this.chooseSwoop(here)) {
            return false;
        }
        this.act(0, HerculesAction.TAKE_OFF, 0);
        this.at(0, () -> this.boss.soundAlong(AntarchySoundEvents.HERCULES_BEETLE_FLY.get(), 2.2F, 0.6F));
        this.each(0, LEAVE + 10, tick -> {
            if (tick % 3 == 0) {
                this.fight.effects().wash(this.fight.floor().onGround(this.boss.getX(), this.boss.getZ()));
            }
        });
        this.act(26, HerculesAction.FLY, 0);
        this.at(LEAVE, () -> this.boss.follow(HerculesPath.flight(this.time(LEAVE), Vec3.ZERO, this.approach)));
        this.each(LEAVE, LAND, tick -> this.steer(tick));
        this.each(30, LAND, tick -> {
            if (tick % 48 == 0) {
                this.boss.soundAlong(AntarchySoundEvents.HERCULES_BEETLE_FLY.get(), 2.0F, 0.7F);
            }
        });
        this.at(SWOOP_MARK, () -> this.fight.lane(this.swoopFrom, this.swoopAngle, HALF_WIDTH, SWOOP_LENGTH, this.time(SWOOP_MARK), this.time(SWOOP), 17,
                this.fight.runDamage(), this.boss::position));
        this.at(SWOOP - 12, () -> this.forcedAngle = this.swoopAngle);
        this.act(SWOOP - 1, HerculesAction.FLY_GRAB, 0);
        this.each(SWOOP, SWOOP + 15, tick -> {
            double along = Mth.clamp((tick - SWOOP) * SPEED - 1.0D, 0.0D, SWOOP_LENGTH);
            this.fight.terrain().smash(this.swoopFrom, this.swoopAngle, along, Math.min(SWOOP_LENGTH, along + 7.0D), HALF_WIDTH, this.swoopFrom.y, 5);
        });
        int grab = SWOOP + (int) Math.round(3.2D + (this.grabAt - GRAB_REACH - 3.4D) / SPEED);
        this.at(grab, this::grab);
        this.at(CLIMB - 3, () -> this.forcedAngle = Double.NaN);
        this.act(CLIMB - 2, HerculesAction.FLY, 0);
        this.at(CLIMB - 2, () -> this.turnAround(CLIMB - 2));
        this.at(DROP_MARK, this::lineUpDrop);
        this.act(RELEASE - 6, HerculesAction.FLY_DROP, 0);
        this.act(RELEASE + 16, HerculesAction.FLY, 0);
        this.at(LAND_MARK, this::lineUpLanding);
        return true;
    }

    private boolean chooseSwoop(Vec3 here) {
        Vec3 target = this.fight.targetSpot();
        List<HerculesRockEntity> standing = this.fight.placed(HerculesRockShape.SLAB);
        if (!standing.isEmpty()) {
            HerculesRockEntity newest = standing.get(standing.size() - 1);
            Vec3 base = newest.base();
            List<Double> angles = new ArrayList<>();
            if (HerculesFight.flatDistance(base, target) > 1.5D) {
                angles.add(HerculesFight.angleTo(base, target));
            }
            for (int i = 0; i < 8; i++) {
                angles.add(HerculesFight.angleTo(here, base) + i * Math.PI / 4.0D);
            }
            for (double angle : angles) {
                if (this.swoopFits(base, angle)) {
                    this.rock = newest;
                    return true;
                }
            }
            return false;
        }
        for (int i = 0; i < 12; i++) {
            double angle = HerculesFight.angleTo(here, target) + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * Math.PI / 6.0D;
            if (this.swoopFits(HerculesFight.off(target, angle, -3.0D, 0.0D), angle)) {
                return true;
            }
        }
        return false;
    }

    private boolean swoopFits(Vec3 grab, double angle) {
        for (double distance : GRAB_DISTANCES) {
            Vec3 from = HerculesFight.off(grab, angle, -distance, 0.0D);
            if (this.laneOpen(from, angle, SWOOP_LENGTH)) {
                this.swoopFrom = this.fight.floor().onGround(from.x, from.z);
                this.swoopAngle = angle;
                this.grabAt = distance;
                List<Knot> found = this.clearSwoop();
                if (found != null) {
                    this.approach = found;
                    return true;
                }
            }
        }
        return false;
    }

    private boolean laneOpen(Vec3 from, double angle, double length) {
        double base = this.fight.spot().y;
        for (double along = 0.0D; along <= length; along += 1.0D) {
            for (double side = -1.5D; side <= 1.5D; side += 1.5D) {
                Vec3 at = HerculesFight.off(from, angle, along, side);
                double height = this.fight.floor().height(at.x, at.z);
                if (Math.abs(height - base) > 2.0D && side == 0.0D && this.fight.floor().open(at.x, at.z)
                        || this.fight.terrain().obstacleAt(at.x, at.z, base + 1.0D) == HerculesTerrain.Obstacle.WALL
                        || !this.fight.floor().open(at.x, at.z) && Math.hypot(at.x - this.boss.getX(), at.z - this.boss.getZ()) > 28.0D) {
                    return false;
                }
            }
        }
        return true;
    }

    @Nullable
    private List<Knot> clearSwoop() {
        double first = this.canFly(HerculesFight.off(this.swoopFrom, this.swoopAngle, SWOOP_LENGTH, 4.0D)) ? 4.0D : -4.0D;
        for (double exitSide : new double[] {first, -first}) {
            List<Knot> found = this.overWalls(this.swoopKnots(exitSide), Vec3.ZERO, new int[] {1, 6}, 0.0D, 40.0D, 63.0D, 68.0D);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    @Nullable
    private List<Knot> overWalls(List<Knot> knots, Vec3 slope, int[] lifted, double... spans) {
        for (double lift = 0.0D; lift <= MOST_LIFT; lift += LIFT_STEP) {
            List<Knot> tried = new ArrayList<>(knots);
            for (int index : lifted) {
                Knot knot = tried.get(index);
                tried.set(index, new Knot(knot.tick(), knot.at().add(0.0D, lift, 0.0D)));
            }
            if (this.clear(HerculesPath.flight(0L, slope, tried), spans)) {
                return tried;
            }
        }
        return null;
    }

    private boolean clear(HerculesPath path, double... spans) {
        AABB body = this.boss.getBoundingBox();
        AABB core = new AABB(body.minX + 0.25D, body.minY + 0.5D, body.minZ + 0.25D, body.maxX - 0.25D, body.maxY - 0.1D, body.maxZ - 0.25D);
        Vec3 origin = this.boss.position();
        for (int first : FAR_APART_FIRST) {
            for (int i = 0; i + 1 < spans.length; i += 2) {
                for (double tick = spans[i] + first; tick <= spans[i + 1]; tick += FAR_APART_FIRST.length) {
                    if (this.boss.level().getBlockCollisions(this.boss, core.move(path.at(tick).subtract(origin))).iterator().hasNext()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private List<Knot> hover(Vec3 here, double ticks) {
        return List.of(new Knot(0.0D, here), new Knot(ticks, here.add(0.0D, 0.6D, 0.0D)));
    }

    private List<Knot> swoopKnots(double exitSide) {
        Vec3 here = this.boss.position();
        double base = this.swoopFrom.y;
        return List.of(
                new Knot(0.0D, here),
                new Knot(18.0D, this.level(here.lerp(this.swoopFrom, 0.35D), base + 1.6D)),
                new Knot(34.0D, this.level(HerculesFight.off(this.swoopFrom, this.swoopAngle, -1.0D, 0.0D), base + 2.2D)),
                new Knot(44.0D, this.level(this.swoopFrom, base + 1.6D)),
                new Knot(47.2D, this.level(HerculesFight.off(this.swoopFrom, this.swoopAngle, 3.4D, 0.0D), base - 1.1D)),
                new Knot(57.0D, this.level(HerculesFight.off(this.swoopFrom, this.swoopAngle, 3.4D + 9.8D * SPEED, 0.0D), base - 0.9D)),
                new Knot(68.0D, this.level(HerculesFight.off(this.swoopFrom, this.swoopAngle, SWOOP_LENGTH, exitSide), base + this.cruise(HerculesFight.off(this.swoopFrom, this.swoopAngle, SWOOP_LENGTH, exitSide)) * 0.6D)));
    }

    private Vec3 level(Vec3 at, double y) {
        return new Vec3(at.x, y, at.z);
    }

    private double cruise(Vec3 at) {
        double ground = this.fight.floor().height(at.x, at.z);
        return Mth.clamp(this.fight.terrain().headroom(at.x, at.z, ground, 12.0D) - BODY_HEIGHT, 1.5D, CRUISE);
    }

    private boolean canFly(Vec3 at) {
        return this.fight.floor().open(at.x, at.z)
                && this.fight.terrain().headroom(at.x, at.z, this.fight.floor().height(at.x, at.z), 6.0D) >= 6.0D;
    }

    private Vec3 orbitPoint(Vec3 center, double angle) {
        for (double radius = ORBIT; radius >= 2.0D; radius -= 1.0D) {
            Vec3 at = HerculesFight.off(center, angle, radius, 0.0D);
            if (this.canFly(at)) {
                return this.level(at, this.fight.floor().height(at.x, at.z) + this.cruise(at));
            }
        }
        return this.level(center, this.fight.floor().height(center.x, center.z) + this.cruise(center));
    }

    private void fly(int tick, List<Knot> knots) {
        this.boss.follow(HerculesPath.flight(this.time(tick), this.boss.pathVelocity(), knots));
    }

    private void flyOrHover(int tick, List<Knot> knots, int[] lifted, double ticks) {
        List<Knot> found = this.overWalls(knots, this.boss.pathVelocity(), lifted, 0.0D, ticks);
        if (found != null) {
            this.fly(tick, found);
        } else {
            this.boss.follow(HerculesPath.flight(this.time(tick), Vec3.ZERO, this.hover(this.boss.position(), ticks)));
        }
    }

    private void steer(int tick) {
        if (!Double.isNaN(this.forcedAngle)) {
            this.fight.face(this.forcedAngle, 16.0F);
            return;
        }
        Vec3 velocity = this.boss.pathVelocity();
        if (velocity.horizontalDistance() > 0.12D) {
            this.fight.face(Math.atan2(velocity.x, velocity.z), 13.0F);
        }
    }

    private void grab() {
        Vec3 spot = HerculesFight.off(this.swoopFrom, this.swoopAngle, this.grabAt, 0.0D);
        Vec3 at = this.fight.floor().onGround(spot.x, spot.z);
        if (this.rock == null || this.rock.isRemoved()) {
            BlockState[] blocks = this.fight.terrain().slice(at, this.swoopAngle, 4, 3);
            this.rock = this.fight.rock(HerculesRockShape.SLAB, blocks, at.add(0.0D, -1.0D, 0.0D), this.swoopAngle);
            this.fight.terrain().hole(at, 1.6D);
        }
        this.rock.hold(4);
        this.boss.hold(this.rock);
        this.fight.effects().burst(at, 1.4D);
        this.boss.soundAt(at, SoundEvents.ROOTED_DIRT_BREAK, 2.4F, 0.5F);
        this.fight.shake(at, 0.5F, 7);
        this.fight.lookAgain();
    }

    private int turnOf(Vec3 center) {
        Vec3 out = this.boss.position().subtract(center);
        Vec3 velocity = this.boss.pathVelocity();
        return out.z * velocity.x - out.x * velocity.z >= 0.0D ? 1 : -1;
    }

    private void turnAround(int tick) {
        Vec3 center = this.fight.aimSpot();
        double angle = HerculesFight.angleTo(center, this.boss.position());
        int turn = this.turnOf(center);
        this.flyOrHover(tick, List.of(new Knot(0.0D, this.boss.position()),
                new Knot(13.0D, this.orbitPoint(center, angle + turn * 0.9D)),
                new Knot(26.0D, this.orbitPoint(center, angle + turn * 1.9D)),
                new Knot(39.0D, this.orbitPoint(center, angle + turn * 2.9D)),
                new Knot(52.0D, this.orbitPoint(center, angle + turn * 3.8D))), new int[] {1, 2, 3, 4}, 52.0D);
    }

    private void lineUpDrop() {
        Vec3 aimed = this.fight.aimSpot();
        Vec3 here = this.boss.position();
        double inbound = HerculesFight.angleTo(here, aimed);
        int turn = this.turnOf(aimed);
        Vec3 over = HerculesFight.off(aimed, inbound, -2.6D, 0.0D);
        double high = aimed.y + this.cruise(aimed);
        double outbound = HerculesFight.angleTo(aimed, here) + Math.PI;
        List<Knot> found = this.overWalls(List.of(new Knot(0.0D, here),
                new Knot(12.0D, this.level(here.lerp(over, 0.5D), high)),
                new Knot(RELEASE - DROP_MARK, this.level(over, high)),
                new Knot(34.0D, this.orbitPoint(aimed, outbound)),
                new Knot(45.0D, this.orbitPoint(aimed, outbound + turn * 0.8D)),
                new Knot(57.0D, this.orbitPoint(aimed, outbound + turn * 1.7D))), this.boss.pathVelocity(), new int[] {1, 2, 3, 4, 5}, 0.0D, 57.0D);
        Vec3 target;
        if (found != null) {
            target = aimed;
            this.fly(DROP_MARK, found);
        } else {
            Vec3 ahead = HerculesFight.off(here, this.fight.facing(), 5.0D, 0.0D);
            target = this.fight.floor().onGround(ahead.x, ahead.z);
            this.boss.follow(HerculesPath.flight(this.time(DROP_MARK), Vec3.ZERO, this.hover(here, 57.0D)));
        }
        this.fight.circle(target, 3.0D, this.time(DROP_MARK), this.time(DROP), this.fight.slamDamage() * 1.2F, 1.1D, () -> {
            this.rock.crumble();
            this.fight.terrain().hole(target, 1.9D);
            this.fight.effects().burst(target, 2.6D);
            this.fight.shake(target, 0.8F, 10);
            this.fight.lookAgain();
        });
        this.at(RELEASE, () -> {
            Vec3 tip = HerculesFight.off(this.boss.position(), this.fight.facing(), 5.0D, 0.0D).add(0.0D, 2.0D, 0.0D);
            this.boss.hold(null);
            this.rock.fly(MotionPath.from(this.time(RELEASE), tip).to(DROP - RELEASE, target.add(0.0D, 0.8D, 0.0D), MotionPath.Ease.IN).build(), 0.5F);
        });
    }

    private void lineUpLanding() {
        this.fight.lookAgain();
        Vec3 target = this.fight.aimSpot();
        Vec3 here = this.boss.position();
        Vec3 heading = this.boss.pathVelocity();
        List<double[]> options = new ArrayList<>();
        for (int i = 0; i < 24; i++) {
            double tried = i * Math.PI / 12.0D;
            for (double back = 12.0D; back >= 9.0D; back -= 1.5D) {
                Vec3 start = HerculesFight.off(target, tried, -back, 0.0D);
                double distance = HerculesFight.flatDistance(here, start);
                double cost = Math.abs(distance - 12.0D) - heading.normalize().dot(start.subtract(here).normalize()) * 5.0D
                        - heading.normalize().dot(HerculesFight.direction(tried)) * 2.0D;
                options.add(new double[] {cost, start.x, start.z, tried});
            }
        }
        options.sort((a, b) -> Double.compare(a[0], b[0]));
        Vec3 from = null;
        double angle = 0.0D;
        List<Knot> approach = null;
        int attempts = 0;
        for (int i = 0; i < options.size() && attempts < LANDINGS_TRIED && approach == null; i++) {
            double[] option = options.get(i);
            Vec3 start = new Vec3(option[1], target.y, option[2]);
            if (!this.canFly(start) || !this.laneOpen(start, option[3], LANDING_LENGTH)) {
                continue;
            }
            attempts++;
            from = this.fight.floor().onGround(option[1], option[2]);
            angle = option[3];
            approach = this.overWalls(this.landingKnots(here, from, angle), this.boss.pathVelocity(), new int[] {1}, 0.0D, 32.0D);
        }
        if (approach == null) {
            this.setDown();
            return;
        }
        Vec3 start = from;
        double lane = angle;
        double base = start.y;
        this.fly(LAND_MARK, approach);
        this.fight.lane(start, lane, HALF_WIDTH, LANDING_LENGTH, this.time(LAND_MARK), this.time(LAND), 19, this.fight.runDamage(), this.boss::position);
        this.at(LAND - 17, () -> this.forcedAngle = lane);
        this.act(LAND, HerculesAction.FLY_LAND, 0);
        this.at(LAND - 1, () -> this.boss.sound(AntarchySoundEvents.HERCULES_BEETLE_HURT.get(), 1.6F, 0.7F));
        this.at(LAND + 4, () -> {
            this.fight.effects().burst(this.boss.position(), 2.2D);
            this.fight.shake(this.boss.position(), 0.8F, 14);
            this.boss.follow(HerculesPath.overGround(MotionPath.from(this.time(LAND + 4), this.level(HerculesFight.off(start, lane, 7.5D, 0.0D), 0.0D))
                    .to(6.0D, this.level(HerculesFight.off(start, lane, 14.5D, 0.0D), 0.0D), MotionPath.Ease.LINEAR)
                    .to(10.0D, this.level(HerculesFight.off(start, lane, 19.0D, 0.0D), 0.0D), MotionPath.Ease.OUT).build()));
        });
        this.each(LAND, LAND + 19, tick -> {
            double along = HerculesFight.flatDistance(start, this.boss.position());
            this.fight.terrain().smash(start, lane, Math.max(0.0D, along - 2.0D), Math.min(LANDING_LENGTH, along + 7.0D), HALF_WIDTH, base, 5);
            if (tick > LAND + 4 && along > 5.0D) {
                this.fight.effects().gallop(this.boss.position());
            }
        });
        this.at(END, () -> this.endAt(END));
    }

    private List<Knot> landingKnots(Vec3 here, Vec3 start, double lane) {
        double base = start.y;
        return List.of(new Knot(0.0D, here),
                new Knot(15.0D, this.level(here.lerp(HerculesFight.off(start, lane, -2.5D, 0.0D), 0.55D), base + 3.8D)),
                new Knot(26.0D, this.level(HerculesFight.off(start, lane, -2.0D, 0.0D), base + 3.1D)),
                new Knot(32.0D, this.level(start, base + 2.8D)),
                new Knot(38.0D, this.level(HerculesFight.off(start, lane, 7.5D, 0.0D), base)),
                new Knot(44.0D, this.level(HerculesFight.off(start, lane, 14.5D, 0.0D), base)),
                new Knot(54.0D, this.level(HerculesFight.off(start, lane, 19.0D, 0.0D), base)));
    }

    private void setDown() {
        Vec3 here = this.boss.position();
        Vec3 roomy = this.fight.roomySpot(here, 2.0D);
        List<Knot> found = this.overWalls(List.of(new Knot(0.0D, here),
                new Knot(20.0D, roomy.add(0.0D, 2.5D, 0.0D)),
                new Knot(LAND - LAND_MARK, roomy)), this.boss.pathVelocity(), new int[] {1}, 0.0D, LAND - LAND_MARK - 3.0D);
        Vec3 spot;
        if (found != null) {
            spot = roomy;
            this.fly(LAND_MARK, found);
        } else {
            spot = this.fight.floor().onGround(here.x, here.z);
            this.boss.follow(HerculesPath.flight(this.time(LAND_MARK), Vec3.ZERO, List.of(new Knot(0.0D, here), new Knot(LAND - LAND_MARK, spot))));
        }
        this.fight.unmarked(spot, 3.3D, this.time(LAND_MARK), this.time(LAND), this.fight.slamDamage(), 1.0D, () -> {
            this.fight.effects().burst(spot, 2.6D);
            this.fight.shake(spot, 0.6F, 8);
            this.boss.stay();
        });
        this.act(LAND + 1, HerculesAction.STANCE, 0);
        this.at(LAND + 12, () -> this.endAt(LAND + 12));
    }
}
