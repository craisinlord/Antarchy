package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageLayout;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import java.util.Set;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class LowSweep extends QueenHeadAttack {
    private static final double FIRES = 1.45D;
    private static final double SWEEP = 1.9D;
    private static final double QUICK_SWEEP = 1.6D;
    private static final double PAUSE = 0.45D;
    private static final double ARC = Math.toRadians(60.0D);
    private static final double NEAREST = 11.0D;
    private static final double FURTHEST = 42.0D;
    private static final double CLOSEST_HIT = 8.0D;
    private static final double STEP = 1.0D;
    private static final double LONGEST = 80.0D;
    private static final double RADIUS = 0.55D;
    private static final double HALF = 0.9D;
    private static final double OVER_FLOOR = 0.6D;
    private static final float TELL_TURN = 5.0F;

    private final double side;
    private final int passes;
    private final double lasts;
    private double middle;
    private double angle;
    private double before;
    private double reach = NEAREST;
    @Nullable
    private QueenBeamEntity beam;

    LowSweep(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target, QueenHead.CENTER);
        this.side = fight.random().nextBoolean() ? 1.0D : -1.0D;
        this.passes = this.boss.stage() >= 2 ? 2 : 1;
        this.lasts = this.boss.stage() >= 2 ? QUICK_SWEEP : SWEEP;
    }

    @Override
    Set<QueenTrack> tracks() {
        return tracks(QueenTrack.BODY, QueenTrack.CENTER);
    }

    @Override
    double warning() {
        return 0.0D;
    }

    @Override
    boolean jumps() {
        return true;
    }

    @Override
    double settles() {
        return this.ends() + 0.2D;
    }

    private double ends() {
        return FIRES + this.passes * this.lasts + (this.passes - 1) * PAUSE;
    }

    @Override
    boolean fits() {
        if (!super.fits() || this.fight.cage() == null || this.across()) {
            return false;
        }
        double away = this.aim().subtract(this.boss.position()).horizontalDistance();
        return away >= NEAREST && away <= FURTHEST;
    }

    @Override
    protected void script() {
        this.middle = QueenFight.angleTo(this.boss.position(), this.aim());
        this.angle = this.middle + ARC * this.side;
        this.fight.plates().freeFeet();
        this.boss.lookAhead();
        this.boss.setStriding(true);
        this.move(QueenMove.DRAG, 0.0D);
        this.sound(AntarchySoundEvents.QUEEN_ROAR.get(), this.boss.position(), 2.5F, 1.35F);
        this.windUp(this.head, FIRES);
        for (int pass = 0; pass < this.passes; pass++) {
            double from = FIRES + pass * (this.lasts + PAUSE);
            double way = pass % 2 == 0 ? this.side : -this.side;
            this.at(from, () -> this.begin(from, way));
        }
        this.until(this.ends() + 0.3D);
    }

    private void begin(double from, double way) {
        long starts = this.tick(from);
        long ends = this.tick(from + this.lasts);
        this.drag(this.middle + ARC * way);
        this.before = this.angle;
        this.beam = this.prop(QueenBeamEntity.fire(this.fight.level(), this.mouth(this.head), this.tip(), this.head, (float) RADIUS, ends));
        Vec3 here = this.ground(this.boss.position());
        GroundMark mark = new GroundMark(GroundMark.Shape.CIRCLE, here.x, here.y, here.z, 1.0F, 0.0F, 0.0F, starts, starts,
                (int) (ends - starts), 0.0F, -1);
        this.strike(mark, QueenHit.SWEEP, null).shaped(this::touches);
        this.sound(AntarchySoundEvents.QUEEN_BEAM_SHOOT.get(), here, 3.5F, 0.7F);
        for (long tick = starts + 1L; tick <= ends; tick++) {
            double part = (double) (tick - starts) / Math.max(1L, ends - starts);
            double turned = this.middle + ARC * way * (1.0D - 2.0D * MotionPath.Ease.SMOOTH.apply(part));
            this.at((tick - this.began()) * this.speed() / QueenFight.TICKS, () -> this.drag(turned));
        }
    }

    private void drag(double turned) {
        this.before = this.angle;
        this.angle = turned;
        this.boss.turnTo(turned, 360.0F);
        this.stretch();
        if (this.beam != null) {
            this.beam.aim(this.mouth(this.head), this.tip());
        }
    }

    private void stretch() {
        QueenCageLayout cage = this.fight.cage();
        Vec3 here = this.boss.position();
        Vec3 way = QueenFight.heading(this.angle);
        double far = NEAREST;
        while (cage != null && far < LONGEST && cage.inCage(here.x + way.x * far, here.y, here.z + way.z * far)) {
            far += STEP;
        }
        this.reach = far;
    }

    private Vec3 tip() {
        Vec3 floor = this.ground(this.boss.position());
        return floor.add(QueenFight.heading(this.angle).scale(this.reach)).add(0.0D, OVER_FLOOR * this.up(), 0.0D);
    }

    private boolean touches(LivingEntity victim) {
        Vec3 here = this.boss.position();
        double along = victim.position().subtract(here).horizontalDistance();
        if (!QueenWaves.onFloor(victim, this.ground(here).y, this.up()) || along < CLOSEST_HIT || along > this.reach) {
            return false;
        }
        double middle = (this.before + this.angle) * 0.5D;
        double off = Math.toRadians(Mth.wrapDegrees(Math.toDegrees(QueenFight.angleTo(here, victim.position()) - middle)));
        return Math.abs(off) <= Math.abs(this.angle - this.before) * 0.5D + Math.asin(Math.min(1.0D, HALF / along));
    }

    @Override
    protected void everyTick(long now) {
        if (this.time() < FIRES) {
            this.boss.turnTo(this.middle + ARC * this.side, TELL_TURN);
            this.stretch();
        }
        this.pointHead(this.head, this.tip());
    }

    @Override
    protected void stop() {
        super.stop();
        this.boss.setStriding(false);
    }
}
