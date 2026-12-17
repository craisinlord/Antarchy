package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Something that hurts whoever it touches, for as long as it lasts. */
abstract class KingHazard {
    protected final KingFight fight;
    private final KingHit hit;
    private final long start;
    private final double lasts;

    KingHazard(KingFight fight, KingHit hit, double lasts) {
        this.fight = fight;
        this.hit = hit;
        this.start = fight.now();
        this.lasts = lasts;
    }

    abstract boolean touches(LivingEntity foe, Vec3 at, double up, double age);

    void run(double age) {
    }

    void stop() {
    }

    Vec3 from() {
        return this.fight.boss().position();
    }

    final boolean tick(long now) {
        double age = (now - this.start) / KingFight.TICKS;
        if (age >= this.lasts) {
            return true;
        }
        this.run(age);
        for (LivingEntity foe : this.fight.foes()) {
            Vec3 at = foe.position();
            if (this.touches(foe, at, this.fight.place().up(foe), age)) {
                this.fight.hurt(foe, this.hit, KingFight.flat(this.from(), at));
            }
        }
        return false;
    }

    /** Anything the client draws from a KingShape. */
    static class Shaped extends KingHazard {
        protected final Vec3 centre;
        protected final KingHazardEntity shown;
        private KingShape shape;

        Shaped(KingFight fight, KingHit hit, Vec3 centre, KingShape shape) {
            super(fight, hit, shape.lasts());
            this.centre = centre;
            this.shape = shape;
            this.shown = KingHazardEntity.show(fight.level(), fight.boss(), fight.place().courtOr(centre), centre, shape, fight.now());
        }

        protected final void shape(KingShape shape) {
            this.shape = shape;
            this.shown.shape(shape);
        }

        @Override
        boolean touches(LivingEntity foe, Vec3 at, double up, double age) {
            return this.shape.touches(at.x - this.centre.x, up, at.z - this.centre.z, age);
        }

        @Override
        Vec3 from() {
            return this.centre;
        }

        @Override
        void stop() {
            this.shown.fade();
        }
    }

    interface Aim {
        /** Which way the beam points at this age, from where the mouth is now. */
        Vec3 way(double age, Vec3 mouth);
    }

    static final class Beam extends KingHazard {
        private static final double LOW = 0.85D;
        private static final double TALL = 3.0D;
        private static final double FARTHEST = 90.0D;
        private static final double NEAREST = 24.0D;
        private final KingHead head;
        private final Aim aim;
        private final double warm;
        private final double half;
        private final boolean low;
        private final KingBeamEntity shown;
        private Vec3 mouth;
        private Vec3 way = Vec3.ZERO;
        private double length;
        private boolean fired;

        Beam(KingFight fight, KingHit hit, KingHead head, double warm, double lasts, double half, boolean low, Aim aim) {
            super(fight, hit, warm + lasts);
            this.head = head;
            this.aim = aim;
            this.warm = warm;
            this.half = half;
            this.low = low;
            this.mouth = fight.mouth(head);
            this.point(0.0D);
            this.shown = KingBeamEntity.charge(fight.level(), fight.boss(), head, this.mouth, this.end(), half, fight.tick(warm), fight.tick(warm + lasts));
            fight.effects().sound(AntarchySoundEvents.KING_DECREE_CAST.get(), this.mouth, 1.6F, 1.3F + (float) head.sign() * 0.2F);
        }

        private void point(double age) {
            this.way = this.aim.way(Math.max(age, this.warm), this.mouth);
            this.mouth = this.fight.mouth(this.head, this.way);
            this.length = NEAREST;
            while (this.length < FARTHEST && this.fight.place().onCourt(this.mouth.add(this.way.scale(this.length)))) {
                this.length += 2.0D;
            }
        }

        private Vec3 end() {
            return this.fight.ground(this.mouth.add(this.way.scale(this.length))).add(0.0D, 0.4D, 0.0D);
        }

