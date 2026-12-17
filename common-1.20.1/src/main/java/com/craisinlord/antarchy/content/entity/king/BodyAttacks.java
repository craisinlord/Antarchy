package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class BodyAttacks {
    private BodyAttacks() {
    }

    abstract static class Body extends KingAttack {
        Body(KingFight fight, @Nullable LivingEntity target) {
            super(fight, target);
        }

        @Override
        Set<KingTrack> tracks() {
            return tracks(KingTrack.BODY);
        }

        @Override
        protected void stop() {
            this.boss.endMove(KingTrack.BODY);
            this.boss.setStriding(false);
            this.boss.setFlying(false);
        }

        protected final void land(Vec3 at, double when) {
            this.at(when, () -> {
                this.boss.setFlying(false);
                this.effects().crash(at, 5.0D);
                this.effects().shake(0.4F, 8);
                this.sound(AntarchySoundEvents.KING_STOMP.get(), at, 3.0F, 1.1F);
                this.fight.rescan();
            });
        }
    }

    static final class Perch extends Body {
        private static final double NEAR = 13.0D;
        private static final double SPEED = 16.0D;
        private static final double POST_CLEAR = 8.0D;

        private Vec3 spot = Vec3.ZERO;
        private double flight;

        Perch(KingFight fight, LivingEntity target) {
            super(fight, target);
        }

        @Override
        double warning() {
            return 0.0D;
        }

        @Override
        boolean dangerous() {
            return false;
        }

        @Override
        boolean fits() {
            if (!super.fits()) {
                return false;
            }
            Vec3 toward = KingFight.flat(this.target.position(), this.boss.position());
            double base = Math.atan2(toward.x, toward.z);
            double[] turns = {0.0D, 0.6D, -0.6D, 1.2D, -1.2D, 2.0D, -2.0D, Math.PI};
            search:
            for (double reach : new double[] {NEAR, 9.0D, 6.0D}) {
                for (double turn : turns) {
                    Vec3 candidate = this.target.position().add(KingFight.heading(base + turn).scale(reach));
                    Vec3 floor = this.boss.footing(new Vec3(candidate.x, this.target.getY(), candidate.z));
                    if (Math.abs(floor.y - this.target.getY()) < 5.0D && this.fight.onFloor(candidate) && this.fight.law().postNear(floor, POST_CLEAR) == null) {
                        this.spot = floor;
                        break search;
                    }
                }
            }
            if (this.spot == Vec3.ZERO) {
                Vec3 beside = this.target.position().add(toward.scale(4.0D));
                Vec3 floor = this.boss.footing(beside);
                this.spot = Math.abs(floor.y - this.target.getY()) < 5.0D ? floor : new Vec3(beside.x, this.target.getY(), beside.z);
            }
            this.flight = Mth.clamp(this.boss.position().distanceTo(this.spot) / SPEED, 0.8D, 6.0D);
            return true;
        }

        @Override
        protected void script() {
            this.play(KingTrack.BODY, KingMove.FLY, 0.0D);
            this.face(this.spot);
            this.sound(AntarchySoundEvents.KING_WING_FLAP.get(), this.boss.position(), 3.0F, 1.0F);
            this.fly(0.0D, this.flight, this.spot, MotionPath.Ease.SMOOTH, Math.min(8.0D, this.flight * 3.0D));
            this.at(this.flight * 0.7D, () -> this.face(this.target.position()));
            this.land(this.spot, this.flight);
            this.until(this.flight + 0.3D);
        }
    }

    static final class Rise extends Body {
        private final Vec3 spot;
        private double flight;

        Rise(KingFight fight, Vec3 spot) {
            super(fight, null);
            this.spot = spot;
        }

        @Override
        double warning() {
            return 0.0D;
        }

        @Override
        boolean dangerous() {
            return false;
        }

        @Override
        boolean fits() {
            this.flight = Mth.clamp(this.boss.position().distanceTo(this.spot) / 14.0D, 2.0D, 8.0D);
            return true;
        }

        @Override
        boolean interruptible() {
            return false;
        }

        @Override
        protected void script() {
            this.play(KingTrack.BODY, KingMove.FLY, 0.0D);
            this.sound(AntarchySoundEvents.KING_ROAR.get(), this.boss.position(), 5.0F, 0.9F);
            this.face(this.spot);
            this.fly(0.3D, 0.3D + this.flight, this.spot, MotionPath.Ease.SMOOTH, 10.0D);
            this.land(this.spot, 0.3D + this.flight);
            this.until(this.flight + 0.8D);
        }
    }

    static final class Stomp extends Body {
        private static final double SLAMS = 2.4D;
        private static final double RADIUS = 7.0D;

        Stomp(KingFight fight, LivingEntity target) {
            super(fight, target);
        }

        @Override
        double warning() {
            return SLAMS;
        }

        @Override
        boolean fits() {
            return super.fits() && !this.boss.isFlying() && this.middle().distanceTo(this.target.position()) < RADIUS + 5.0D
                    && this.fight.law().postNear(this.ground(this.middle()), RADIUS + 1.0D) == null;
        }

        private Vec3 middle() {
            return this.boss.position().add(this.fight.forward().scale(4.0D));
        }

        @Override
        protected void script() {
            Vec3 middle = this.ground(this.middle());
            this.sound(AntarchySoundEvents.KING_ROAR.get(), middle, 4.0F, 1.1F);
            this.play(KingTrack.BODY, KingMove.STOMP, SLAMS - KingMove.SLAM);
            this.strike(this.circle(middle, RADIUS, 0.0D, SLAMS, 0.0D), KingHit.STOMP, () -> {
                this.effects().crash(middle, RADIUS);
                this.effects().shake(0.8F, 12);
                this.sound(AntarchySoundEvents.KING_STOMP.get(), middle, 4.0F, 0.9F);
            }).tall();
            this.until(SLAMS + 0.8D);
        }
    }

    static final class Edict extends Body {
        private static final double PASSES = 1.4D;
        private static final double PAST = 12.0D;
        private static final double HALF = 2.0D;
        private static final double RUN = 26.0D;
        private static final double STAYS = 6.0D;

        Edict(KingFight fight, LivingEntity target) {
            super(fight, target);
        }

        @Override
        Set<KingTrack> tracks() {
            return tracks(KingTrack.BODY, KingTrack.FIRE);
        }

        @Override
        KingHead head() {
            return KingHead.FIRE;
        }

        @Override
        double warning() {
            return PASSES;
        }

        @Override
        boolean fits() {
            return super.fits() && !this.boss.broken(KingHead.FIRE) && this.target.distanceTo(this.boss) < 56.0D;
        }

        @Override
        protected void script() {
            Vec3 at = this.aim();
            Vec3 start = this.ground(this.boss.position());
            Vec3 way = KingFight.flat(start, at);
            Vec3 end = this.ground(at.add(way.scale(PAST)));
            double length = start.distanceTo(end);
            double pass = Math.max(0.4D, length / RUN);
            this.face(at);
            this.play(KingTrack.BODY, KingMove.FLY, 0.0D);
            this.fly(0.0D, 0.8D, start.add(0.0D, 3.0D, 0.0D), MotionPath.Ease.OUT, 0.0D);
            this.sound(AntarchySoundEvents.KING_WING_FLAP.get(), start, 3.0F, 0.9F);
            this.at(PASSES, () -> {
                long from = this.tick(PASSES);
                this.boss.followPath(MotionPath.from(from, this.boss.position()).to(this.span(pass), end.add(0.0D, 2.0D, 0.0D), MotionPath.Ease.LINEAR).build());
                this.play(KingTrack.FIRE, KingMove.BREATH, PASSES - KingMove.BREATH_OPENS);
                this.sound(AntarchySoundEvents.KING_FIREBALL_SHOOT.get(), start, 3.0F, 0.7F);
            });
            this.strike(this.front(start, end, HALF, 0.0D, PASSES, pass), KingHit.EDICT, null).tall();
            this.at(PASSES + pass * 0.5D, () -> {
                this.strike(this.lane(start, end, HALF, PASSES + pass * 0.5D, PASSES + pass * 0.5D, STAYS), KingHit.FLAMES, null);
                this.fight.burn(start, end, this.tick(PASSES + pass * 0.5D + STAYS));
            });
            this.land(end, PASSES + pass + 0.05D);
            this.until(PASSES + pass + 0.5D);
        }
    }

    static final class Charge extends Body {
        static final double RUNS = 2.0D;
        private static final double PAST = 12.0D;
        private static final double HALF = 4.5D;
        private static final double RUN = 30.0D;
        private static final double SHORTEST = 4.0D;
        private static final double LINE_MARGIN = 1.0D;
        private static final double HALT_OPENS = 0.55D;
        private static final double HALT_RISES = 0.55D;

        private double stop = Double.MAX_VALUE;

        Charge(KingFight fight, LivingEntity target) {
            super(fight, target);
        }

        @Override
        double warning() {
            return RUNS;
        }

        @Override
        boolean fits() {
            if (!super.fits() || this.boss.isFlying() || this.target.distanceTo(this.boss) >= 44.0D || this.target.distanceTo(this.boss) <= 8.0D) {
                return false;
            }
            Vec3 start = this.boss.position();
            double ahead = 0.0D;
            for (KingHead head : KingHead.values()) {
                if (!this.boss.broken(head)) {
                    ahead = Math.max(ahead, head.mouthAhead());
                }
            }
            this.stop = this.fight.law().lineAhead(start, KingFight.flat(start, this.target.position())) - ahead - LINE_MARGIN;
            return this.stop >= SHORTEST;
        }

        @Override
        protected void script() {
            Vec3 at = this.aim();
            Vec3 start = this.ground(this.boss.position());
            Vec3 way = KingFight.flat(start, at);
            Vec3 past = this.ground(at.add(way.scale(PAST)));
            boolean halts = start.distanceTo(past) > this.stop;
            Vec3 end = halts ? this.ground(start.add(way.scale(this.stop))) : past;
            double run = Math.max(0.3D, start.distanceTo(end) / RUN);
            this.face(at);
            this.sound(AntarchySoundEvents.KING_ROAR.get(), start, 4.0F, 1.0F);
            GroundMark lane = this.lane(start, end, HALF, 0.0D, RUNS, run);
            this.marked(lane, KingHit.CHARGE, null).tall();
            this.at(RUNS, () -> {
                this.boss.setStriding(true);
                this.play(KingTrack.BODY, KingMove.WALK, RUNS);
                long from = this.tick(RUNS);
                this.boss.followPath(MotionPath.from(from, this.boss.position()).to(this.span(run), end, MotionPath.Ease.LINEAR).build());
                this.effects().shake(0.5F, this.span(run));
            });
            if (!halts) {
                this.until(RUNS + run + 0.4D);
                return;
            }
            double stops = RUNS + run;
            this.at(stops, () -> {
                this.boss.setStriding(false);
                this.play(KingTrack.BODY, KingMove.HALT, stops);
                this.effects().crash(end, 4.0D);
                this.effects().shake(0.6F, 10);
                this.sound(AntarchySoundEvents.KING_STOMP.get(), end, 4.0F, 0.7F);
                this.sound(AntarchySoundEvents.KING_ROAR.get(), end, 3.0F, 0.7F);
            });
            this.at(stops + HALT_OPENS, () -> this.boss.open(KingOpening.ALL, this.tick(stops + KingMove.HALT_LENGTH - HALT_RISES)));
            this.until(stops + KingMove.HALT_LENGTH);
        }

        @Override
        boolean interruptible() {
            return this.boss.move(KingTrack.BODY) != KingMove.HALT;
        }
    }

    static final class Dive extends Body {
        private static final double MARK = 1.6D;
        private static final double DROPS = MARK + 1.96D;
        private static final double FALL = 0.4D;
        private static final double RADIUS = 5.0D;

        @Nullable
        private Vec3 cloud;

        Dive(KingFight fight, LivingEntity target) {
            super(fight, target);
        }

        @Override
        double warning() {
            return DROPS - MARK;
        }

        @Override
        boolean fits() {
            if (!super.fits() || this.boss.stage() < 2) {
                return false;
            }
            this.cloud = this.fight.tree().cloudOver(this.target.position(), 90);
            return this.cloud != null;
        }

        @Override
        protected void script() {
            Vec3 cloud = this.cloud != null ? this.cloud : this.target.position().add(0.0D, 30.0D, 0.0D);
            Vec3 high = new Vec3(this.boss.getX(), cloud.y + 8.0D, this.boss.getZ());
            this.play(KingTrack.BODY, KingMove.FLY, 0.0D);
            this.sound(AntarchySoundEvents.KING_WING_FLAP.get(), this.boss.position(), 4.0F, 0.8F);
            this.fly(0.0D, MARK - 0.1D, high, MotionPath.Ease.IN, 0.0D);
            this.at(MARK, () -> {
                Vec3 at = this.aim();
                Vec3 over = new Vec3(at.x, cloud.y + 6.0D, at.z);
                this.boss.followPath(MotionPath.from(this.tick(MARK), this.boss.position()).to(this.span(DROPS - FALL - MARK), over, MotionPath.Ease.SMOOTH)
                        .to(this.span(DROPS - MARK), at, MotionPath.Ease.IN).build());
                this.marked(this.circle(at, RADIUS, MARK, DROPS, 0.0D), KingHit.DIVE, () -> {
                    this.boss.setFlying(false);
                    this.effects().crash(at, RADIUS + 2.0D);
                    this.effects().shake(1.2F, 18);
                    this.sound(AntarchySoundEvents.KING_STOMP.get(), at, 5.0F, 0.7F);
                    this.sound(SoundEvents.GENERIC_EXPLODE, at, 3.0F, 0.6F);
                    this.fight.rescan();
                }).tall();
                for (double t = MARK; t < DROPS - FALL; t += 0.2D) {
                    this.at(t, () -> this.effects().puff(ParticleTypes.CLOUD, new Vec3(at.x, cloud.y, at.z), 14, 2.5D, 0.05D));
                }
                this.at(DROPS - FALL * 0.6D, () -> this.effects().cloudburst(new Vec3(at.x, cloud.y, at.z)));
                this.play(KingTrack.BODY, KingMove.STOMP, DROPS - KingMove.SLAM);
            });
            this.until(DROPS + 0.9D);
        }
    }

    static final class Grid extends Body {
        private static final double FIRST = 1.46D;
        private static final double SECOND = FIRST + 1.5D;
        private static final double CELL = 6.0D;
        private static final int CELLS = 4;

        Grid(KingFight fight, LivingEntity target) {
            super(fight, target);
        }

        @Override
        protected double pace() {
            return HeadAttacks.fairPace(this.fight);
        }

        @Override
        Set<KingTrack> tracks() {
            return tracks(KingTrack.BODY, KingTrack.CROWN);
        }

        @Override
        KingHead head() {
            return KingHead.CROWN;
        }

        @Override
        double warning() {
            return FIRST;
        }

        @Override
        boolean fits() {
            return super.fits() && this.boss.stage() >= 3 && this.fight.law().active() != KingDecree.HOLD_YOUR_GROUND
                    && this.target.distanceTo(this.boss) < 48.0D;
        }

        @Override
        protected void script() {
            Vec3 at = this.aim();
            this.face(at);
            this.play(KingTrack.CROWN, KingMove.SHOOT, FIRST - KingMove.WHIP);
            this.play(KingTrack.BODY, KingMove.FLY, 0.0D);
            this.fly(0.0D, 0.8D, this.boss.position().add(0.0D, 4.0D, 0.0D), MotionPath.Ease.OUT, 0.0D);
            double corner = -CELL * CELLS / 2.0D + CELL / 2.0D;
            for (int i = 0; i < CELLS; i++) {
                for (int j = 0; j < CELLS; j++) {
                    Vec3 centre = at.add(corner + i * CELL, 0.0D, corner + j * CELL);
                    boolean first = (i + j) % 2 == 0;
                    double show = first ? 0.0D : FIRST;
                    double strike = first ? FIRST : SECOND;
                    boolean loud = i == 0 && j < 2;
                    this.marked(this.square(centre, CELL / 2.0D, show, strike, 0.0D), KingHit.GRID, () -> {
                        Vec3 floor = this.ground(centre);
                        this.effects().bolt(floor, loud);
                    });
                }
            }
            this.at(FIRST - KingMove.WHIP, () -> this.effects().charge(KingHead.CROWN));
            this.at(SECOND - KingMove.WHIP, () -> {
                this.play(KingTrack.CROWN, KingMove.SHOOT, SECOND - KingMove.WHIP);
                this.effects().charge(KingHead.CROWN);
            });
            this.at(SECOND + 0.2D, () -> this.boss.stopPath());
            this.until(SECOND + 0.6D);
        }

        @Override
        protected void stop() {
            super.stop();
            this.boss.endMove(KingTrack.CROWN);
        }
    }

    static final class Gust extends Body {
        private static final double RANGE = 40.0D;
        private static final double THROW = 3.2D;
        private final long downAt;

        Gust(KingFight fight, long downAt) {
            super(fight, null);
            this.downAt = downAt;
        }

        @Override
        double warning() {
            return 0.0D;
        }

        @Override
        boolean dangerous() {
            return false;
        }

        @Override
        boolean fits() {
            return true;
        }

        @Override
        boolean interruptible() {
            return false;
        }

        @Override
        protected double pace() {
            return 1.0D;
        }

        @Override
        protected void script() {
            double down = (this.downAt - this.fight.now()) / KingFight.TICKS;
            this.play(KingTrack.BODY, KingMove.GUST, down - KingMove.GUST_DOWN);
            this.at(Math.max(0.0D, down - KingMove.GUST_DOWN), () -> this.sound(AntarchySoundEvents.KING_WING_FLAP.get(), this.boss.position(), 5.0F, 0.6F));
            this.at(down, () -> {
                this.effects().shake(0.8F, 14);
                this.effects().gust();
                this.sound(SoundEvents.ENDER_DRAGON_FLAP, this.boss.position(), 5.0F, 0.5F);
                for (Player player : this.fight.players()) {
                    if (player.distanceTo(this.boss) > RANGE || player.isCrouching()) {
                        continue;
                    }
                    Vec3 away = KingFight.flat(this.boss.position(), player.position());
                    this.boss.shove(player, away.scale(THROW), 0.9D);
                    this.fight.law().wasThrown(player);
                }
            });
            this.until(Math.max(down + 0.6D, 2.75D));
        }
    }

    static final class Speak extends KingAttack {
        private final KingDecree decree;

        Speak(KingFight fight, LivingEntity target, KingDecree decree) {
            super(fight, target);
            this.decree = decree;
        }

        @Override
        Set<KingTrack> tracks() {
            return tracks(KingTrack.CROWN);
        }

        @Override
        KingHead head() {
            return KingHead.CROWN;
        }

        @Override
        double warning() {
            return 0.0D;
        }

        @Override
        boolean dangerous() {
            return false;
        }

        @Override
        boolean fits() {
            return !this.boss.broken(KingHead.CROWN);
        }

        @Override
        protected void script() {
            this.play(KingTrack.CROWN, KingMove.DECREE, 0.0D);
            this.sound(AntarchySoundEvents.KING_DECREE_CAST.get(), this.fight.mouth(KingHead.CROWN), 5.0F, 1.0F);
            this.at(KingMove.WHIP, () -> {
                this.sound(AntarchySoundEvents.KING_DECREE.get(), this.fight.mouth(KingHead.CROWN), 5.0F, 1.0F);
                this.effects().roar();
                this.fight.law().enact(this.decree, this.speed());
            });
            this.until(1.25D);
        }

        @Override
        protected void stop() {
            this.boss.endMove(KingTrack.CROWN);
        }
    }

    static final class Gloat extends KingAttack {
        static final double LENGTH = 2.6D;

        Gloat(KingFight fight, LivingEntity over) {
            super(fight, over);
        }

        @Override
        Set<KingTrack> tracks() {
            return EnumSet.allOf(KingTrack.class);
        }

        @Override
        double warning() {
            return 0.0D;
        }

        @Override
        boolean dangerous() {
            return false;
        }

        @Override
        boolean interruptible() {
            return false;
        }

        @Override
        protected void script() {
            this.face(this.target.position());
            this.play(KingTrack.BODY, KingMove.ROAR, 0.0D);
            this.sound(AntarchySoundEvents.KING_SUCCESS.get(), this.boss.position(), 5.0F, 1.0F);
            this.at(0.3D, () -> this.boss.open(KingOpening.CHEST, this.tick(LENGTH)));
            this.until(LENGTH + 0.3D);
        }

        @Override
        protected void stop() {
            this.boss.endMove(KingTrack.BODY);
        }
    }

    static final class Summons extends KingAttack {
        static final double LENGTH = 1.8D;

        private final KingDecree decree;

        Summons(KingFight fight, LivingEntity target, KingDecree decree) {
            super(fight, target);
            this.decree = decree;
        }

        KingDecree decree() {
            return this.decree;
        }

        @Override
        Set<KingTrack> tracks() {
            return tracks(KingTrack.FIRE, KingTrack.CROWN, KingTrack.ICE);
        }

        @Override
        double warning() {
            return 0.0D;
        }

        @Override
        boolean dangerous() {
            return false;
        }

        @Override
        boolean interruptible() {
            return false;
        }

        @Override
        boolean fits() {
            return super.fits() && !this.boss.broken(KingHead.CROWN);
        }

        @Override
        protected void script() {
            this.face(this.target.position());
            this.play(KingTrack.CROWN, KingCourt.summonsFor(this.decree), 0.0D);
            this.sound(AntarchySoundEvents.KING_DECREE_CAST.get(), this.fight.mouth(KingHead.CROWN), 2.0F, 0.6F);
            this.at(0.5D, () -> this.effects().sparks(this.fight.mouth(KingHead.CROWN), 8, 0.6D));
            this.until(LENGTH);
        }

        @Override
        protected void stop() {
            this.boss.endMove(KingTrack.CROWN);
        }
    }

    static final class CourtBow extends KingAttack {
        static final double LENGTH = 3.6D;
        private static final double LOWERED = 0.45D;
        private static final double RISES = 0.5D;

        CourtBow(KingFight fight, LivingEntity over) {
            super(fight, over);
        }

        @Override
        Set<KingTrack> tracks() {
            return EnumSet.allOf(KingTrack.class);
        }

        @Override
        double warning() {
            return 0.0D;
        }

        @Override
        boolean dangerous() {
            return false;
        }

        @Override
        boolean fits() {
            return true;
        }

        @Override
        boolean interruptible() {
            return false;
        }

        @Override
        protected void script() {
            this.boss.stopPath();
            this.boss.setFlying(false);
            if (this.target != null) {
                this.face(this.target.position());
            }
            this.play(KingTrack.BODY, KingMove.COURT_BOW, 0.0D);
            this.sound(AntarchySoundEvents.KING_SUCCESS.get(), this.boss.position(), 5.0F, 1.0F);
            this.at(0.3D, () -> this.sound(AntarchySoundEvents.KING_ROAR.get(), this.boss.position(), 3.0F, 0.8F));
            this.at(LOWERED, () -> this.boss.open(KingOpening.ALL, this.tick(LENGTH - RISES)));
            this.until(LENGTH);
        }

        @Override
        protected void stop() {
            this.boss.endMove(KingTrack.BODY);
        }
    }

    static final class Audience extends KingAttack {
        private final KingHead head;

        Audience(KingFight fight, LivingEntity named) {
            super(fight, named);
            this.head = nearest(fight, named);
        }

        private static KingHead nearest(KingFight fight, LivingEntity named) {
            KingHead best = KingHead.CROWN;
            double closest = Double.MAX_VALUE;
            for (KingHead head : KingHead.values()) {
                if (fight.boss().broken(head) || fight.boss().heads().shielded(head)) {
                    continue;
                }
                double distance = fight.mouth(head).distanceTo(named.position());
                if (distance < closest) {
                    closest = distance;
                    best = head;
                }
            }
            return best;
        }

        @Override
        Set<KingTrack> tracks() {
            return EnumSet.allOf(KingTrack.class);
        }

        @Override
        KingHead head() {
            return this.head;
        }

        @Override
        double warning() {
            return 0.0D;
        }

        @Override
        boolean dangerous() {
            return false;
        }

        @Override
        boolean fits() {
            return super.fits() && !this.boss.broken(this.head);
        }

        @Override
        boolean interruptible() {
            return false;
        }

        @Override
        protected void script() {
            this.face(this.target.position());
            this.play(KingTrack.of(this.head), KingMove.AUDIENCE, 0.0D);
            this.sound(AntarchySoundEvents.KING_SUCCESS.get(), this.boss.position(), 5.0F, 1.1F);
            this.at(CourtBow.LOWERED, () -> this.boss.open(KingOpening.of(this.head), this.tick(CourtBow.LENGTH - CourtBow.RISES)));
            this.until(CourtBow.LENGTH);
        }

        @Override
        protected void stop() {
            this.boss.endMove(KingTrack.of(this.head));
        }
    }

    static final class Convene extends Body {
        private static final double UP = 10.0D;
        private static final double LIFTS = 1.2D;
        private static final double RISEN = 2.8D;
        private static final double FALLS = 4.4D;
        private static final double LANDS = 5.6D;

        Convene(KingFight fight) {
            super(fight, null);
        }

        @Override
        Set<KingTrack> tracks() {
            return EnumSet.allOf(KingTrack.class);
        }

        @Override
        double warning() {
            return 0.0D;
        }

        @Override
        boolean dangerous() {
            return false;
        }

        @Override
        boolean fits() {
            return true;
        }

        @Override
        boolean interruptible() {
            return false;
        }

        @Override
        protected void script() {
            this.boss.stopPath();
            Vec3 spot = this.ground(this.boss.position());
            this.play(KingTrack.CROWN, KingMove.DECREE, 0.0D);
            this.sound(AntarchySoundEvents.KING_DECREE.get(), this.fight.mouth(KingHead.CROWN), 5.0F, 0.7F);
            this.at(LIFTS, () -> {
                this.play(KingTrack.BODY, KingMove.FLY, LIFTS);
                this.sound(AntarchySoundEvents.KING_WING_FLAP.get(), spot, 4.0F, 0.8F);
                this.fly(LIFTS, RISEN, spot.add(0.0D, UP, 0.0D), MotionPath.Ease.SMOOTH, 0.0D);
            });
            this.at(FALLS, () -> this.fly(FALLS, LANDS, spot, MotionPath.Ease.SMOOTH, 0.0D));
            this.land(spot, LANDS);
            this.at(LANDS, () -> {
                this.play(KingTrack.BODY, KingMove.STOMP, LANDS - KingMove.SLAM);
                this.fight.court().raiseRing(spot);
            });
            this.until(LANDS + 1.0D);
        }

        @Override
        protected void stop() {
            super.stop();
            this.boss.endMove(KingTrack.CROWN);
        }
    }
}
