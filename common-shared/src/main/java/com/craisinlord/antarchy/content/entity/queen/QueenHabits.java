package com.craisinlord.antarchy.content.entity.queen;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

final class QueenHabits {
    private static final int KEPT = 60;
    private static final int HABIT_TICKS = 40;
    private static final int PACE_TICKS = 5;
    private static final int DODGE_TICKS = 10;
    private static final double MOVING = 0.05D;
    private static final double DODGE_STEP = 1.0D;
    private static final double HUG_RANGE = 8.0D;
    private static final int HUG_TICKS = 60;
    private static final double STRAFING = 0.6D;
    private static final double BACKING = 0.5D;
    private static final double MOST_LEAD = 4.0D;
    private static final double STROLL = 5.0D / QueenFight.TICKS;
    private static final double NEAR_STRIKE = 6.0D;

    private final QueenFight fight;
    private final Map<UUID, Trail> trails = new HashMap<>();

    QueenHabits(QueenFight fight) {
        this.fight = fight;
    }

    void tick() {
        Vec3 her = this.fight.boss().position();
        Set<UUID> seen = new HashSet<>();
        for (LivingEntity foe : this.fight.foes()) {
            if (!(foe instanceof Player)) {
                continue;
            }
            seen.add(foe.getUUID());
            Trail trail = this.trails.computeIfAbsent(foe.getUUID(), id -> new Trail());
            trail.add(foe.position(), her);
            if (foe.position().subtract(her).horizontalDistance() < HUG_RANGE) {
                trail.close++;
            } else {
                trail.close = 0;
            }
        }
        this.trails.keySet().retainAll(seen);
    }

    void reset() {
        this.trails.clear();
    }

    double strafe(LivingEntity foe) {
        Trail trail = this.trails.get(foe.getUUID());
        return trail == null ? 0.0D : trail.sideways(HABIT_TICKS, true);
    }

    boolean strafing(LivingEntity foe) {
        return Math.abs(this.strafe(foe)) > STRAFING;
    }

    boolean backing(LivingEntity foe) {
        Trail trail = this.trails.get(foe.getUUID());
        return trail != null && trail.away(HABIT_TICKS) > BACKING;
    }

    boolean hugging(LivingEntity foe) {
        Trail trail = this.trails.get(foe.getUUID());
        return trail != null && trail.close >= HUG_TICKS;
    }

    int lastDodge(LivingEntity foe) {
        if (!this.fight.chooser().reading()) {
            return 0;
        }
        Trail trail = this.trails.get(foe.getUUID());
        return trail == null ? 0 : trail.dodge;
    }

    Vec3 ahead(LivingEntity foe, int ticks, boolean readsSprint) {
        Trail trail = this.trails.get(foe.getUUID());
        if (trail == null) {
            return Vec3.ZERO;
        }
        Vec3 pace = trail.velocity(PACE_TICKS);
        if (pace.length() > STROLL && !(readsSprint && this.fight.chooser().reading() && this.strafing(foe))) {
            return Vec3.ZERO;
        }
        Vec3 lead = pace.scale(ticks);
        return lead.length() > MOST_LEAD ? lead.normalize().scale(MOST_LEAD) : lead;
    }

    Vec3 lead(LivingEntity foe, int ticks) {
        return this.lead(foe, ticks, this.fight.chooser().reading());
    }

    Vec3 lead(LivingEntity foe, int ticks, boolean allowed) {
        Trail trail = this.trails.get(foe.getUUID());
        if (trail == null || !allowed || !this.strafing(foe)) {
            return Vec3.ZERO;
        }
        Vec3 lead = trail.velocity(PACE_TICKS).scale(ticks);
        return lead.length() > MOST_LEAD ? lead.normalize().scale(MOST_LEAD) : lead;
    }

    void landed(QueenStrike strike) {
        Vec3 center = new Vec3(strike.mark.x(), strike.mark.y(), strike.mark.z());
        double near = strike.mark.reach() + NEAR_STRIKE;
        for (LivingEntity foe : this.fight.foes()) {
            Trail trail = this.trails.get(foe.getUUID());
            if (trail == null || strike.struck(foe.getUUID()) || foe.position().subtract(center).horizontalDistance() > near) {
                continue;
            }
            int side = trail.dodgeSide();
            if (side != 0) {
                trail.dodge = side;
            }
        }
    }

    static Vec3 across(Vec3 her, Vec3 at) {
        Vec3 toward = QueenFight.flat(her, at);
        return new Vec3(-toward.z, 0.0D, toward.x);
    }

    private static final class Trail {
        private final Vec3[] spots = new Vec3[KEPT];
        private final Vec3[] hers = new Vec3[KEPT];
        private int count;
        private int close;
        private int dodge;

        void add(Vec3 spot, Vec3 her) {
            this.spots[this.count % KEPT] = spot;
            this.hers[this.count % KEPT] = her;
            this.count++;
        }

        private int known(int ticks) {
            return Math.min(ticks, Math.min(this.count, KEPT) - 1);
        }

        private Vec3 spot(int ago) {
            return this.spots[(this.count - 1 - ago) % KEPT];
        }

        private Vec3 her(int ago) {
            return this.hers[(this.count - 1 - ago) % KEPT];
        }

        Vec3 velocity(int ticks) {
            int span = this.known(ticks);
            if (span <= 0) {
                return Vec3.ZERO;
            }
            Vec3 moved = this.spot(0).subtract(this.spot(span));
            return new Vec3(moved.x, 0.0D, moved.z).scale(1.0D / span);
        }

        double sideways(int ticks, boolean share) {
            int span = this.known(ticks);
            double side = 0.0D;
            double total = 0.0D;
            for (int ago = 0; ago < span; ago++) {
                Vec3 step = this.spot(ago).subtract(this.spot(ago + 1));
                step = new Vec3(step.x, 0.0D, step.z);
                side += step.dot(across(this.her(ago), this.spot(ago)));
                total += step.length();
            }
            if (!share) {
                return side;
            }
            return total < MOVING * Math.max(1, span) ? 0.0D : side / total;
        }

        double away(int ticks) {
            int span = this.known(ticks);
            double out = 0.0D;
            double total = 0.0D;
            for (int ago = 0; ago < span; ago++) {
                Vec3 step = this.spot(ago).subtract(this.spot(ago + 1));
                step = new Vec3(step.x, 0.0D, step.z);
                out += step.dot(QueenFight.flat(this.her(ago), this.spot(ago)));
                total += step.length();
            }
            return total < MOVING * Math.max(1, span) ? 0.0D : out / total;
        }

        int dodgeSide() {
            double side = this.sideways(DODGE_TICKS, false);
            return Math.abs(side) < DODGE_STEP ? 0 : side > 0.0D ? 1 : -1;
        }
    }
}
