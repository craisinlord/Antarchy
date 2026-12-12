package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class LastStingAttack extends EmperorAttack {
    static final double OPENS = 7.8D;
    static final double CLOSES = 12.8D;
    private static final double[] CHASE = {1.7D, 2.3D, 2.9D, 3.5D, 4.1D, 4.7D};
    private static final double CHASE_COMMIT_SECONDS = 0.45D;
    private static final double CHASE_RADIUS = 1.2D;
    private static final double STING_REACH = 4.9D;
    private static final double LUNGE = 7.4D;
    private static final double LUNGE_TELL = 1.35D;
    private static final double LUNGE_LENGTH = 12.6D;
    private static final double LUNGE_HALF = 1.3D;
    private static final double SHELL_REACH = 7.6D;
    private static final double SHELL_WIDTH = 3.0D;
    private static final double OPEN_LUNGE = 5.0D;

    private final Vec3[] stops = new Vec3[CHASE.length];
    @Nullable
    private EmptyShellEntity struck;

    LastStingAttack(EmperorFight fight) {
        super(fight);
    }

    @Override
    protected EmperorAction action() {
        return EmperorAction.LAST_STING;
    }

    @Override
    protected void script() {
        this.track();
        for (int i = 0; i < CHASE.length; i++) {
            int number = i;
            this.at(this.commit(CHASE[i], CHASE_COMMIT_SECONDS), () -> this.follow(number));
        }
        this.at(LUNGE - LUNGE_TELL, this::aimLunge);
    }

    private void follow(int number) {
        double hit = CHASE[number];
        Vec3 spot = this.fight.spotOf(this.fight.target());
        Vec3 before = number == 0 ? this.ground() : this.stops[number - 1];
        double away = EmperorFight.angleTo(spot, before);
        double distance = spot.subtract(before).horizontalDistance();
        Vec3 stop = this.fight.advance(before, distance > STING_REACH ? away + Math.PI : away, Math.abs(distance - STING_REACH));
        this.stops[number] = stop;
        long now = this.fight.now();
        MotionPath.Builder path = MotionPath.from(now, this.boss.position());
        if (number > 0) {
            path.to(Math.max(1L, this.tick(CHASE[number - 1] - 0.08D) - now), before, MotionPath.Ease.LINEAR);
        }
        this.boss.followPath(path.to(Math.max(2L, this.tick(hit - 0.08D) - now), stop, MotionPath.Ease.SMOOTH).build());
        this.face(EmperorFight.angleTo(stop, spot));
        GroundMark mark = this.circle(spot, CHASE_RADIUS, this.commit(hit, CHASE_COMMIT_SECONDS), hit, 0.0D);
        float pitch = 1.1F + number * 0.07F;
        this.fight.strike(new EmperorStrike(mark, EmperorStrike.Kind.CHASE_STING, () -> {
            this.fight.effects().slam(spot, 0.7D);
            this.fight.effects().venom(spot, 6, 0.3D);
            this.boss.shake(0.2F, 4);
            this.boss.sting(pitch);
        }).unmarked());
    }

    private void aimLunge() {
        Vec3 from = this.ground();
        double angle = this.aim(from);
        this.face(angle);
        this.sound(AntarchySoundEvents.EMPEROR_SCORPION_AMBIENT.get(), 2.0F, 0.6F);
        this.boss.creak();
        EmptyShellEntity shell = this.boss.shell();
        double move = this.fight.floor().reach(from, angle, OPEN_LUNGE);
        if (shell != null) {
            Vec3 to = shell.position().subtract(from);
            double along = to.x * Math.sin(angle) + to.z * Math.cos(angle);
            double across = Math.abs(to.x * Math.cos(angle) - to.z * Math.sin(angle));
            if (across < SHELL_WIDTH && along > 3.5D && along < LUNGE_LENGTH + 2.0D) {
                this.struck = shell;
                move = along - SHELL_REACH;
            }
        }
        Vec3 end = this.fight.onFloor(EmperorFight.off(from, angle, move));
        long start = this.tick(LUNGE - 0.16D);
        this.boss.followPath(MotionPath.from(start, from).to(Math.max(1L, this.tick(LUNGE) - start), end, MotionPath.Ease.LINEAR).build());
        GroundMark mark = this.lane(from, angle, LUNGE_HALF, this.fight.run(from, angle, LUNGE_LENGTH), LUNGE - LUNGE_TELL, LUNGE, 0.1D);
        this.fight.strike(new EmperorStrike(mark, EmperorStrike.Kind.LUNGE, () -> this.land(EmperorFight.off(end, angle, 5.0D))));
    }

    private void land(Vec3 tip) {
        this.stung(tip);
        this.hold();
        EmptyShellEntity shell = this.struck;
        if (shell == null || shell.isRemoved()) {
            this.show(EmperorAction.LUNGE_MISS);
            this.until(this.time() + EmperorAction.LUNGE_MISS.length());
            return;
        }
        this.fight.effects().chips(tip.add(0.0D, 1.2D, 0.0D));
        this.boss.shake(0.8F, 10);
        this.sound(SoundEvents.DEEPSLATE_BREAK, 2.5F, 0.5F);
        this.sound(AntarchySoundEvents.EMPEROR_SCORPION_HURT.get(), 2.0F, 1.2F);
        boolean last = shell.takeLunge();
        if (last) {
            this.at(CLOSES, shell::crumble);
        }
    }
}
