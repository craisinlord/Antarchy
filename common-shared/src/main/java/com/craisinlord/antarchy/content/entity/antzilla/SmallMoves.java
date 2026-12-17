package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.anthology.boss.MotionPath;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class SmallMoves {
    private SmallMoves() {
    }

    static final class Turn extends AntzillaAttack {
        private final double angle;
        private final boolean left;

        Turn(AntzillaFight fight, double angle, boolean left) {
            super(fight);
            this.angle = angle;
            this.left = left;
        }

        @Override
        protected AntzillaAction action() {
            return this.left ? AntzillaAction.TURN_LEFT : AntzillaAction.TURN_RIGHT;
        }

        @Override
        protected void script() {
            this.face(this.angle);
            this.sound(AntzillaSounds.SHIFT.get(), 1.5F, 0.95F + this.fight.random().nextFloat() * 0.1F);
        }
    }

    static final class Flinch extends AntzillaAttack {
        Flinch(AntzillaFight fight) {
            super(fight);
        }

        @Override
        protected AntzillaAction action() {
            return AntzillaAction.FLINCH;
        }

        @Override
        protected void script() {
            this.hold();
            this.sound(AntzillaSounds.HURT_OPEN.get(), 3.0F, 0.9F);
        }
    }

    static final class Roar extends AntzillaAttack {
        Roar(AntzillaFight fight) {
            super(fight);
        }

        @Override
        protected AntzillaAction action() {
            return AntzillaAction.ROAR;
        }

        @Override
        protected void script() {
            this.track();
            this.at(0.4D, () -> {
                this.sound(AntzillaSounds.ROAR.get(), 4.0F, 1.0F);
                this.boss.shake(0.3F, 24);
            });
        }
    }

    static final class Crawl extends AntzillaAttack {
        private static final double SPEED = 5.0D;
        private static final double SHORTEST_TURN = 0.3D;
        private static final double TURN_PER_SECOND = Math.toRadians(120.0D);
        private static final double STEP = 2.0D;

        @Nullable
        private final AntzillaAttack then;
        private double angle;
        private double turn = SHORTEST_TURN;

        Crawl(AntzillaFight fight, @Nullable AntzillaAttack then) {
            super(fight);
            this.then = then;
        }

        @Override
        protected AntzillaAction action() {
            return AntzillaAction.CRAWL;
        }

        @Override
        boolean interruptible() {
            return this.then == null;
        }

        @Override
        protected void script() {
            Vec3 from = this.ground();
            Vec3 home = this.fight.onCourtFloor(this.boss.home());
            double distance = from.subtract(home).horizontalDistance();
            this.angle = AntzillaFight.angleTo(from, home);
            this.face(this.angle);
            this.sound(AntzillaSounds.SHIFT.get(), 1.5F, 0.9F + this.fight.random().nextFloat() * 0.1F);
            this.turn = Math.max(SHORTEST_TURN, Math.abs(AntzillaFight.turnBetween(this.boss.facingAngle(), this.angle)) / TURN_PER_SECOND);
            double arrive = this.turn + distance / SPEED;
            this.until(arrive + 0.1D);
            if (distance > 0.5D) {
                long start = this.tick(this.turn);
                MotionPath.Builder path = MotionPath.from(start, this.boss.position());
                int steps = Math.max(1, (int) Math.ceil(distance / STEP));
                for (int i = 1; i <= steps; i++) {
                    double part = i / (double) steps;
                    Vec3 flat = from.add(home.subtract(from).scale(part));
                    Vec3 point = i == steps ? home : this.fight.onFloor(flat);
                    path.to(Math.max(1L, Math.round(distance * part / SPEED * AntzillaFight.TICKS)), point, MotionPath.Ease.LINEAR);
                }
                this.at(this.turn, () -> this.boss.followPath(path.build()));
            }
            if (this.then != null) {
                AntzillaAttack next = this.then;
                this.at(arrive, () -> {
                    this.fight.startNext(next);
                    this.finishNow();
                });
            }
        }

        @Override
        protected void everyTick(long now) {
            if (this.time() >= this.turn) {
                this.boss.clearWay(this.angle);
            }
        }
    }
}
