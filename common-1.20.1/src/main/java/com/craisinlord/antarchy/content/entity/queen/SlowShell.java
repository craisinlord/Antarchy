package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.anthology.boss.MotionPath;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class SlowShell extends QueenHeadAttack {
    private static final double GROW = 0.9D;
    private static final double DROP = 0.8D;
    private static final double DROP_AHEAD = 5.0D;
    private static final double SHORT_OF_TARGET = 6.0D;
    private static final double RISES_BEFORE = 16.0D;
    private static final double ROLL = 40.0D;
    private static final double ROLL_SPEED = 7.0D;
    private static final double BOUNCE_EVERY = 6.0D;
    private static final double BOUNCE_HEIGHT = 1.8D;
    private static final float RADIUS = 4.5F;
    private static final double CORE_GRACE = 0.7D;
    private static final int SLOWED_TICKS = 80;
    private static final int SLOWNESS_TICKS = 50;
    private static final float HER_SHELL = 15.0F;

    @Nullable
    private QueenShellEntity shell;
    @Nullable
    private QueenStrike strike;

    SlowShell(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target, head);
    }

    @Override
    double warning() {
        return 0.0D;
    }

    @Override
    protected void script() {
        this.move(QueenMove.SHELL_BLOW, GROW - QueenMove.BLOW);
        Vec3 mouth = this.mouth(this.head);
        QueenShellEntity shell = this.prop(QueenShellEntity.spawn(this.fight.level(), QueenShellEntity.Kind.SLOW, mouth, 0.1F, this.boss));
        shell.resize(RADIUS, this.fight.now(), this.tick(GROW));
        shell.glowCore(this.fight.now(), this.tick(GROW + DROP + CORE_GRACE));
        shell.onCoreHit(by -> this.snapShut());
        this.shell = shell;
        this.sound(SoundEvents.AMETHYST_BLOCK_RESONATE, mouth, 2.0F, 0.5F);
        this.at(GROW, () -> this.roll(shell));
        this.until(GROW + DROP + ROLL / ROLL_SPEED + 0.3D);
    }

    private void roll(QueenShellEntity shell) {
        Vec3 start = this.mouth(this.head);
        Vec3 aim = this.aim();
        Vec3 crack = this.across() ? this.fight.crack(aim.subtract(QueenFight.flat(this.boss.position(), aim).scale(RISES_BEFORE))) : null;
        double ahead = this.head.mouthAhead() * this.boss.cageScale() + DROP_AHEAD;
        if (this.fight.cage() == null) {
            ahead = Math.min(ahead, Math.max(SHORT_OF_TARGET, aim.subtract(this.boss.position()).horizontalDistance() - SHORT_OF_TARGET));
        }
        Vec3 landing = this.ground(crack != null ? crack : this.boss.position().add(this.fight.forward().scale(ahead)));
        if (this.target != null) {
            double reaches = aim.subtract(landing).horizontalDistance() / ROLL_SPEED;
            Vec3 led = aim.add(this.fight.habits().lead(this.target, this.span(DROP + reaches)));
            if (this.onFloor(led)) {
                aim = this.ground(led);
            }
        }
        double angle = QueenFight.angleTo(crack != null ? landing : this.boss.position(), aim);
        Vec3 toward = QueenFight.heading(angle);
        double length = this.floor().reach(landing, angle, ROLL);
        Vec3 lift = new Vec3(0.0D, RADIUS * this.up(), 0.0D);
        long now = this.fight.now();
        MotionPath.Builder path = MotionPath.from(now, start);
        double dropTicks = this.tick(GROW + DROP) - now;
        if (crack != null) {
            path.to(dropTicks * 0.6D, crack, MotionPath.Ease.LINEAR);
        }
        path.to(dropTicks, landing.add(lift), MotionPath.Ease.IN);
        double rollTicks = this.span(length / ROLL_SPEED);
        int bounces = Math.max(1, (int) Math.round(length / BOUNCE_EVERY));
        for (int i = 1; i <= bounces; i++) {
            double part = (double) i / bounces;
            Vec3 point = this.ground(landing.add(toward.scale(length * part))).add(lift);
            path.arc(dropTicks + rollTicks * part, point, MotionPath.Ease.LINEAR, BOUNCE_HEIGHT * this.up() * (1.0D - 0.5D * part));
        }
        shell.follow(path.build());
        this.strike = this.strike(this.lane(landing, landing.add(toward.scale(length)), RADIUS, GROW, GROW + DROP, length / ROLL_SPEED),
                QueenHit.SHELL, null).rolling(shell::center, RADIUS);
    }

    private void snapShut() {
        if (this.shell == null || this.shell.isRemoved()) {
            return;
        }
        this.shell.pop();
        QueenStrike rolling = this.strike;
        if (rolling != null) {
            this.fight.withdrawLive(strike -> strike == rolling);
        }
        QueenShellEntity around = QueenShellEntity.spawn(this.fight.level(), QueenShellEntity.Kind.SLOW, this.boss.position(), HER_SHELL, this.boss);
        around.cling(this.boss, this.boss.getBbHeight() * 0.5D);
        around.resize(HER_SHELL, this.fight.now(), this.fight.now() + 4);
        this.fight.leave(around, QueenHead.Law.TIME);
        this.fight.slow(SLOWED_TICKS);
        this.fight.retireLater(around, SLOWED_TICKS);
        this.drop();
    }

    @Override
    protected void everyTick(long now) {
        QueenShellEntity shell = this.shell;
        if (shell == null || shell.isRemoved() || this.strike == null || !this.strike.mark.live(now)) {
            return;
        }
        double reach = shell.radius(now) + 0.5D;
        for (LivingEntity victim : this.fight.level().getEntitiesOfClass(LivingEntity.class, shell.getBoundingBox().inflate(1.0D),
                victim -> this.boss.canTargetEntity(victim) && this.boss.withinLeash(victim)
                        && this.fight.upOf(victim) == this.up() && !victim.isPassenger()
                        && victim.getBoundingBox().getCenter().distanceTo(shell.center()) < reach)) {
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOWNESS_TICKS, 1, false, true, true));
        }
    }
}
