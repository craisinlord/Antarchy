package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class FeedingMoves {
    private static final double ROARS = 0.4D;

    private FeedingMoves() {
    }

    static final class CallFeast extends AntzillaAttack {
        CallFeast(AntzillaFight fight) {
            super(fight);
        }

        @Override
        protected AntzillaAction action() {
            return AntzillaAction.ROAR;
        }

        @Override
        protected void script() {
            this.track();
            this.at(ROARS, () -> {
                this.sound(AntzillaSounds.ROAR.get(), 4.0F, 0.85F);
                this.boss.shake(0.4F, 28);
                this.fight.feeding().startFeast();
            });
        }
    }

    static final class CallBeetle extends AntzillaAttack {
        private static final double HEAVES = 1.0D;
        private static final double LAUNCHES = HEAVES + HiveOfferingEntity.HEAVE_TICKS / AntzillaFight.TICKS;
        private static final double FLIGHT = 2.2D;

        @Nullable
        private HiveOfferingEntity lump;
        private boolean launched;

        CallBeetle(AntzillaFight fight) {
            super(fight);
        }

        @Override
        protected AntzillaAction action() {
            return AntzillaAction.ROAR;
        }

        @Override
        protected void script() {
            this.track();
            this.at(ROARS, () -> {
                this.sound(AntzillaSounds.ROAR.get(), 4.0F, 1.0F);
                this.boss.shake(0.3F, 24);
            });
            this.at(HEAVES, () -> this.lump = this.fight.feeding().throwLump());
            this.at(LAUNCHES, this::launch);
        }

        private void launch() {
            Vec3 spot = this.fight.feeding().lumpTarget();
            if (this.lump == null || spot == null) {
                return;
            }
            this.launched = true;
            this.lump.launch(spot, this.span(FLIGHT));
            GroundMark mark = this.circle(spot, HiveOfferingEntity.LUMP_RADIUS, LAUNCHES, LAUNCHES + FLIGHT, 0.0D);
            this.fight.strike(new AntzillaStrike(mark, AntzillaStrike.Kind.METEOR, () -> {
                this.boss.shake(0.5F, 12);
                this.sound(AntzillaSounds.LAND.get(), 3.0F, 0.8F);
                this.fight.effects().blast(spot, HiveOfferingEntity.LUMP_RADIUS);
            }));
        }

        @Override
        protected void stop() {
            if (this.lump != null && !this.launched) {
                this.lump.crumble();
            }
        }
    }

    static final class Fetch extends AntzillaAttack {
        private static final double SPEED = 5.5D;
        private static final double STOPS_SHORT = 7.0D;
        private static final double TURN_PER_SECOND = Math.toRadians(120.0D);
        private static final double SHORTEST_TURN = 0.4D;
        private static final double BITES = 0.4D;

        private final HiveOfferingEntity lump;
        private double angle;
        private double turn = SHORTEST_TURN;

        Fetch(AntzillaFight fight, HiveOfferingEntity lump) {
            super(fight);
            this.lump = lump;
        }

        @Override
        protected AntzillaAction action() {
            return AntzillaAction.CRAWL;
        }

        @Override
        protected void script() {
            Vec3 from = this.ground();
            this.angle = AntzillaFight.angleTo(from, this.lump.position());
            this.face(this.angle);
            this.sound(AntzillaSounds.GROWL.get(), 3.0F, 1.0F);
            this.turn = Math.max(SHORTEST_TURN, Math.abs(AntzillaFight.turnBetween(this.boss.facingAngle(), this.angle)) / TURN_PER_SECOND);
            double wanted = Math.max(0.0D, this.lump.position().subtract(from).horizontalDistance() - STOPS_SHORT);
            Vec3 end = this.fight.advance(from, this.angle, wanted);
            double distance = end.subtract(from).horizontalDistance();
            double arrives = this.turn + distance / SPEED;
            if (distance > 0.5D) {
                this.at(this.turn, () -> this.boss.followPath(this.walk(this.turn, from, end, SPEED)));
            }
            this.at(arrives + BITES, () -> this.bite(end));
            this.until(arrives + BITES + 0.2D);
        }

        private void bite(Vec3 at) {
            if (this.lump.position().subtract(at).horizontalDistance() < STOPS_SHORT + 2.0D) {
                this.lump.swallowed();
            } else {
                this.lump.giveUp();
            }
        }

        @Override
        protected void everyTick(long now) {
            if (!this.lump.lyingFor(0)) {
                this.finishNow();
                return;
            }
            if (this.time() >= this.turn) {
                this.boss.clearWay(this.angle);
            }
        }
    }

    static final class Overfeed extends AntzillaAttack {
        private static final double POUR_ENDS = 3.0D;

        Overfeed(AntzillaFight fight) {
            super(fight);
        }

        @Override
        protected AntzillaAction action() {
            return AntzillaAction.ROAR;
        }

        @Override
        boolean interruptible() {
            return false;
        }

        @Override
        protected void script() {
            this.hold();
            this.fight.feeding().pour();
            this.at(ROARS, () -> {
                this.sound(AntzillaSounds.ROAR.get(), 5.0F, 0.75F);
                this.boss.shake(0.4F, 40);
            });
            this.at(POUR_ENDS - 0.1D, () -> this.fight.startNext(new MeltdownAttack(this.fight)));
            this.until(POUR_ENDS);
        }

        @Override
        protected void stop() {
            this.fight.feeding().pourOver();
            if (!this.ranToEnd()) {
                this.boss.meltdownCutOff();
            }
        }
    }
}
