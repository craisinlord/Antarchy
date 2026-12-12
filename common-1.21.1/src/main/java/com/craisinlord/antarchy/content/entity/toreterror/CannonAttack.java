package com.craisinlord.antarchy.content.entity.toreterror;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.boss.ground.FightFloor;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

class CannonAttack extends ToreterrorAttack {
    protected static final double[] SINGLE = {0.0D};
    private static final double[] FAN = {-0.42D, 0.0D, 0.42D};
    private static final List<Shot> VOLLEY = List.of(
            new Shot(27, 17, SINGLE, Aim.AHEAD), new Shot(48, 16, SINGLE, Aim.BOTH), new Shot(70, 16, SINGLE, Aim.BOTH), new Shot(100, 20, FAN, Aim.AHEAD));
    private static final double HALF_WIDTH = 1.8D;
    private static final double RANGE = 30.0D;
    private static final double SPEED = RANGE / 11.0D;
    private static final double SHORTEST = 4.0D;
    private static final double INTO_BANK = 1.5D;
    private static final double HIT_WINDOW = 1.5D + SPEED * 0.5D;
    private static final double SKIM_HEIGHT = 1.35D;
    private static final double DIP_TICKS = 2.4D;
    private static final double HEIGHT_SAMPLE = 2.0D;
    private static final float SCALE = 2.9F;
    private static final double LANES_APART = 0.24D;
    private static final double MUZZLE_FORWARD = 3.15D;
    private static final double MUZZLE_UP = 3.06D;

    private final List<Shot> shots;
    private double locked;
    private double[] loaded = SINGLE;

    CannonAttack(ToreterrorFight fight) {
        this(fight, VOLLEY);
    }

    protected CannonAttack(ToreterrorFight fight, List<Shot> shots) {
        super(fight);
        this.shots = shots;
    }

    @Override
    protected ToreterrorAction action() {
        return ToreterrorAction.CANNON;
    }

    @Override
    protected void step(int tick) {
        this.shoot(tick);
    }

    @Override
    boolean breaksOffAt(int tick) {
        return this.shots.stream().noneMatch(shot -> tick > shot.fire() - shot.tell() && tick <= shot.fire()) && tick > this.shots.getFirst().fire()
                && tick <= this.shots.getLast().fire() - this.shots.getLast().tell();
    }

    @Nullable
    protected LivingEntity aim() {
        return this.fight.aim();
    }

    protected Vec3 lookSpot() {
        return this.fight.lookSpot();
    }

    private void shoot(int tick) {
        boolean aiming = false;
        for (Shot shot : this.shots) {
            if (tick == shot.fire() - shot.tell()) {
                this.mark(shot);
            }
            if (tick == shot.fire()) {
                this.fire();
            }
            aiming |= between(tick, shot.fire() - shot.tell(), shot.fire() + 2);
        }
        if (aiming) {
            this.boss.turnTo(this.locked, 18.0F);
        } else if (tick < this.shots.getLast().fire()) {
            this.boss.turnTo(ToreterrorFight.angleTo(this.boss.position(), this.lookSpot()), 10.0F);
        }
    }

    private Vec3 point(double forward, double up) {
        return this.boss.position().add(this.boss.facing().scale(forward)).add(0.0D, up, 0.0D);
    }

    private double length(double angle) {
        return Math.min(RANGE, Math.max(SHORTEST, this.fight.floor().reach(this.boss.position(), angle, RANGE) + INTO_BANK));
    }

    protected final GroundMark lane(double angle, long strike) {
        return GroundMark.lane(this.ground(), angle, HALF_WIDTH, this.length(angle), this.fight.now(), strike, SPEED);
    }

    private void mark(Shot shot) {
        LivingEntity foe = this.aim();
        double here = ToreterrorFight.angleTo(this.ground(), foe != null ? foe.position() : this.lookSpot());
        double ahead = foe != null ? ToreterrorFight.angleTo(this.ground(), this.fight.leadSpot(foe, shot.tell())) : here;
        this.locked = shot.aim() == Aim.HERE ? here : ahead;
        this.loaded = shot.angles();
        double apart = Math.IEEEremainder(here - ahead, Math.PI * 2.0D);
        if (shot.aim() == Aim.BOTH && Math.abs(apart) > LANES_APART
                && this.fight.staysFair(this.lane(ahead, this.at(shot.fire())), this.lane(here, this.at(shot.fire())))) {
            this.loaded = new double[]{0.0D, apart};
        }
        this.boss.sound(AntarchySoundEvents.TORETERROR_LOAD.get(), 2.2F, this.loaded.length > 1 ? 1.05F : 1.25F);
        for (double turn : this.loaded) {
            this.fight.strike(new ToreterrorStrike(this.lane(this.locked + turn, this.at(shot.fire())),
                    ToreterrorStrike.Source.WATER, ToreterrorDamage.CANNON.amount(), AntarchySettings.waterBombKnockback() * 0.8D, HIT_WINDOW, null));
        }
    }

    private void fire() {
        Vec3 muzzle = this.point(MUZZLE_FORWARD, MUZZLE_UP);
        this.fight.effects().puff(muzzle, 1.4D, 8);
        this.boss.sound(AntarchySoundEvents.WATER_CANNON_FIRE.get(), 2.5F, this.loaded.length > 1 ? 0.5F : 0.65F);
        this.boss.shake(0.25F, 5);
        for (double turn : this.loaded) {
            this.bolt(muzzle, this.locked + turn);
        }
    }

    private void bolt(Vec3 muzzle, double angle) {
        FightFloor floor = this.fight.floor();
        Vec3 from = this.ground();
        Vec3 direction = ToreterrorFight.direction(angle);
        double length = this.length(angle);
        double ticks = length / SPEED;
        double dip = Math.min(DIP_TICKS, ticks * 0.5D);
        MotionPath.Builder path = MotionPath.from(this.fight.now(), muzzle);
        for (double along = dip * SPEED; along < length; along += HEIGHT_SAMPLE) {
            path.to(along / SPEED, this.skimming(floor, from, direction, along), along > dip * SPEED ? MotionPath.Ease.LINEAR : MotionPath.Ease.SMOOTH);
        }
        double last = Math.max(0.0D, length - INTO_BANK);
        Vec3 stop = this.skimming(floor, from, direction, last).add(direction.scale(length - last));
        path.to(ticks, stop, MotionPath.Ease.LINEAR);
        MotionPath route = path.build();
        this.fight.bomb(route, SCALE);
        long now = this.fight.now();
        for (int tick = 2; tick < ticks; tick++) {
            Vec3 at = route.at(now + tick);
            this.fight.cue(now + tick, () -> this.fight.effects().skim(floor.onGround(at.x, at.z)));
        }
        this.fight.cue(now + Mth.ceil(ticks), () -> {
            Vec3 end = floor.onGround(from.x + direction.x * last, from.z + direction.z * last);
            this.fight.effects().splash(end, 3.0D);
            this.fight.level().playSound(null, stop.x, stop.y, stop.z, AntarchySoundEvents.TORETERROR_SPLASH.get(), this.boss.getSoundSource(), 1.8F, 0.9F);
        });
    }

    private Vec3 skimming(FightFloor floor, Vec3 from, Vec3 direction, double along) {
        Vec3 ground = floor.onGround(from.x + direction.x * along, from.z + direction.z * along);
        return ground.add(0.0D, SKIM_HEIGHT, 0.0D);
    }

    protected record Shot(int fire, int tell, double[] angles, Aim aim) {
    }

    protected enum Aim {
        HERE,
        AHEAD,
        BOTH
    }
}
