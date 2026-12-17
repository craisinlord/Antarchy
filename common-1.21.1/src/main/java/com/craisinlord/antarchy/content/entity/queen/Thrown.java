package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageLayout;
import com.craisinlord.anthology.boss.MotionPath;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class Thrown extends QueenPlateAttack {
    private static final double LEAVES = 0.3D;
    private static final double LANDS = 1.4D;
    private static final double HEIGHT = 10.0D;
    private static final double KNOCKED = 5.0D;
    private static final double STAGGERED = 1.8D;
    private static final int[][] BESIDE = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private final boolean full;

    Thrown(QueenFight fight, boolean full) {
        super(fight, fight.target());
        this.full = full;
    }

    @Override
    protected double pace() {
        return 1.0D;
    }

    @Override
    boolean fits() {
        return true;
    }

    @Override
    boolean interruptible() {
        return false;
    }

    @Override
    boolean dangerous() {
        return false;
    }

    private Vec3 landing() {
        Vec3 from = this.plates.middle(this.fight.herPlate());
        Vec3 middle = new Vec3(this.cage.centerX(), 0.0D, this.cage.centerZ());
        Vec3 best = from;
        double closest = Double.MAX_VALUE;
        for (int[] step : BESIDE) {
            Vec3 at = from.add(step[0] * QueenCageLayout.PITCH, 0.0D, step[1] * QueenCageLayout.PITCH);
            int plate = this.cage.plateIndex(Mth.floor(at.x), Mth.floor(at.z));
            double distance = at.distanceTo(middle);
            if (plate >= 0 && !this.plates.broken(plate) && distance < closest) {
                closest = distance;
                best = at;
            }
        }
        return this.fight.ground(best);
    }

    @Override
    protected void script() {
        this.boss.stopPath();
        Vec3 start = this.boss.position();
        Vec3 land = this.landing();
        double down = LANDS + (this.full ? KNOCKED : STAGGERED);
        long now = this.fight.now();
        this.sound(AntarchySoundEvents.QUEEN_HURT.get(), start, 4.0F, 0.7F);
        this.boss.followPath(MotionPath.from(now, start).to(this.tick(LEAVES) - now, start, MotionPath.Ease.LINEAR)
                .arc(this.tick(LANDS) - now, land, MotionPath.Ease.LINEAR, HEIGHT * this.fight.up()).build());
        if (this.full) {
            this.play(QueenTrack.BODY, QueenMove.FALL, LANDS - QueenMove.FALL.length() * 0.8D);
        } else {
            this.boss.setFlying(true);
            this.play(QueenTrack.BODY, QueenMove.GUST, LEAVES);
            this.touchDown(LANDS);
        }
        this.at(LANDS, () -> {
            this.fight.effects().crash(land, 10.0D);
            this.fight.effects().shake(1.0F, 16);
            this.sound(SoundEvents.GENERIC_EXPLODE.value(), land, 3.0F, 0.5F);
            this.boss.open(QueenOpening.BODY, this.tick(down - 0.3D));
        });
        if (!this.full) {
            this.until(down);
            return;
        }
        this.at(down, () -> {
            this.play(QueenTrack.BODY, QueenMove.ROAR, down);
            this.roar(land, 4.0F, 0.8F);
        });
        this.until(down + QueenMove.ROAR.length());
    }

    @Override
    protected void stop() {
        super.stop();
        this.boss.open(QueenOpening.NONE, 0L);
    }
}
