package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageLayout;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCagePlates;
import com.craisinlord.anthology.boss.MotionPath;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class CrossFloor extends QueenPlateAttack {
    static final double TURNS = 4.2D;
    static final int TICKS = 36;
    private static final double ARRIVES = 1.5D;
    private static final double ROARS = 1.6D;
    private static final double SETTLES = 0.8D;
    private static final int STEPS = 12;
    private final int middle;
    private final double from;
    @Nullable
    private Vec3 front;

    CrossFloor(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target);
        this.from = fight.up();
        this.middle = this.plates == null ? -1 : this.nearestBlock();
    }

    private int nearestBlock() {
        int best = -1;
        double closest = Double.MAX_VALUE;
        for (int plate = 0; plate < QueenCagePlates.COUNT; plate++) {
            double distance = this.plates.middle(plate).subtract(this.boss.position()).horizontalDistance();
            if (distance < closest && this.plates.mayCross(plate) && !(this.across() && this.foeOn(plate))) {
                closest = distance;
                best = plate;
            }
        }
        return best;
    }

    private boolean foeOn(int middle) {
        for (int plate : QueenCageLayout.block(middle)) {
            if (this.occupied(plate)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected double pace() {
        return 1.0D;
    }

    @Override
    boolean fits() {
        return super.fits() && this.middle >= 0;
    }

    @Override
    boolean exclusive() {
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

    @Override
    protected void script() {
        Vec3 center = this.plates.middle(this.middle);
        double front = this.boss.facing().z < 0.0D ? -1.0D : 1.0D;
        for (int plate : QueenCageLayout.block(this.middle)) {
            if (!this.plates.broken(plate)) {
                this.crown(plate, TURNS);
            }
        }
        this.boss.setStriding(true);
        this.lookAlong(new Vec3(0.0D, 0.0D, front));
        this.glide(0.0D, ARRIVES, this.fight.ground(center), MotionPath.Ease.SMOOTH);
        this.at(ARRIVES, () -> this.boss.setStriding(false));
        this.at(ROARS, () -> {
            this.play(QueenTrack.BODY, QueenMove.ROAR, ROARS - 0.6D);
            this.roar(this.boss.position(), 4.0F, 0.8F);
            this.shake(this.middle, TURNS);
        });
        this.at(TURNS - QueenMove.SLAM, () -> this.play(QueenTrack.BODY, QueenMove.STOMP, TURNS - QueenMove.SLAM));
        this.at(TURNS, () -> this.turn(center, front));
        this.until(TURNS + TICKS / QueenFight.TICKS + SETTLES);
    }

    private void turn(Vec3 center, double front) {
        if (!this.plates.cross(this.middle, TICKS)) {
            this.drop();
            return;
        }
        double up = this.from;
        this.front = new Vec3(0.0D, 0.0D, -front);
        long now = this.fight.now();
        this.fight.effects().shake(1.2F, TICKS);
        this.boss.leanTo(Math.PI * front * up, now, now + TICKS);
        MotionPath.Builder path = MotionPath.from(now, riding(center, up, 0.0D));
        for (int step = 1; step <= STEPS; step++) {
            double part = (double) step / STEPS;
            path.to(part * TICKS, riding(center, up, part), MotionPath.Ease.LINEAR);
        }
        this.boss.followPath(path.build());
        double lands = TURNS + TICKS / QueenFight.TICKS;
        this.at(lands, () -> {
            this.land();
            this.fight.effects().crash(new Vec3(center.x, -up, center.z), 12.0D);
            this.fight.effects().shake(1.2F, 14);
            this.sound(SoundEvents.GENERIC_EXPLODE.value(), center, 4.0F, 0.5F);
        });
    }

    private void land() {
        if (this.front == null) {
            return;
        }
        Vec3 center = this.plates.middle(this.middle);
        this.boss.stopPath();
        this.boss.landAcross(new Vec3(center.x, -this.from, center.z), this.from > 0.0D, this.front);
        this.front = null;
    }

    @Override
    protected void stop() {
        this.land();
        super.stop();
    }

    static Vec3 riding(Vec3 center, double up, double part) {
        double angle = Math.PI * MotionPath.Ease.SMOOTH.apply(part);
        return new Vec3(center.x, up * Math.cos(angle), center.z + up * Math.sin(angle));
    }
}