        @Override
        void run(double age) {
            this.point(age);
            this.shown.aim(this.mouth, this.end());
            if (!this.fired && age >= this.warm) {
                this.fired = true;
                float pitch = this.head == KingHead.FIRE ? 0.9F : this.head == KingHead.ICE ? 1.25F : 1.05F;
                this.fight.effects().sound(AntarchySoundEvents.KING_BEAM_SHOOT.get(), this.mouth, 4.0F, pitch);
                this.fight.effects().shake(0.15F, 5);
            }
        }

        @Override
        boolean touches(LivingEntity foe, Vec3 at, double up, double age) {
            double along = KingFight.along(at, this.mouth, this.way);
            return age >= this.warm && along > 0.0D && along < this.length && up < (this.low ? LOW : TALL)
                    && Math.abs(KingFight.across(at, this.mouth, this.way)) < this.half + foe.getBbWidth() * 0.5D;
        }

        @Override
        Vec3 from() {
            return this.mouth;
        }

        @Override
        void stop() {
            this.shown.fade();
        }
    }

    /** A fireball, an ice ball or a bolt, thrown at where you are or where you are going. */
    static final class Shot extends KingHazard {
        private static final double SPEED = 38.0D;
        private static final double SLOWEST = 0.85D;
        private static final double STAYS = 0.12D;
        private static final double WIDE = 2.4D;
        private static final double TALL = 3.0D;
        private final KingHead head;
        private final Vec3 to;
        private final double flies;
        private final boolean patch;
        private final KingShotEntity shown;
        private boolean landed;

        private Shot(KingFight fight, KingHead head, Vec3 mouth, Vec3 to, double flies, boolean patch) {
            super(fight, KingHit.SHOT, flies + STAYS);
            this.head = head;
            this.to = to;
            this.flies = flies;
            this.patch = patch && head != KingHead.CROWN;
            this.shown = KingShotEntity.fire(fight.level(), mouth, to.add(0.0D, 0.5D, 0.0D), fight.now(), fight.tick(flies), head, fight.boss().isGlimmerEcho());
            fight.effects().burst(head, mouth, 0.5D);
            fight.effects().sound(head == KingHead.CROWN ? AntarchySoundEvents.KING_BEAM_SHOOT.get() : AntarchySoundEvents.KING_FIREBALL_SHOOT.get(), mouth, 3.0F,
                    head == KingHead.CROWN ? 1.5F : head == KingHead.ICE ? 1.3F : 1.0F);
        }

        static Shot at(KingFight fight, KingHead head, LivingEntity foe, double lead, boolean patch) {
            Vec3 mouth = fight.mouth(head);
            double flies = Math.max(SLOWEST, KingFight.apart(mouth, foe.position()) / SPEED);
            Vec3 to = fight.read().lead(foe, flies * lead * KingFight.TICKS, 10.0D);
            return new Shot(fight, head, mouth, fight.place().inside(to, 2.0D), flies, patch);
        }

        @Override
        void run(double age) {
            if (this.landed || age < this.flies) {
                return;
            }
            this.landed = true;
            if (this.head == KingHead.CROWN) {
                this.fight.effects().bolt(this.to, false);
                return;
            }
            this.fight.effects().burst(this.head, this.to.add(0.0D, 0.4D, 0.0D), 1.1D);
            this.fight.effects().sound(this.head == KingHead.ICE ? SoundEvents.GLASS_BREAK : SoundEvents.GENERIC_EXPLODE.value(), this.to, 1.4F, this.head == KingHead.ICE ? 0.8F : 1.5F);
            if (this.patch) {
                this.fight.hazard(new Shaped(this.fight, KingHit.PATCH, this.to, new KingShape.Patch(this.head == KingHead.ICE)));
            }
        }

        @Override
        boolean touches(LivingEntity foe, Vec3 at, double up, double age) {
            return this.landed && up < TALL && KingFight.apart(at, this.to) < WIDE;
        }

        @Override
        void stop() {
            if (!this.landed) {
                this.shown.discard();
            }
        }
    }

    /** He lands on you. */
    static final class Landing extends KingHazard {
        private static final double WIDE = 6.5D;
        private static final double STAYS = 0.15D;
        private final Vec3 at;
        private final double lands;

