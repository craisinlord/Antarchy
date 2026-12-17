package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity;
import com.craisinlord.antarchy.content.entity.ScorpionEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class SmallScorpions {
    public static final int SEATS = 6;
    static final double DART_HALF = 0.6D;
    private static final int EXTRA_OVER_CONFIG = 2;
    private static final int EMERGE_TICKS = 12;
    private static final int DIG_TICKS = 16;
    private static final int REST_BEFORE_CLIMB_TICKS = 24;
    private static final int CLIMB_INTERVAL_TICKS = 6;
    private static final double RUN_SPEED = 0.48D;
    private static final double CLIMB_FROM = 2.9D;
    private static final double OWNED_SEARCH = 64.0D;
    private static final double HARASS_TELL = 1.2D;
    private static final double HARASS_REST = 1.7D;
    private static final double HARASS_DISTANCE = 6.5D;
    private static final double HARASS_RANGE = 11.0D;
    private static final int REJOIN_INTERVAL_TICKS = 40;
    private static final int STING_SOUND_LEAD_TICKS = 4;

    private final EmperorFight fight;
    private final EmperorScorpionEntity boss;
    private final Set<UUID> ids = new LinkedHashSet<>();
    private final Set<UUID> reserved = new HashSet<>();
    private final List<Cue> cues = new ArrayList<>();
    private long nextClimb;
    private long nextHarass;

    SmallScorpions(EmperorFight fight) {
        this.fight = fight;
        this.boss = fight.boss();
    }

    public int limit() {
        if (this.boss.stage() >= EmperorScorpionEntity.LAST_STAGE) {
            return 0;
        }
        int configured = AntarchySettings.emperorScorpionMaxNearbyScorpions();
        return configured <= 0 ? 0 : Math.clamp(configured + EXTRA_OVER_CONFIG, 0, SEATS);
    }

    boolean owns(Entity entity) {
        return entity instanceof ScorpionEntity scorpion && scorpion.isSummonedFor(this.boss.getUUID());
    }

    List<ScorpionEntity> all() {
        List<ScorpionEntity> found = new ArrayList<>();
        for (UUID id : this.ids) {
            if (this.fight.level().getEntity(id) instanceof ScorpionEntity scorpion && scorpion.isAlive()) {
                found.add(scorpion);
            }
        }
        return found;
    }

    List<ScorpionEntity> available() {
        List<ScorpionEntity> found = this.all();
        found.removeIf(scorpion -> scorpion.stance() == SmallStance.DAZED || scorpion.scripted() && scorpion.getVehicle() != this.boss);
        found.sort((a, b) -> Boolean.compare(b.getVehicle() == this.boss, a.getVehicle() == this.boss));
        return found;
    }

    public int count() {
        return this.all().size();
    }

    private List<ScorpionEntity> owned() {
        return this.fight.level().getEntitiesOfClass(ScorpionEntity.class, this.boss.getBoundingBox().inflate(OWNED_SEARCH),
                scorpion -> scorpion.isAlive() && this.owns(scorpion));
    }

    public void gather() {
        this.owned().forEach(this::recruit);
    }

    private void recruit(ScorpionEntity scorpion) {
        this.ids.add(scorpion.getUUID());
        if (scorpion.getVehicle() == this.boss) {
            scorpion.setStance(this.boss.isAsleep() ? SmallStance.SLEEP : SmallStance.RIDE, 0);
            return;
        }
        scorpion.enlist();
        scorpion.setStance(SmallStance.WAIT, 0);
        if (this.count() > this.limit()) {
            this.dig(scorpion);
        }
    }

    private void rejoin() {
        for (ScorpionEntity scorpion : this.owned()) {
            if (scorpion.stance() == SmallStance.FREE) {
                this.recruit(scorpion);
            }
        }
    }

    public void fillSeats() {
        int limit = this.limit();
        for (int attempt = 0; attempt < limit && this.count() < limit; attempt++) {
            ScorpionEntity scorpion = this.create(this.boss.position());
            if (scorpion == null) {
                return;
            }
            this.mount(scorpion);
        }
    }

    @Nullable
    private ScorpionEntity create(Vec3 at) {
        ScorpionEntity scorpion = AntarchyObjects.SCORPION.get().create(this.fight.level(), EntitySpawnReason.MOB_SUMMONED);
        if (scorpion == null) {
            return null;
        }
        scorpion.snapTo(at.x, at.y, at.z, this.boss.getYRot(), 0.0F);
        GlimmerEchoes.markSummon(this.boss, scorpion);
        scorpion.finalizeSpawn(this.fight.level(), this.fight.level().getCurrentDifficultyAt(BlockPos.containing(at)), EntitySpawnReason.MOB_SUMMONED, null);
        scorpion.setPersistenceRequired();
        scorpion.setSummonOwner(this.boss.getUUID());
        scorpion.enlist();
        if (!this.fight.level().addFreshEntity(scorpion)) {
            scorpion.discard();
            return null;
        }
        this.ids.add(scorpion.getUUID());
        return scorpion;
    }

    @Nullable
    ScorpionEntity emerge(Vec3 at) {
        if (this.count() >= this.limit()) {
            return null;
        }
        ScorpionEntity scorpion = this.create(at.add(0.0D, -1.1D, 0.0D));
        if (scorpion == null) {
            return null;
        }
        long now = this.fight.now();
        scorpion.setStance(SmallStance.WAIT, 0);
        scorpion.followPath(MotionPath.from(now, at.add(0.0D, -1.1D, 0.0D)).to(EMERGE_TICKS, at, MotionPath.Ease.OUT).build(), now + EMERGE_TICKS);
        this.fight.effects().dig(at);
        scorpion.playSound(AntarchySoundEvents.SCORPION_AMBIENT.get(), 1.0F, 1.2F);
        return scorpion;
    }

    void sendHome(ScorpionEntity scorpion) {
        this.boss.spare();
        Vec3 away = scorpion.getVehicle() == null ? null : this.openAround(this.boss.position(), 5.0D);
        if (away == null) {
            this.dig(scorpion);
            return;
        }
        this.leap(scorpion, away, this.fight.now() + 14L, 1.6D, false);
        this.ids.remove(scorpion.getUUID());
        this.cue(scorpion, this.fight.now() + 18L, () -> this.dig(scorpion));
    }

    void dig(ScorpionEntity scorpion) {
        Vec3 from = scorpion.position();
        scorpion.stopRiding();
        scorpion.setPos(from);
        this.fresh(scorpion);
        long now = this.fight.now();
        Vec3 ground = this.fight.onFloor(from);
        this.ids.remove(scorpion.getUUID());
        scorpion.setStance(SmallStance.WAIT, 0);
        scorpion.followPath(MotionPath.from(now, from).to(6.0D, ground, MotionPath.Ease.IN).to(6.0D + DIG_TICKS, ground.add(0.0D, -1.2D, 0.0D), MotionPath.Ease.IN).build(),
                now + 100L);
        this.fight.effects().dig(ground);
        this.cue(scorpion, now + 6L + DIG_TICKS, () -> {
            this.fight.effects().dig(ground);
            scorpion.discard();
        });
    }

    private void fresh(ScorpionEntity scorpion) {
        this.cues.removeIf(cue -> cue.scorpion() == scorpion);
    }

    private void cue(ScorpionEntity scorpion, long at, Runnable action) {
        this.cues.add(new Cue(scorpion, at, action));
    }

    void mount(ScorpionEntity scorpion) {
        int seat = this.freeSeat();
        if (seat < 0) {
            return;
        }
        scorpion.stopPath();
        scorpion.setSeat(seat);
        scorpion.setStance(this.boss.isAsleep() ? SmallStance.SLEEP : SmallStance.RIDE, 0);
        scorpion.startRiding(this.boss, true, false);
    }

    private int freeSeat() {
        boolean[] taken = new boolean[SEATS];
        for (Entity passenger : this.boss.getPassengers()) {
            if (passenger instanceof ScorpionEntity scorpion) {
                taken[scorpion.seat()] = true;
            }
        }
        for (int i = 0; i < SEATS; i++) {
            if (!taken[i]) {
                return i;
            }
        }
        return -1;
    }

    boolean ready(ScorpionEntity scorpion) {
        return scorpion.isAlive() && !scorpion.isRemoved() && scorpion.getVehicle() == null && scorpion.stance() != SmallStance.DAZED;
    }

    void reserve(ScorpionEntity scorpion) {
        this.reserved.add(scorpion.getUUID());
    }

    void releaseAll() {
        this.reserved.clear();
    }

    void leap(ScorpionEntity scorpion, Vec3 landing, long land, double height, boolean tumble) {
        this.reserve(scorpion);
        this.fresh(scorpion);
        long now = this.fight.now();
        Vec3 from = scorpion.position();
        scorpion.stopRiding();
        scorpion.setPos(from);
        int length = (int) Math.max(1L, land - now);
        scorpion.setStance(tumble ? SmallStance.TUMBLE : SmallStance.WAIT, length);
        scorpion.turnTo(EmperorFight.angleTo(from, landing));
        scorpion.followPath(MotionPath.from(now, from).arc(length, landing, MotionPath.Ease.LINEAR, height).build(), now + length);
        this.cue(scorpion, land, () -> {
            scorpion.setStance(SmallStance.WAIT, 0);
            this.fight.effects().slam(landing, 0.6D);
            scorpion.playSound(AntarchySoundEvents.SCORPION_AMBIENT.get(), 0.8F, 1.3F);
        });
    }

    void scuttle(ScorpionEntity scorpion, Vec3 to, long from, long until) {
        this.reserve(scorpion);
        this.fresh(scorpion);
        scorpion.setStance(SmallStance.WAIT, 0);
        scorpion.turnTo(EmperorFight.angleTo(scorpion.position(), to));
        scorpion.followPath(MotionPath.from(from, scorpion.position()).to(Math.max(1L, until - from), to, MotionPath.Ease.SMOOTH).build(), until);
    }

    boolean dart(ScorpionEntity scorpion, double angle, double length, long strike, int run, boolean onlyIfFair, @Nullable Runnable onLand) {
        long now = this.fight.now();
        Vec3 from = this.fight.onFloor(scorpion.position());
        double reach = this.fight.run(from, angle, length);
        if (reach < 1.5D) {
            return false;
        }
        GroundMark mark = EmperorAttack.laneMark(from, angle, DART_HALF, reach, now, strike, run + 1);
        if (onlyIfFair && !this.fight.staysFair(mark)) {
            return false;
        }
        this.reserve(scorpion);
        this.fresh(scorpion);
        this.fight.strike(new EmperorStrike(mark, EmperorStrike.Kind.DART, () -> {
            if (!scorpion.isAlive()) {
                return;
            }
            this.fight.effects().venom(EmperorFight.off(from, angle, reach * 0.5D), reach * 0.25D);
            if (onLand != null) {
                onLand.run();
            }
        }).by(List.of(scorpion)));
        scorpion.turnTo(angle);
        scorpion.setStance(SmallStance.AIM, (int) (strike - now));
        scorpion.playSound(AntarchySoundEvents.SCORPION_AMBIENT.get(), 0.9F, 1.6F);
        long start = strike - 1L;
        long end = strike + run;
        scorpion.followPath(MotionPath.from(start, from).to(end - start, this.fight.onFloor(EmperorFight.off(from, angle, reach)), MotionPath.Ease.OUT).build(), end);
        this.cue(scorpion, strike - STING_SOUND_LEAD_TICKS, () -> scorpion.playSound(AntarchySoundEvents.SCORPION_ATTACK.get(), 0.9F, 1.1F));
        this.cue(scorpion, strike, () -> scorpion.setStance(SmallStance.RUN, run + 4));
        this.cue(scorpion, end + 4L, () -> scorpion.setStance(SmallStance.WAIT, 0));
        return true;
    }

    void aim(ScorpionEntity scorpion, double angle, long strike) {
        this.reserve(scorpion);
        this.fresh(scorpion);
        scorpion.turnTo(angle);
        scorpion.setStance(SmallStance.AIM, (int) (strike - this.fight.now()));
        scorpion.playSound(AntarchySoundEvents.SCORPION_AMBIENT.get(), 0.9F, 1.6F);
    }

    void cross(ScorpionEntity scorpion, Vec3 bend, Vec3 to, int ticks) {
        long now = this.fight.now();
        this.fresh(scorpion);
        scorpion.setStance(SmallStance.RUN, ticks);
        scorpion.followPath(MotionPath.from(now, scorpion.position()).to(ticks * 0.5D, bend, MotionPath.Ease.LINEAR)
                .to(ticks, to, MotionPath.Ease.LINEAR).build(), now + ticks);
        this.cue(scorpion, now + ticks, () -> scorpion.setStance(SmallStance.WAIT, 0));
    }

    void ready(ScorpionEntity scorpion, double angle) {
        this.reserve(scorpion);
        this.fresh(scorpion);
        scorpion.turnTo(angle);
        scorpion.setStance(SmallStance.READY, 0);
        this.fight.effects().venom(scorpion.position().add(0.0D, 0.9D, 0.0D), 0.2D);
        scorpion.playSound(AntarchySoundEvents.SCORPION_AMBIENT.get(), 1.2F, 1.9F);
    }

    void daze(ScorpionEntity scorpion, int ticks) {
        this.fresh(scorpion);
        scorpion.setStance(SmallStance.DAZED, ticks);
        this.cue(scorpion, this.fight.now() + ticks, () -> scorpion.setStance(SmallStance.WAIT, 0));
    }

    void tick() {
        long now = this.fight.now();
        this.ids.removeIf(id -> {
            Entity entity = this.fight.level().getEntity(id);
            return entity != null && !entity.isAlive();
        });
        for (Cue cue : List.copyOf(this.cues)) {
            if (now >= cue.at() && this.cues.remove(cue) && cue.scorpion().isAlive() && !cue.scorpion().isRemoved()) {
                cue.action().run();
            }
        }
        if (this.boss.isAsleep() || !this.boss.isAlive()) {
            return;
        }
        if (now % REJOIN_INTERVAL_TICKS == 0L) {
            this.rejoin();
        }
        this.lookAtFoes(now);
        if (this.fight.venom().any()) {
            this.harass(now);
        } else {
            this.climbBack(now);
        }
    }

    private void lookAtFoes(long now) {
        if (now % 4L != 0L) {
            return;
        }
        LivingEntity target = this.fight.smallTarget();
        if (target == null) {
            return;
        }
        for (ScorpionEntity scorpion : this.all()) {
            if (scorpion.getVehicle() == null && scorpion.stance() == SmallStance.WAIT && !scorpion.scripted()) {
                scorpion.turnTo(EmperorFight.angleTo(scorpion.position(), target.position()));
            }
        }
    }

    private boolean idle(ScorpionEntity scorpion) {
        return scorpion.stance() == SmallStance.WAIT && !scorpion.scripted() && !this.reserved.contains(scorpion.getUUID()) && scorpion.getVehicle() == null;
    }

    private void climbBack(long now) {
        if (now < this.nextClimb || !this.boss.canBeBoarded() || this.freeSeat() < 0) {
            return;
        }
        for (ScorpionEntity scorpion : this.all()) {
            if (!this.idle(scorpion) || scorpion.stanceAge() < REST_BEFORE_CLIMB_TICKS) {
                continue;
            }
            this.nextClimb = now + CLIMB_INTERVAL_TICKS;
            this.climb(scorpion, now);
            return;
        }
    }

    private void climb(ScorpionEntity scorpion, long now) {
        Vec3 from = scorpion.position();
        Vec3 boss = this.boss.position();
        double distance = from.subtract(boss).horizontalDistance();
        double angle = EmperorFight.angleTo(boss, from);
        Vec3 foot = distance <= CLIMB_FROM ? from : this.fight.onFloor(EmperorFight.off(boss, angle, CLIMB_FROM));
        int run = distance <= CLIMB_FROM ? 1 : Math.max(1, Mth.ceil((distance - CLIMB_FROM) / RUN_SPEED));
        int hop = 7;
        scorpion.turnTo(EmperorFight.angleTo(from, boss));
        scorpion.followPath(MotionPath.from(now, from).to(run, foot, MotionPath.Ease.LINEAR)
                .arc(run + hop, boss.add(0.0D, 1.6D, 0.0D), MotionPath.Ease.LINEAR, 0.9D).build(), now + run + hop);
        this.cue(scorpion, now + run + hop, () -> {
            if (this.boss.canBeBoarded() && this.freeSeat() >= 0 && this.boss.distanceToSqr(scorpion) < 25.0D) {
                this.mount(scorpion);
            } else {
                scorpion.drop(this.fight.onFloor(scorpion.position()));
            }
        });
    }

    private void harass(long now) {
        LivingEntity victim = this.fight.venom().someone();
        if (victim == null || now < this.nextHarass || this.fight.lineOut(now) || !this.reserved.isEmpty() || !this.boss.canBeBoarded()) {
            return;
        }
        for (ScorpionEntity scorpion : this.all()) {
            if (this.idle(scorpion) && scorpion.distanceTo(victim) < HARASS_RANGE) {
                double angle = EmperorFight.angleTo(scorpion.position(), victim.position());
                if (this.dart(scorpion, angle, Math.min(HARASS_RANGE, scorpion.distanceTo(victim) + 2.5D), now + this.fight.ticks(HARASS_TELL), this.fight.ticks(0.25D), true, null)) {
                    this.nextHarass = now + this.fight.ticks(HARASS_REST);
                    this.reserved.remove(scorpion.getUUID());
                    return;
                }
            }
        }
        for (ScorpionEntity scorpion : this.all()) {
            boolean riding = scorpion.getVehicle() == this.boss;
            if (!riding && !(this.idle(scorpion) && scorpion.distanceTo(victim) >= HARASS_RANGE)) {
                continue;
            }
            Vec3 spot = this.openAround(victim.position(), HARASS_DISTANCE);
            if (spot == null) {
                break;
            }
            this.leap(scorpion, spot, now + this.fight.ticks(0.9D), 3.0D, false);
            this.reserved.remove(scorpion.getUUID());
            this.nextHarass = now + this.fight.ticks(1.0D);
            return;
        }
        this.nextHarass = now + 20L;
    }

    @Nullable
    Vec3 openAround(Vec3 center, double radius) {
        for (int attempt = 0; attempt < 10; attempt++) {
            double angle = this.fight.random().nextDouble() * Math.PI * 2.0D;
            Vec3 spot = EmperorFight.off(center, angle, radius);
            if (this.fight.floor().open(spot.x, spot.z)) {
                return this.fight.onFloor(spot);
            }
        }
        return null;
    }

    void cancel() {
        this.reserved.clear();
        for (Cue cue : this.cues) {
            if (cue.scorpion().isAlive() && !this.ids.contains(cue.scorpion().getUUID())) {
                cue.scorpion().discard();
            }
        }
        this.cues.clear();
        for (ScorpionEntity scorpion : this.all()) {
            if (scorpion.getVehicle() == null) {
                scorpion.drop(this.fight.onFloor(scorpion.position()));
            }
        }
    }

    public void sleepAll() {
        for (ScorpionEntity scorpion : this.all()) {
            scorpion.setStance(SmallStance.SLEEP, 0);
        }
    }

    void wakeAll() {
        for (ScorpionEntity scorpion : this.all()) {
            if (scorpion.stance() == SmallStance.SLEEP) {
                scorpion.setStance(SmallStance.RIDE, 0);
            }
        }
    }

    void forget(ScorpionEntity scorpion) {
        this.ids.remove(scorpion.getUUID());
        this.reserved.remove(scorpion.getUUID());
    }

    public void discardAll() {
        this.cues.forEach(cue -> cue.scorpion().discard());
        this.cues.clear();
        this.all().forEach(Entity::discard);
        this.owned().forEach(Entity::discard);
        this.ids.clear();
        this.reserved.clear();
    }

    private record Cue(ScorpionEntity scorpion, long at, Runnable action) {
    }
}
