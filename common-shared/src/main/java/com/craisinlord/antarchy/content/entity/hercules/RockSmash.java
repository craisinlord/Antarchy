package com.craisinlord.antarchy.content.entity.hercules;

import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class RockSmash extends HerculesAttack {
    private static final int FIRST_TELL = 22;
    private static final int NEXT_TELL = 18;
    private static final int MOST_RUNS = 3;
    private static final double NEAREST_ROCK = 8.0D;
    private static final double FARTHEST_ROCK = 24.0D;
    private static final double WIDEST_AIM = 0.9D;
    private static final double WIDEST_SPRAY = 0.8D;
    private static final double SPRAY_REACH = 16.0D;
    private static final double SPRAY_CLOSEST = 3.0D;
    private static final int SPRAY_TELL = 22;
    private static final double PIECE_RADIUS = 1.5D;
    private static final double PIECE_HEIGHT = 4.0D;
    private static final double ROCK_MIDDLE = 1.4D;
    private static final double[][] FAN = {{-0.7D, 6.0D}, {0.7D, 6.0D}, {-0.35D, 8.5D}, {0.35D, 8.5D}, {-0.18D, 12.0D}, {0.18D, 12.0D}};

    RockSmash(HerculesFight fight) {
        super(fight);
    }

    @Override
    boolean prepare() {
        HerculesRun run = this.plan();
        if (run == null) {
            return false;
        }
        this.go(run, 0, FIRST_TELL, MOST_RUNS - 1);
        return true;
    }

    private void go(HerculesRun run, int mark, int tell, int left) {
        run.schedule(this, mark, mark + tell, done -> this.next(done, left));
    }

    private void next(int tick, int left) {
        this.fight.lookAgain();
        HerculesRun following = left <= 0 ? null : this.plan();
        if (following == null) {
            this.endAt(tick);
        } else {
            this.go(following, tick, NEXT_TELL, left - 1);
        }
    }

    @Nullable
    private HerculesRun plan() {
        Vec3 from = this.fight.spot();
        Vec3 target = this.fight.targetSpot();
        double toTarget = HerculesFight.angleTo(from, target);
        HerculesRun best = null;
        double straightest = WIDEST_AIM;
        for (HerculesRockEntity rock : this.fight.placed(HerculesRockShape.SLAB)) {
            Vec3 base = rock.base();
            double distance = HerculesFight.flatDistance(from, base);
            double off = Math.abs(turn(toTarget, HerculesFight.angleTo(from, base)));
            if (distance < NEAREST_ROCK || distance > FARTHEST_ROCK || off >= straightest
                    || HerculesFight.flatDistance(base, target) > SPRAY_REACH) {
                continue;
            }
            HerculesRun run = HerculesRun.through(this.fight, rock, this::spray);
            if (run != null) {
                best = run;
                straightest = off;
            }
        }
        return best;
    }

    private void spray(HerculesRockEntity rock, double angle) {
        Vec3 base = rock.base();
        Vec3 target = this.fight.targetSpot();
        double lean = Math.max(-WIDEST_SPRAY, Math.min(WIDEST_SPRAY, turn(angle, HerculesFight.angleTo(base, target))));
        double distance = HerculesFight.flatDistance(base, target);
        this.fight.effects().knock(base.add(0.0D, ROCK_MIDDLE, 0.0D), rock.block(5));
        this.fight.shake(base, 0.8F, 8);
        this.piece(rock, base, angle + lean, Math.max(SPRAY_CLOSEST, Math.min(SPRAY_REACH, distance)), 5);
        for (int i = 0; i < FAN.length; i++) {
            this.piece(rock, base, angle + lean + FAN[i][0], FAN[i][1], i % 2 == 0 ? 4 : 5);
        }
    }

    private void piece(HerculesRockEntity rock, Vec3 base, double angle, double distance, int cell) {
        Vec3 wanted = HerculesFight.off(base, angle, distance, 0.0D);
        if (!this.fight.floor().open(wanted.x, wanted.z)) {
            return;
        }
        Vec3 spot = this.fight.floor().onGround(wanted.x, wanted.z);
        long show = this.fight.now();
        long strike = show + SPRAY_TELL;
        if (!this.fight.staysFair(GroundMark.circle(spot, PIECE_RADIUS, show, strike))) {
            return;
        }
        Vec3 source = base.add(0.0D, ROCK_MIDDLE, 0.0D);
        double room = Math.min(this.fight.terrain().headroom(spot.x, spot.z, spot.y, 10.0D), this.fight.terrain().headroom(base.x, base.z, base.y, 10.0D));
        double height = Math.max(0.5D, Math.min(PIECE_HEIGHT, room - ROCK_MIDDLE - 1.0D));
        HerculesRockEntity piece = this.fight.rock(HerculesRockShape.SHARD, new BlockState[] {rock.block(cell)}, source, angle);
        piece.fly(MotionPath.from(show, source).arc(SPRAY_TELL, spot.add(0.0D, 0.4D, 0.0D), MotionPath.Ease.LINEAR, height).build(), 2.5F);
        this.fight.unmarked(spot, PIECE_RADIUS, show, strike, this.fight.slamDamage() * 0.5F, 0.7D, piece::crumble);
    }

    private static double turn(double from, double to) {
        return Math.IEEEremainder(to - from, Math.PI * 2.0D);
    }
}