        Landing(KingFight fight, Vec3 at, double lands) {
            super(fight, KingHit.LAND, lands + STAYS);
            this.at = at;
            this.lands = lands;
        }

        @Override
        boolean touches(LivingEntity foe, Vec3 at, double up, double age) {
            return age >= this.lands && KingFight.apart(at, this.at) < WIDE;
        }
    }

    /** KNEEL. He flies over, low. Whoever crouches is under him. */
    static final class Pass extends KingHazard {
        private static final double HALF = 16.0D;
        private static final double BEHIND = -7.0D;
        private static final double AHEAD = 13.0D;
        private static final int RISING_TICKS = 4;
        private final Vec3 way;
        private final Map<UUID, Long> crouched = new HashMap<>();

        Pass(KingFight fight, Vec3 way, double lasts) {
            super(fight, KingHit.PASS, lasts);
            this.way = way;
        }

        @Override
        void run(double age) {
            for (LivingEntity foe : this.fight.foes()) {
                if (foe.isCrouching() || foe.isVisuallyCrawling()) {
                    this.crouched.put(foe.getUUID(), this.fight.now());
                }
            }
        }

        @Override
        boolean touches(LivingEntity foe, Vec3 at, double up, double age) {
            double along = KingFight.along(at, this.fight.boss().position(), this.way);
            return along > BEHIND && along < AHEAD && Math.abs(KingFight.across(at, this.fight.boss().position(), this.way)) < HALF
                    && this.fight.now() - this.crouched.getOrDefault(foe.getUUID(), Long.MIN_VALUE / 2L) > RISING_TICKS;
        }
    }

    /** Walls of fire, and the ice that stops them. A piece of ice breaks after it has sheltered someone. */
    static final class Walls extends Shaped {
        private static final double PASSED = 13.0D;
        private static final double NEAR = 6.0D;
        private static final double CRACKS = 0.45D;
        private final double angle;
        private final double[] waves;
        private final List<Ice> ice;
        private final KingShape.Wall lane;
        private int roared;

        Walls(KingFight fight, Vec3 from, double angle, double[] waves, List<Ice> ice) {
            super(fight, KingHit.WALL, from, new KingShape.Wall(angle, waves, spots(from, ice)));
            this.angle = angle;
            this.waves = waves;
            this.ice = ice;
            this.lane = new KingShape.Wall(angle, waves, new double[0]);
        }

        static final class Ice {
            private final Vec3 at;
            private final List<KingSpikeEntity> spikes = new ArrayList<>();
            private double breaks = Double.MAX_VALUE;
            private boolean gone;

            Ice(KingFight fight, Vec3 at, Vec3 way) {
                this.at = at;
                boolean glimmer = fight.boss().isGlimmerEcho();
                for (int i = -1; i <= 1; i++) {
                    Vec3 spot = fight.ground(KingFight.spot(at, way, 0.0D, i * 2.1D));
                    KingSpikeEntity spike = KingSpikeEntity.spike(fight.level(), spot, fight.now(), 20 * 40, i == 0 ? 2.2F : 1.35F, glimmer);
                    this.spikes.add(spike);
                    fight.leave(spike);
                }
            }

            private void shatter() {
                this.gone = true;
                this.spikes.forEach(KingSpikeEntity::shatter);
            }
        }

        private static double[] spots(Vec3 from, List<Ice> ice) {
            List<Ice> left = ice.stream().filter(piece -> !piece.gone).toList();
            double[] spots = new double[left.size() * 2];
            for (int i = 0; i < left.size(); i++) {
                spots[i * 2] = left.get(i).at.x - from.x;
                spots[i * 2 + 1] = left.get(i).at.z - from.z;
            }
            return spots;
        }

