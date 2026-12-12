package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import java.util.Comparator;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class TearWalk extends QueenBodyAttack {
    private static final double TURN = 0.8D;
    private static final double WALK_IN = 4.0D;
    private static final double EXIT_GROWS = 1.6D;
    private static final double WALK_OUT = 4.0D;
    private static final double DOOR_BEHIND = 26.0D;
    private static final double AHEAD_OF_FEET = 25.0D;
    private static final double TAIL = 12.0D;
    private static final double EXIT_FROM_FOE = 28.0D;
    private static final double SHORTEST_TRIP = 30.0D;
    private static final double DOOR_RISE = 7.0D;
    private static final float TURN_STEP = 12.0F;
    private static final double[] EXIT_TURNS = {0.0D, 0.5D, -0.5D, 1.0D, -1.0D};

    @Nullable
    private LivingEntity far;
    @Nullable
    private Vec3 exit;
    private double turnTo;

    TearWalk(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target);
        this.far = fight.foes().stream().max(Comparator.comparingDouble(foe -> foe.distanceToSqr(fight.boss()))).orElse(target);
        if (this.far != null && this.far.distanceTo(this.boss) > SHORTEST_TRIP) {
            this.exit = this.findExit(this.far);
        }
    }

    @Override
    @Nullable
    QueenHead.Law law() {
        return QueenHead.Law.SPACE;
    }

    @Override
    double warning() {
        return 0.0D;
    }

    @Override
    boolean fits() {
        return super.fits() && this.exit != null;
    }

    @Override
    boolean interruptible() {
        return false;
    }

    @Override
    boolean dangerous() {
        return false;
    }

    @Nullable
    private Vec3 findExit(LivingEntity foe) {
        double toward = QueenFight.angleTo(foe.position(), this.boss.position());
        for (double turn : EXIT_TURNS) {
            Vec3 spot = foe.position().add(QueenFight.heading(toward + turn).scale(EXIT_FROM_FOE));
            if (this.fight.onFloor(spot)) {
                return this.ground(spot);
            }
        }
        return null;
    }

    @Override
    protected void script() {
        Vec3 start = this.boss.position();
        Vec3 back = this.fight.forward().scale(-1.0D);
        Vec3 doorFloor = this.ground(start.add(back.scale(DOOR_BEHIND)));
        Vec3 lift = new Vec3(0.0D, DOOR_RISE * this.up(), 0.0D);
        this.turnTo = QueenFight.angleTo(start, doorFloor);
        double inEnds = TURN + WALK_IN;
        double outEnds = inEnds + WALK_OUT;
        QueenTearEntity door = this.prop(QueenTearEntity.open(this.fight.level(), doorFloor.add(lift), this.turnTo, QueenTearEntity.Size.DOOR,
                this.span(inEnds + 0.3D)));
        door.glow(this.fight.now(), this.tick(inEnds));
        this.sound(AntarchySoundEvents.QUEEN_ROAR.get(), start, 3.0F, 0.9F);
        Vec3 exit = this.exit;
        Vec3 out = QueenFight.flat(exit, this.far.position());
        this.at(TURN, () -> {
            this.boss.setStriding(true);
            this.boss.showCut(new QueenCut(doorFloor, back, this.fight.now(), this.tick(inEnds)));
            this.glide(TURN, inEnds, doorFloor.add(back.scale(TAIL)), MotionPath.Ease.LINEAR);
        });
        this.at(inEnds - EXIT_GROWS, () -> {
            QueenTearEntity way = this.prop(QueenTearEntity.open(this.fight.level(), exit.add(lift), QueenFight.angleTo(exit, exit.add(out)),
                    QueenTearEntity.Size.SMALL, this.span(EXIT_GROWS + WALK_OUT + 0.3D)));
            way.grow(QueenTearEntity.Size.DOOR, this.fight.now(), this.tick(inEnds));
            way.glow(this.fight.now(), this.tick(outEnds));
        });
        this.at(inEnds, () -> {
            door.shut();
            this.turnTo = QueenFight.angleTo(exit, exit.add(out));
            this.fight.face(exit.add(out));
            Vec3 hidden = exit.subtract(out.scale(AHEAD_OF_FEET));
            long now = this.fight.now();
            this.boss.followPath(MotionPath.from(now, hidden).to(this.tick(outEnds) - now, exit.add(out.scale(TAIL)), MotionPath.Ease.LINEAR).build());
            this.boss.showCut(new QueenCut(exit, out.scale(-1.0D), now, this.tick(outEnds)));
            this.sound(AntarchySoundEvents.DIMENSIONAL_TEAR_CREATURE_LEAVES.get(), exit, 3.0F, 0.7F);
        });
        this.until(outEnds);
    }

    @Override
    protected void everyTick(long now) {
        this.boss.turnTo(this.turnTo, TURN_STEP);
    }

    @Override
    protected void stop() {
        super.stop();
        this.boss.showCut(null);
        this.fight.chooser().holdAll(20);
    }
}
