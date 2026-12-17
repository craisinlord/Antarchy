package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.BossGeometry;
import com.craisinlord.anthology.boss.ground.GroundMark;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class MoltSequence extends BrutalflyAttack {
    static final double SPIN = 3.4D;
    static final double STRUGGLE = 0.4D;
    static final double TEAR_RATE = 1.25D;
    static final double TEAR_OUT = (SPIN - STRUGGLE) / TEAR_RATE;
    private static final double SHOVE_AT = (HatchSequence.SHOVE - STRUGGLE) / TEAR_RATE;
    private static final double LAND_OUT = 9.0D;
    private static final double FALL_SHARE = 0.55D;
    private static final double FALL_HEIGHT = 6.0D;
    private static final double FALL_SPEED = 9.0D;
    private static final double TOUCH_SPEED = 1.5D;
    private static final double HURT_FROM = 0.1D;
    private static final double DESCEND_LEAD = 0.8D;
    private static final double DROP_LEAD = 1.3D;
    private static final double LAY_LEAD = 1.15D;
    private static final double LAY_GAP = 0.12D;
    private static final double HATCH_AFTER = 0.35D;
    private static final double SEAL_AFTER = 1.0D;
    private static final double COCOON_BEHIND = 4.0D;
    private static final int SPINNERS = 4;
    private static final int LINES = SPINNERS * 2;
    private static final double LINE_TURN = 0.3D;
    private static final double HOME_TURN = 0.39D;
    private static final double END_WIDE = 5.2D;
    private static final double END_LONG = 5.6D;
    private static final double TOP_WIDE = 1.3D;
    private static final double TOP_LONG = 1.8D;
    private static final double HOME_WIDE = 4.4D;
    private static final double HOME_LONG = 4.7D;
    private static final double LINE_TOP = 4.5D;
    private static final double SPIT_LEAD = 0.3D;
    private static final double SPINNER_GAP = 0.3D;
    private static final double LINE_GAP = 1.5D;
    private static final double SPIT_FIRE = 0.75D;
    private static final double SILK_SPEED = 24.0D;
    private static final double WRAPPED_FOR = 0.3D + 0.45D * 7.0D + 0.55D;
    private static final double LAST_DEATH_LEAD = 0.4D;
    private static final double HEAL_SHARE = 0.1D;
    private static final double BEAT_FROM = 0.4D;
    private static final double BEAT_GAP = 1.0D;
    private static final int BEATS = 7;
    private static final double SHOVE_RADIUS = 9.0D;
    private static final double SHOVE_HOLD = 0.3D;
    private static final double SCREECH_UP = 3.0D;
    private static final int SCREECH_WAYS = 4;
    private static final double LIFT_AFTER = 0.5D;
    private static final double LIFT_SPEED = 6.0D;
    private static final double CLIMB_SPEED = 16.0D;
    private static final int LINE_DRAW_TICKS = 5;
    private static final double SETTLE = 0.2D;

    private final CaterkillerEntity[] spinners = new CaterkillerEntity[SPINNERS];
    private final boolean[] spun = new boolean[LINES];
    private final Vec3[] ends = new Vec3[LINES];
    private final Vec3[] tops = new Vec3[LINES];
    private final boolean flying;
    private Vec3 rest = Vec3.ZERO;
    private Vec3 cocoon = Vec3.ZERO;
    private double yaw;
    private double sealed;
    private double burst = Double.NaN;
    private double hitUntil;
    private int hatched;

    MoltSequence(BrutalflyFight fight) {
        super(fight);
        this.flying = fight.boss().airborne();
    }

    @Override
    protected BrutalflyAction action() {
        return this.flying ? BrutalflyAction.HOVER : BrutalflyAction.REST;
    }

    @Override
    boolean interruptible() {
        return false;
    }

    @Override
    protected void script() {
        this.hold();
        this.sound(BrutalflySounds.HURT, 3.0F, 0.5F);
        double touch = this.flying ? this.fall() : LAY_LEAD;
        if (!this.flying) {
            this.rest = this.ground();
            this.yaw = this.boss.facingAngle();
            this.overlay(BrutalflyOverlay.DROP, 0.0D);
        }
        this.cocoon = this.fight.onFloor(BossGeometry.off(this.rest, this.yaw, -COCOON_BEHIND));
        for (int i = 0; i < LINES; i++) {
            double angle = i * Math.PI * 2.0D / LINES + LINE_TURN;
            this.ends[i] = this.aroundCocoon(Math.sin(angle) * END_WIDE, Math.cos(angle) * END_LONG);
            this.tops[i] = this.aroundCocoon(Math.sin(angle) * TOP_WIDE, Math.cos(angle) * TOP_LONG).add(0.0D, LINE_TOP, 0.0D);
        }
        List<CaterkillerEntity> adopted = new ArrayList<>(this.fight.brood());
        adopted.removeIf(caterkiller -> !caterkiller.wasSpinner());
        for (int k = 0; k < SPINNERS; k++) {
            double angle = 2 * k * Math.PI * 2.0D / LINES + LINE_TURN + HOME_TURN;
            Vec3 home = this.aroundCocoon(Math.sin(angle) * HOME_WIDE, Math.cos(angle) * HOME_LONG);
            int spinner = k;
            double fire = Math.max(0.0D, touch - LAY_LEAD + k * LAY_GAP);
            if (adopted.isEmpty()) {
                BrutalflyClutch.lay(this, fire, home, 1, HATCH_AFTER, born -> this.hatchedSpinner(spinner, born));
                continue;
            }
            CaterkillerEntity kept = adopted.removeFirst();
            this.at(fire + BrutalflyClutch.FALL + HATCH_AFTER, () -> {
                if (kept.isAlive()) {
                    kept.moveTo(home.x, home.y, home.z, kept.getYRot(), 0.0F);
                    this.hatchedSpinner(spinner, List.of(kept));
                } else {
                    this.hatchedSpinner(spinner, List.of());
                }
            });
        }
        this.at(touch, () -> this.touchDown(touch));
        double seal = touch + SEAL_AFTER;
        this.sealed = seal + SPIN;
        this.at(seal, () -> this.seal(seal));
        for (int k = 0; k < SPINNERS; k++) {
            for (int j = 0; j < 2; j++) {
                this.spit(k, 2 * k + j, seal - SPIT_LEAD + k * SPINNER_GAP + j * LINE_GAP);
            }
        }
        this.at(this.sealed, () -> {
            if (this.unbroken()) {
                this.show(BrutalflyAction.WRAPPED, this.sealed);
            }
        });
        for (int i = 0; i < BEATS; i++) {
            this.at(this.sealed + BEAT_FROM + i * BEAT_GAP, this::heartbeat);
        }
        double normal = this.sealed + WRAPPED_FOR;
        this.at(normal, () -> this.tearOut(normal));
        this.until(normal + TEAR_OUT + LIFT_AFTER + SETTLE);
    }

    private double fall() {
        LivingEntity quarry = this.quarry();
        Vec3 here = this.boss.position();
        Vec3 target = this.quarrySpot();
        double side = quarry == null ? this.boss.facingAngle() : BossGeometry.angleTo(target, here);
        this.rest = this.fight.inCourt(this.fight.onFloor(BossGeometry.off(target, side, LAND_OUT)));
        Vec3 mid = this.air(here.lerp(this.rest, FALL_SHARE), FALL_HEIGHT);
        this.yaw = BossGeometry.angleTo(mid, this.rest);
        this.overlay(BrutalflyOverlay.HURT, HURT_FROM);
        BrutalflyFlight flight = this.fly(List.of(mid, this.air(this.rest, 1.0D), this.rest), FALL_SPEED, TOUCH_SPEED);
        double touch = Math.max(LAY_LEAD, this.seconds(flight.end()));
        this.overlay(BrutalflyOverlay.DESCEND, Math.max(0.0D, touch - DESCEND_LEAD));
        this.overlay(BrutalflyOverlay.DROP, Math.max(0.0D, touch - DROP_LEAD));
        return touch;
    }

    private Vec3 aroundCocoon(double right, double ahead) {
        return this.fight.onFloor(BossGeometry.off(this.cocoon, this.yaw, ahead, -right));
    }

    private void touchDown(double touch) {
        this.boss.setLanded(true);
        this.show(BrutalflyAction.REST, touch);
        this.hold();
        this.boss.turnTo(this.yaw, 360.0F);
        if (this.flying) {
            this.sound(BrutalflySounds.THUMP, 3.0F, 0.5F);
            this.fight.effects().thump(this.ground());
        }
    }

    private void hatchedSpinner(int k, List<CaterkillerEntity> born) {
        this.hatched++;
        if (born.isEmpty()) {
            return;
        }
        CaterkillerEntity spinner = born.getFirst();
        spinner.spin(this.cocoon.add(0.0D, LINE_TOP, 0.0D));
        this.spinners[k] = spinner;
    }

    private void seal(double seal) {
        if (!this.unbroken()) {
            return;
        }
        this.boss.placeAt(this.cocoon);
        this.show(BrutalflyAction.SPIN, seal);
        this.sound(BrutalflySounds.SPIN, 2.5F, 0.6F);
    }

    private void spit(int k, int line, double start) {
        this.at(start, () -> {
            CaterkillerEntity spinner = this.alive(k);
            if (spinner != null && this.unbroken()) {
                spinner.playSound(BrutalflySounds.CLICK, 1.0F, 1.8F);
            }
        });
        double fire = start + SPIT_FIRE;
        this.at(fire, () -> {
            CaterkillerEntity spinner = this.alive(k);
            if (spinner == null || !this.unbroken()) {
                return;
            }
            Vec3 mouth = spinner.mouth();
            spinner.spit(this.tops[line]);
            double reach = Math.min(SILK_SPEED - 1.0D, mouth.distanceTo(this.tops[line]));
            double hit = this.elapsed() - Math.log(1.0D - reach / SILK_SPEED);
            this.at(hit, () -> {
                if (this.unbroken()) {
                    this.spun[line] = true;
                    this.fight.level().playSound(null, this.tops[line].x, this.tops[line].y, this.tops[line].z,
                            BrutalflySounds.CRACK, SoundSource.HOSTILE, 1.5F, 0.7F);
                }
            });
        });
    }

    private void heartbeat() {
        int alive = this.spinnersAlive();
        if (!this.unbroken() || alive == 0) {
            return;
        }
        this.boss.heal(this.boss.getMaxHealth() * (float) (HEAL_SHARE / BEATS) * alive / SPINNERS);
        this.sound(BrutalflySounds.HEARTBEAT, 2.5F, 0.6F);
    }

    @Override
    protected void everyTick(long now) {
        if (this.unbroken() && this.hatched >= SPINNERS && this.spinnersAlive() == 0 && this.elapsed() < this.sealed) {
            double out = this.elapsed() + LAST_DEATH_LEAD;
            this.at(out, () -> this.tearOut(out));
            this.burst = out;
        }
        if (now % LINE_DRAW_TICKS == 0 && (this.unbroken() || this.elapsed() < this.burst + SHOVE_AT)) {
            for (int i = 0; i < LINES; i++) {
                if (this.spun[i]) {
                    this.fight.effects().silkLine(this.ends[i], this.tops[i]);
                }
            }
        }
    }

    @Override
    void bossHurt(DamageSource source) {
        if (!this.unbroken() || !this.boss.action().wrapped()) {
            return;
        }
        double now = this.elapsed();
        this.show(BrutalflyAction.WRAPPED_HIT, now);
        this.sound(BrutalflySounds.TEAR, 2.0F, 0.8F + this.fight.random().nextFloat() * 0.3F);
        this.fight.effects().silk(this.cocoon.add(0.0D, 3.0D, 0.0D), 8);
        this.hitUntil = now + BrutalflyAction.WRAPPED_HIT.length();
        double until = this.hitUntil;
        this.at(until, () -> {
            if (this.unbroken() && this.hitUntil == until && this.boss.action() == BrutalflyAction.WRAPPED_HIT) {
                this.show(BrutalflyAction.WRAPPED, until);
            }
        });
    }

    private void tearOut(double start) {
        if (!Double.isNaN(this.burst) && this.burst != start) {
            return;
        }
        this.burst = start;
        this.boss.placeAt(this.cocoon);
        this.show(BrutalflyAction.MOLT, start);
        this.boss.setMolted(true);
        this.sound(BrutalflySounds.TEAR, 3.0F, 0.5F);
        this.sound(BrutalflySounds.BURST, 3.0F, 0.5F);
        this.fight.effects().ember(this.cocoon.add(0.0D, 3.0D, 0.0D), 1.5D);
        double shove = start + SHOVE_AT;
        GroundMark mark = this.circle(this.cocoon, SHOVE_RADIUS, shove, shove, SHOVE_HOLD);
        this.fight.strike(new BrutalflyStrike(mark, BrutalflyStrike.Kind.SHOVE, this::screech));
        double out = start + TEAR_OUT;
        this.at(out, () -> this.out(out));
        this.until(out + LIFT_AFTER + SETTLE);
    }

    private void screech() {
        this.sound(AntarchySoundEvents.BRUTALFLY_SCREECH.get(), 4.0F, 0.9F);
        this.sound(BrutalflySounds.WINGS, 3.0F, 0.8F);
        Vec3 mouth = this.cocoon.add(0.0D, SCREECH_UP, 0.0D);
        for (int k = 0; k < SCREECH_WAYS; k++) {
            double angle = this.yaw + Math.PI * 2.0D * k / SCREECH_WAYS;
            this.fight.effects().screech(mouth, angle);
        }
        this.fight.effects().burst(mouth);
        for (int k = 0; k < SPINNERS; k++) {
            CaterkillerEntity spinner = this.alive(k);
            if (spinner != null) {
                spinner.kill();
            }
        }
    }

    private void out(double out) {
        this.boss.placeAt(this.rest);
        this.boss.setStage(BrutalflyEntity.STORM);
        this.show(BrutalflyAction.REST, out);
        this.hold();
        this.fight.effects().ember(this.rest.add(0.0D, 2.0D, 0.0D), 2.0D);
        double up = out + LIFT_AFTER;
        this.at(up, () -> this.climb(up));
    }

    private void climb(double up) {
        this.boss.setLanded(false);
        this.show(BrutalflyAction.FLY, up);
        this.overlay(BrutalflyOverlay.ASCEND, up);
        this.sound(BrutalflySounds.WINGS, 3.0F, 0.6F);
        this.fight.effects().wingDust(this.rest, 4.0D);
        BrutalflyFlight flight = this.fly(List.of(
                this.air(BossGeometry.off(this.rest, this.yaw, 3.0D), 2.4D),
                this.inSky(BossGeometry.off(this.rest, this.yaw, 9.0D, -4.0D), 6.5D),
                this.inSky(BossGeometry.off(this.rest, this.yaw, 10.0D, -14.0D), 10.0D),
                this.inSky(BossGeometry.off(this.rest, this.yaw, 1.0D, -19.0D), 10.5D)), LIFT_SPEED, CLIMB_SPEED);
        this.until(this.seconds(flight.end()) + SETTLE);
    }

    private boolean unbroken() {
        return Double.isNaN(this.burst);
    }

    @Nullable
    private CaterkillerEntity alive(int k) {
        CaterkillerEntity spinner = this.spinners[k];
        return spinner != null && spinner.isAlive() ? spinner : null;
    }

    private int spinnersAlive() {
        int alive = 0;
        for (int k = 0; k < SPINNERS; k++) {
            if (this.alive(k) != null) {
                alive++;
            }
        }
        return alive;
    }

    @Override
    protected void stop() {
        if (this.boss.inCocoon()) {
            this.boss.setPos(this.rest);
        }
        if (this.boss.stage() < BrutalflyEntity.STORM) {
            this.boss.setMolted(false);
        }
        for (int k = 0; k < SPINNERS; k++) {
            CaterkillerEntity spinner = this.alive(k);
            if (spinner != null) {
                spinner.unspin();
            }
        }
    }
}