        @Override
        void run(double age) {
            for (int i = 0; i < this.waves.length; i++) {
                double edge = this.lane.edge(i, age);
                if (edge < 0.0D) {
                    continue;
                }
                if (this.roared == i) {
                    this.roared++;
                    Vec3 mouth = this.fight.mouth(KingHead.FIRE);
                    this.fight.effects().burst(KingHead.FIRE, mouth, 1.6D);
                    this.fight.effects().sound(AntarchySoundEvents.KING_FIREBALL_SHOOT.get(), mouth, 6.0F, 0.5F);
                    this.fight.effects().shake(0.6F, 24);
                }
                for (Ice piece : this.ice) {
                    if (!piece.gone && piece.breaks > age + CRACKS && edge > this.lane.along(piece.at.x - this.centre.x, piece.at.z - this.centre.z) + PASSED && this.sheltered(piece)) {
                        piece.breaks = age + CRACKS;
                    }
                }
            }
            boolean broke = false;
            for (Ice piece : this.ice) {
                if (!piece.gone && age >= piece.breaks) {
                    piece.shatter();
                    broke = true;
                }
            }
            if (broke) {
                this.shape(new KingShape.Wall(this.angle, this.waves, spots(this.centre, this.ice)));
            }
        }

        private boolean sheltered(Ice piece) {
            for (LivingEntity foe : this.fight.foes()) {
                if (KingFight.apart(piece.at.add(KingFight.heading(this.angle).scale(3.0D)), foe.position()) < NEAR) {
                    return true;
                }
            }
            return false;
        }

        @Override
        void stop() {
            super.stop();
            for (Ice piece : this.ice) {
                if (!piece.gone) {
                    piece.shatter();
                }
            }
        }
    }

    /** HOLD YOUR GROUND. Moving gathers lightning on you until it strikes. */
    static final class Charge extends KingHazard {
        private static final double STARTS = 0.6D;
        private static final double FILLS = 1.25D;
        private static final double DRAINS = 1.7D;
        private static final double LEFT_OVER = 0.15D;
        private static final double STILL = 0.04D;
        private static final double CLEAR = 7.0D;
        private static final int AMBIENT_EVERY = 6;
        private static final int HUM_EVERY = 3;
        private final Map<UUID, Double> charges = new HashMap<>();
        private final Map<UUID, Vec3> wasAt = new HashMap<>();

        Charge(KingFight fight) {
            super(fight, KingHit.BOLT, KingShape.FOREVER);
        }

        @Override
        void run(double age) {
            if (age < STARTS) {
                return;
            }
            KingEffects effects = this.fight.effects();
            for (LivingEntity foe : this.fight.foes()) {
                Vec3 at = foe.position();
                Vec3 before = this.wasAt.put(foe.getUUID(), at);
                boolean moving = before != null && KingFight.apart(before, at) > STILL;
                double charge = Mth.clamp(this.charges.getOrDefault(foe.getUUID(), 0.0D) + (moving ? 1.0D / FILLS : -DRAINS) / KingFight.TICKS, 0.0D, 1.0D);
                this.charges.put(foe.getUUID(), charge);
                if (charge > 0.0D && this.fight.now() % HUM_EVERY == 0L) {
                    effects.gather(at, charge);
                    if (moving) {
                        effects.sound(SoundEvents.TRIDENT_THUNDER.value(), at, 0.3F + (float) charge * 0.5F, 1.3F + (float) charge * 0.7F);
                    }
                }
            }
            if (this.fight.now() % AMBIENT_EVERY == 0L) {
                Vec3 middle = this.fight.place().middle();
                double angle = this.fight.random().nextDouble() * Math.PI * 2.0D;
                Vec3 spot = middle.add(KingFight.heading(angle).scale(Math.sqrt(this.fight.random().nextDouble()) * KingCourt.HALF));
                if (this.fight.foes().stream().allMatch(foe -> KingFight.apart(foe.position(), spot) > CLEAR)) {
                    effects.distantBolt(this.fight.ground(spot), this.fight.random().nextInt(3) == 0, false);
                }
            }
        }

        @Override
        boolean touches(LivingEntity foe, Vec3 at, double up, double age) {
            if (this.charges.getOrDefault(foe.getUUID(), 0.0D) < 1.0D) {
                return false;
            }
            this.charges.put(foe.getUUID(), LEFT_OVER);
            this.fight.effects().bolt(this.fight.ground(at), true);
            foe.invulnerableTime = 0;
            return true;
        }

        @Override
        Vec3 from() {
            return this.fight.place().middle();
        }
    }
}
