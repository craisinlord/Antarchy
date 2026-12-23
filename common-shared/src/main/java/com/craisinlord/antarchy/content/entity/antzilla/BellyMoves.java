package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class BellyMoves {
    private static final double UNDER = 6.0D;
    private static final double UNDER_HEIGHT = 4.0D;

    private BellyMoves() {
    }

    static boolean isUnder(AntzillaEntity boss, LivingEntity victim) {
        Vec3 apart = victim.position().subtract(boss.position());
        return apart.horizontalDistance() < UNDER && Math.abs(apart.y) < UNDER_HEIGHT;
    }

    static final class Sit extends AntzillaAttack {
        private static final double LANDS = 1.65D;
        private static final double RADIUS = 6.5D;
        private static final double OPENS = 2.2D;

        private boolean caught;

        Sit(AntzillaFight fight) {
            super(fight);
        }

        @Override
        protected AntzillaAction action() {
            return AntzillaAction.SIT;
        }

        @Override
        protected void script() {
            this.hold();
            this.sound(AntzillaSounds.HEAVE.get(), 2.5F, 1.1F);
            Vec3 center = this.ground();
            GroundMark mark = this.circle(center, RADIUS, 0.0D, LANDS, 0.0D);
            this.fight.strike(new AntzillaStrike(mark, AntzillaStrike.Kind.BELLY, () -> {
                this.sound(AntzillaSounds.THUMP.get(), 3.0F, 0.95F);
                this.boss.shake(0.6F, 8);
                this.fight.effects().slam(center, RADIUS);
            }).onHit(victim -> this.caught = true));
            this.at(OPENS - 0.05D, () -> {
                if (this.caught) {
                    this.boss.shutOpening();
                }
            });
        }
    }

    static final class StepAway extends AntzillaAttack {
        private static final double SPEED = 6.0D;
        private static final double DISTANCE = 12.0D;
        private static final double SHORTEST = 8.0D;
        private static final double HOMEWARD = 0.25D;
        private static final double[] WAYS = {Math.PI, Math.PI * 0.75D, -Math.PI * 0.75D, Math.PI * 0.5D, -Math.PI * 0.5D, 0.0D};

        StepAway(AntzillaFight fight) {
            super(fight);
        }

        @Override
        boolean restsAfter() {
            return false;
        }

        @Override
        protected AntzillaAction action() {
            return AntzillaAction.CRAWL;
        }

        @Override
        boolean fits() {
            Vec3 here = this.ground();
            return this.way(here).subtract(here).horizontalDistance() >= SHORTEST;
        }

        @Override
        protected void script() {
            Vec3 here = this.ground();
            Vec3 end = this.way(here);
            this.track();
            this.sound(AntzillaSounds.SHIFT.get(), 2.0F, 1.0F);
            this.boss.followPath(this.walk(0.0D, here, end, SPEED));
            this.until(end.subtract(here).horizontalDistance() / SPEED + 0.1D);
        }

        private Vec3 way(Vec3 here) {
            Vec3 home = this.boss.home();
            Vec3 best = here;
            double most = Double.NEGATIVE_INFINITY;
            for (double way : WAYS) {
                Vec3 end = this.fight.advance(here, this.boss.facingAngle() + way, DISTANCE);
                double worth = end.subtract(here).horizontalDistance() - end.subtract(home).horizontalDistance() * HOMEWARD;
                if (worth > most) {
                    most = worth;
                    best = end;
                }
            }
            return best;
        }
    }
}
