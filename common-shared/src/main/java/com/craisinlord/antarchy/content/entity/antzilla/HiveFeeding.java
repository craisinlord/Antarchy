package com.craisinlord.antarchy.content.entity.antzilla;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class HiveFeeding {
    static final float BLOCK_SHARE = 0.03F;
    static final float LUMP_SHARE = 0.06F;
    private static final float FEAST_SHARE = 0.37F;
    private static final float MOST_KNOCKED = 0.24F;
    private static final int FIRST_TICKS = 15 * 20;
    private static final int EVERY_TICKS = 30 * 20;
    private static final int EVERY_SPREAD = 60;
    private static final int AFTER_SHOWER_TICKS = 10 * 20;
    private static final int AFTER_FEAST_TICKS = 20 * 20;
    private static final int PLAYERS_FOR_TWO = 3;
    private static final int BEETLE_EVERY = 3;
    private static final int FEAST_TEAMS = 6;
    private static final int MOST_FEAST_TEAMS = 10;
    private static final int FEAST_FIRST_TICKS = 10;
    private static final int FEAST_GAP_TICKS = 26;
    private static final int FEAST_LONGEST_TICKS = 24 * 20;
    private static final int LAST_TEAMS = 8;
    private static final double DIGS_AT = 30.0D;
    private static final double LAST_DIGS_AT = 24.0D;
    private static final double SHORTEST_WALK = 14.0D;
    private static final int DIG_TRIES = 8;
    private static final double BAIT_CLOSEST = 10.0D;
    private static final double BAIT_FARTHEST = 42.0D;
    private static final double BAIT_SPARE = 3.0D;
    private static final int BAIT_SEEN_TICKS = 20;
    private static final int LUMP_SEEN_TICKS = 40;

    private final AntzillaFight fight;
    private final AntzillaEntity boss;
    private final List<HiveOfferingEntity> food = new ArrayList<>();
    private long next;
    private int lateTurns;
    private boolean beetleDue;
    private int charged;
    private int kept;
    private boolean feasted;
    private boolean savours;
    private float knocked;
    private int feastTicks = -1;
    private int feastSent;
    private int feastWanted;
    private int feastEaten;
    private boolean pouring;

    HiveFeeding(AntzillaFight fight) {
        this.fight = fight;
        this.boss = fight.boss();
    }

    void tick() {
        this.food.removeIf(Entity::isRemoved);
        if (!this.boss.awake() || this.fight.players().isEmpty()) {
            return;
        }
        long now = this.fight.now();
        if (this.feasting()) {
            this.tickFeast(now);
            return;
        }
        if (this.boss.stage() == AntzillaEntity.METEORS) {
            this.next = now + AFTER_SHOWER_TICKS;
            return;
        }
        if (this.next == 0L) {
            this.next = now + FIRST_TICKS;
        }
        if (now < this.next || !this.calm() || this.feastDue()) {
            return;
        }
        this.next = now + EVERY_TICKS + this.fight.random().nextInt(EVERY_SPREAD);
        if (this.boss.stage() == AntzillaEntity.CLOSE_QUARTERS && this.boss.watchedHive() != null && this.lateTurns++ % BEETLE_EVERY == 1) {
            this.beetleDue = true;
            return;
        }
        int teams = this.fight.players().size() >= PLAYERS_FOR_TWO ? 2 : 1;
        double angle = this.fight.random().nextDouble() * Math.PI * 2.0D;
        for (int i = 0; i < teams; i++) {
            this.send(HiveOfferingEntity.Meal.TEAM, angle + Math.PI * i);
        }
    }

    private boolean calm() {
        return switch (this.boss.action()) {
            case BURIED, EMERGE, SCREAM, SCREAM_BREAK, LASER, LASER_SLOW, MISFIRE, PULSE -> false;
            default -> true;
        };
    }

    private void send(HiveOfferingEntity.Meal meal, double angle) {
        AntzillaHiveEntity hive = this.boss.watchedHive();
        if (hive != null && meal != HiveOfferingEntity.Meal.LAST) {
            int ramps = HiveShape.MOUTHS / 2;
            int ramp = Math.floorMod((int) Math.floor(angle / (Math.PI * 2.0D) * ramps), ramps);
            this.add(HiveOfferingEntity.carry(this.fight.level(), hive, this.boss, meal, HiveShape.mouthAngle(ramp * 2)));
            return;
        }
        this.add(HiveOfferingEntity.digUp(this.fight.level(), this.boss, meal,
                this.digSpot(angle, meal == HiveOfferingEntity.Meal.LAST ? LAST_DIGS_AT : DIGS_AT)));
    }

    private Vec3 digSpot(double angle, double distance) {
        Vec3 here = this.fight.onFloor(this.boss.position());
        Vec3 best = here;
        double longest = -1.0D;
        for (int i = 0; i < DIG_TRIES; i++) {
            double turned = angle + (i % 2 == 0 ? 1.0D : -1.0D) * ((i + 1) / 2) * Math.PI * 2.0D / DIG_TRIES;
            Vec3 spot = this.fight.advance(here, turned, distance);
            double walk = spot.subtract(here).horizontalDistance();
            if (walk >= SHORTEST_WALK) {
                return spot;
            }
            if (walk > longest) {
                longest = walk;
                best = spot;
            }
        }
        for (int i = 0; i < DIG_TRIES; i++) {
            Vec3 spot = this.fight.ground().hillside(AntzillaFight.off(here, angle + i * Math.PI * 2.0D / DIG_TRIES, SHORTEST_WALK));
            if (spot != null) {
                return spot;
            }
        }
        return best;
    }

    private void add(HiveOfferingEntity offering) {
        this.track(offering);
        this.fight.level().addFreshEntity(offering);
    }

    void track(HiveOfferingEntity offering) {
        this.food.add(offering);
    }

    boolean wants(HiveOfferingEntity.Meal meal) {
        return switch (meal) {
            case TEAM -> this.boss.awake() && this.boss.stage() != AntzillaEntity.METEORS;
            case FEAST -> this.feasting() && this.boss.awake();
            case LAST -> this.pouring;
            default -> false;
        };
    }

    void eaten(HiveOfferingEntity offering) {
        this.boss.fedByHive();
        AntzillaHiveEntity hive = this.boss.watchedHive();
        if (hive != null) {
            hive.cheers();
        }
        if (offering.meal() == HiveOfferingEntity.Meal.FEAST && offering.carrying()) {
            this.feastEaten++;
        } else if (offering.meal() != HiveOfferingEntity.Meal.LAST) {
            this.charge(offering.lump() ? 2 : 1);
        }
    }

    private void charge(int parts) {
        List<AntzillaCharge> open = new ArrayList<>();
        for (AntzillaCharge charge : AntzillaCharge.values()) {
            if (!charge.in(this.charged) && (charge == AntzillaCharge.CLAWS || this.boss.stage() == AntzillaEntity.CLOSE_QUARTERS)) {
                open.add(charge);
            }
        }
        for (int i = 0; i < parts && !open.isEmpty(); i++) {
            this.charged |= open.remove(this.fight.random().nextInt(open.size())).bit();
        }
        this.boss.showCharges(this.charged);
    }

    boolean charged(AntzillaCharge charge) {
        return charge.in(this.charged);
    }

    boolean keeps(AntzillaCharge charge) {
        return charge.in(this.kept);
    }

    void spend(AntzillaCharge charge) {
        this.charged = this.charged & ~charge.bit() | this.kept;
        this.boss.showCharges(this.charged);
    }

    boolean feasting() {
        return this.feastTicks >= 0;
    }

    boolean feastDue() {
        return !this.feasted && !this.feasting() && !this.fight.players().isEmpty() && this.boss.awake() && this.boss.stage() == AntzillaEntity.CLOSE_QUARTERS
                && this.boss.getHealth() <= this.boss.getMaxHealth() * FEAST_SHARE;
    }

    void startFeast() {
        this.feastTicks = 0;
        this.feastSent = 0;
        this.feastEaten = 0;
        this.feastWanted = Math.min(MOST_FEAST_TEAMS, FEAST_TEAMS + Math.max(0, this.fight.players().size() - 1));
        this.beetleDue = false;
    }

    private void tickFeast(long now) {
        this.feastTicks++;
        if (this.feastSent < this.feastWanted && this.feastTicks >= FEAST_FIRST_TICKS + this.feastSent * FEAST_GAP_TICKS) {
            int place = this.feastSent % 2 == 0 ? this.feastSent / 2 : this.feastWanted - 1 - this.feastSent / 2;
            this.send(HiveOfferingEntity.Meal.FEAST, this.boss.facingAngle() + Math.PI * 2.0D * (place + 0.5D) / this.feastWanted);
            this.feastSent++;
        }
        boolean coming = this.feastSent < this.feastWanted
                || this.food.stream().anyMatch(food -> food.carrying() && food.meal() == HiveOfferingEntity.Meal.FEAST);
        if (coming && this.feastTicks < FEAST_LONGEST_TICKS) {
            return;
        }
        this.feastTicks = -1;
        this.feasted = true;
        this.next = now + AFTER_FEAST_TICKS;
        if (this.feastEaten > 0) {
            this.kept = AntzillaCharge.CLAWS.bit();
            this.kept |= this.feastEaten * 3 > this.feastWanted ? AntzillaCharge.FEET.bit() : 0;
            this.kept |= this.feastEaten * 3 > this.feastWanted * 2 ? AntzillaCharge.JAWS.bit() : 0;
            this.charged |= this.kept;
            this.boss.showCharges(this.charged);
            this.savours = true;
        }
    }

    int pulses() {
        return this.feasted ? Integer.bitCount(this.kept) : 0;
    }

    boolean takeSavour() {
        boolean was = this.savours;
        this.savours = false;
        return was;
    }

    void pour() {
        this.pouring = true;
        this.feastTicks = -1;
        this.beetleDue = false;
        for (int i = 0; i < LAST_TEAMS; i++) {
            this.send(HiveOfferingEntity.Meal.LAST, this.boss.facingAngle() + Math.PI * 2.0D * (i + 0.5D) / LAST_TEAMS);
        }
        this.charged = AntzillaCharge.CLAWS.bit() | AntzillaCharge.FEET.bit();
        this.boss.showCharges(this.charged | this.kept);
    }

    void pourOver() {
        this.pouring = false;
    }

    boolean takeBeetle() {
        boolean was = this.beetleDue;
        this.beetleDue = false;
        return was && this.boss.watchedHive() != null && this.lump() == null;
    }

    @Nullable
    HiveOfferingEntity throwLump() {
        AntzillaHiveEntity hive = this.boss.watchedHive();
        Player near = this.aimed();
        if (hive == null || near == null) {
            return null;
        }
        double toward = AntzillaFight.angleTo(near.position(), this.boss.position()) + (this.fight.random().nextBoolean() ? 0.8D : -0.8D);
        int ledge = hive.callBeetle(toward);
        if (ledge < 0) {
            return null;
        }
        HiveOfferingEntity lump = HiveOfferingEntity.heave(this.fight.level(), hive, this.boss, HiveShape.ledgeAngle(ledge));
        this.add(lump);
        return lump;
    }

    @Nullable
    private Player aimed() {
        List<Player> players = this.fight.players();
        return players.isEmpty() ? null : players.get(this.fight.random().nextInt(players.size()));
    }

    @Nullable
    Vec3 lumpTarget() {
        Player near = this.aimed();
        if (near == null) {
            return null;
        }
        Vec3 home = this.boss.home();
        Vec3 out = near.position().subtract(home).multiply(1.0D, 0.0D, 1.0D);
        double most = this.boss.courtRadius() - HiveOfferingEntity.LUMP_RADIUS;
        return this.fight.onCourtFloor(out.length() > most ? home.add(out.normalize().scale(most)) : near.position());
    }

    @Nullable
    private HiveOfferingEntity lump() {
        for (HiveOfferingEntity offering : this.food) {
            if (offering.lump() && !offering.isRemoved()) {
                return offering;
            }
        }
        return null;
    }

    @Nullable
    HiveOfferingEntity lumpToFetch() {
        HiveOfferingEntity lump = this.lump();
        return lump != null && lump.lyingFor(LUMP_SEEN_TICKS) && !lump.givenUp() ? lump : null;
    }

    @Nullable
    HiveOfferingEntity bait() {
        Vec3 here = this.fight.onFloor(this.boss.position());
        HiveOfferingEntity nearest = null;
        double closest = BAIT_FARTHEST;
        for (HiveOfferingEntity offering : this.food) {
            if (offering.lump() || !offering.lyingFor(BAIT_SEEN_TICKS)) {
                continue;
            }
            double distance = offering.position().subtract(here).horizontalDistance();
            if (distance < BAIT_CLOSEST || distance >= closest) {
                continue;
            }
            double angle = AntzillaFight.angleTo(here, offering.position());
            if (this.fight.ground().reach(here, angle, distance, this.boss.home(), this.boss.courtRadius()) >= distance - BAIT_SPARE) {
                closest = distance;
                nearest = offering;
            }
        }
        return nearest;
    }

    void swallowNear(Vec3 at, double radius) {
        for (HiveOfferingEntity offering : List.copyOf(this.food)) {
            if (offering.lyingFor(0) && offering.position().subtract(at).horizontalDistance() < radius) {
                offering.swallowed();
            }
        }
    }

    void knockOff(float share) {
        if (this.boss.stage() == AntzillaEntity.METEORS) {
            this.knocked = Math.min(MOST_KNOCKED, this.knocked + share);
        }
    }

    float knocked() {
        return this.knocked;
    }

    int kept() {
        return this.kept;
    }

    boolean feasted() {
        return this.feasted;
    }

    void load(int kept, boolean feasted, float knocked) {
        this.kept = kept;
        this.charged = kept;
        this.feasted = feasted;
        this.knocked = knocked;
        this.boss.showCharges(kept);
    }
}
