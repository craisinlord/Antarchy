package com.craisinlord.antarchy.content.entity.hercules;

import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class WreckingRun extends HerculesAttack {
    private static final int FIRST_TELL = 32;
    private static final int NEXT_TELL = 30;
    private static final int[] PIECES = {14, 20, 26};
    private static final int PIECE_TELL = 24;
    private static final double PIECE_RADIUS = 1.4D;
    private static final double PIECE_SPREAD = 5.5D;
    private static final double PIECE_HEIGHT = 7.5D;

    private final int runs;
    private boolean trappedRun;

    WreckingRun(HerculesFight fight, int runs) {
        super(fight);
        this.runs = runs;
    }

    @Override
    boolean prepare() {
        HerculesRun run = HerculesRun.plan(this.fight, this.fight.targetSpot());
        if (run == null) {
            return false;
        }
        this.go(run, 0, FIRST_TELL, this.runs - 1);
        return true;
    }

    private void go(HerculesRun run, int mark, int tell, int left) {
        int strike = mark + tell;
        run.schedule(this, mark, strike, done -> this.next(done, left));
        if (left == this.runs - 1) {
            for (int piece : PIECES) {
                this.at(strike + piece, () -> this.dropPiece(run, strike + piece));
            }
        }
        this.trappedRun = run.trapped();
    }

    private void next(int tick, int left) {
        this.fight.lookAgain();
        HerculesRun following = left <= 0 || this.trappedRun ? null : HerculesRun.plan(this.fight, this.fight.targetSpot());
        if (following == null) {
            this.endAt(tick);
        } else {
            this.go(following, tick, NEXT_TELL, left - 1);
        }
    }

    private void dropPiece(HerculesRun run, int tick) {
        Vec3 target = this.fight.aimSpot();
        for (int attempt = 0; attempt < 8; attempt++) {
            double turn = this.fight.random().nextDouble() * Math.PI * 2.0D;
            Vec3 wanted = HerculesFight.off(target, turn, attempt == 0 && tick % 2 == 0 ? 0.0D : 1.5D + this.fight.random().nextDouble() * PIECE_SPREAD, 0.0D);
            if (!this.fight.floor().open(wanted.x, wanted.z)) {
                continue;
            }
            Vec3 spot = this.fight.floor().onGround(wanted.x, wanted.z);
            long show = this.time(tick);
            long strike = this.time(tick + PIECE_TELL);
            if (!this.fight.staysFair(GroundMark.circle(spot, PIECE_RADIUS, show, strike))) {
                continue;
            }
            Vec3 source = run.pointAt(Mth.clamp(HerculesFight.flatDistance(run.from, spot), 4.0D, run.clear));
            double height = Math.min(PIECE_HEIGHT, Math.min(this.fight.terrain().headroom(spot.x, spot.z, spot.y, 10.0D),
                    this.fight.terrain().headroom(source.x, source.z, source.y, 10.0D)) - 1.5D);
            BlockState look = this.fight.terrain().groundState(source);
            HerculesRockEntity piece = this.fight.rock(HerculesRockShape.SHARD, new BlockState[] {look}, source, turn);
            piece.fly(MotionPath.from(show, source).arc(PIECE_TELL, spot.add(0.0D, 0.4D, 0.0D), MotionPath.Ease.LINEAR, Mth.clamp(height, 1.0D, PIECE_HEIGHT)).build(), 2.5F);
            this.fight.unmarked(spot, PIECE_RADIUS, show, strike, this.fight.slamDamage() * 0.45F, 0.6D, piece::crumble);
            return;
        }
    }
}
