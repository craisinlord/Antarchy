package com.craisinlord.antarchy.content.entity.toreterror;

import com.craisinlord.antarchy.content.boss.BossFightCore;
import com.craisinlord.antarchy.content.boss.BossGeometry;
import com.craisinlord.antarchy.content.damage.AntarchyDamageSources;
import com.craisinlord.antarchy.content.entity.BomberEntity;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.antarchy.content.entity.ToreterrorEntity;
import com.craisinlord.antarchy.content.entity.WaterBombEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.FightFloor;
import com.craisinlord.anthology.boss.ground.GroundMark;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.turtle.Turtle;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class ToreterrorFight {
    private static final double FOE_RANGE = 48.0D;
    private static final int REACTION_TICKS = 8;
    private static final double TELEPORT_STEP = 1.6D;
    private static final double PACE_BLEND = 0.35D;
    private static final double LONGEST_LEAD = 6.0D;
    private static final double LANE_PUSH_FORWARD = 1.0D;
    private static final int FLOOR_STALE_TICKS = 60;
    private static final double FLOOR_DRIFT_SQR = 16.0D;

    private final ToreterrorEntity boss;
    private final ServerLevel level;
    private final ToreterrorEffects effects;
    private final ToreterrorChooser chooser;
    private final ToreterrorReactions reactions;
    private final ToreterrorDefeat defeat;
    private final BomberPack bombers;
    private final Map<UUID, Pace> paces = new HashMap<>();
    private final BossFightCore core = new BossFightCore();
    private final List<ToreterrorStrike> strikes = new ArrayList<>();
    private final List<Entity> props = new ArrayList<>();

    @Nullable
    private ToreterrorAttack attack;
    @Nullable
    private FightFloor floor;
    @Nullable
    private Vec3 scannedFrom;
    private long scannedAt;

    public ToreterrorFight(ToreterrorEntity boss, ServerLevel level) {
        this.boss = boss;
        this.level = level;
        this.effects = new ToreterrorEffects(boss);
        this.chooser = new ToreterrorChooser(this);
        this.reactions = new ToreterrorReactions(this);
        this.defeat = new ToreterrorDefeat(boss, this.effects);
        this.bombers = new BomberPack(this);
    }

    public ToreterrorChooser chooser() {
        return this.chooser;
    }

    public ToreterrorReactions reactions() {
        return this.reactions;
    }

    public boolean busy() {
        return this.attack != null;
    }

    ToreterrorEntity boss() {
        return this.boss;
    }

    ToreterrorEffects effects() {
        return this.effects;
    }

    RandomSource random() {
        return this.boss.getRandom();
    }

    long now() {
        return this.level.getGameTime();
    }

    FightFloor floor() {
        if (this.floor == null) {
            this.scannedFrom = this.boss.position();
            this.scannedAt = this.now();
            this.floor = FightFloor.scan(this.level, this.scannedFrom);
        }
        return this.floor;
    }

    void lookAgain() {
        this.floor = null;
    }

    void lookAgainIfStale() {
        if (this.floor == null || this.scannedFrom == null || this.now() - this.scannedAt > FLOOR_STALE_TICKS
                || this.boss.position().distanceToSqr(this.scannedFrom) > FLOOR_DRIFT_SQR) {
            this.lookAgain();
        }
    }

    public void tick() {
        long now = this.now();
        if (this.core.skipped(now) && this.active()) {
            this.cancel();
        }
        this.watchFoes();
        this.core.runCues(now);
        this.runStrikes(now);
        boolean jammed = this.bombers.tick(this.attack);
        ToreterrorAttack reaction = this.boss.isAsleep() || jammed ? null : this.reactions.tick(this.attack);
        if (jammed) {
            this.interrupt();
            this.start(new JamAttack(this));
        } else if (reaction != null) {
            this.start(reaction);
        } else if (this.attack != null) {
            if (this.attack.advance(now)) {
                this.finish();
            }
        } else if (!this.boss.isAsleep()) {
            ToreterrorAttack next = this.chooser.tick();
            if (next != null) {
                this.start(next);
            }
        }
        this.props.removeIf(Entity::isRemoved);
        this.core.expireDrawings(now);
        this.sendMarks();
    }

    private boolean active() {
        return this.attack != null || !this.strikes.isEmpty() || this.core.hasCues() || !this.props.isEmpty();
    }

    public void wake() {
        this.lookAgain();
        this.start(new WakeSequence(this));
    }

    public void tickDefeat(int tick) {
        this.defeat.tick(tick);
    }

    private void start(ToreterrorAttack next) {
        this.boss.getNavigation().stop();
        this.attack = next;
        next.begin(this.now());
        if (next.advance(this.now())) {
            this.finish();
        }
    }

    private void finish() {
        this.attack = null;
        this.boss.endAction();
        this.chooser.rest();
    }

    public void cancel() {
        this.interrupt();
        this.bombers.clear();
        this.paces.clear();
        this.boss.endAction();
        this.sendMarks();
    }

    private void interrupt() {
        this.attack = null;
        this.strikes.clear();
        this.core.clearCues();
        this.core.clearDrawings();
        this.props.forEach(Entity::discard);
        this.props.clear();
    }

    BomberPack bombers() {
        return this.bombers;
    }

    private void watchFoes() {
        for (LivingEntity foe : this.foes()) {
            Vec3 at = foe.position();
            Pace last = this.paces.get(foe.getUUID());
            Vec3 moved = last == null ? Vec3.ZERO : at.subtract(last.at()).multiply(1.0D, 0.0D, 1.0D);
            Vec3 pace = last == null || moved.length() > TELEPORT_STEP ? Vec3.ZERO : last.pace().lerp(moved, PACE_BLEND);
            this.paces.put(foe.getUUID(), new Pace(at, pace));
        }
    }

    Vec3 leadSpot(LivingEntity foe, int ticks) {
        Vec3 at = foe.position();
        Pace pace = this.paces.get(foe.getUUID());
        if (pace == null) {
            return at;
        }
        Vec3 ahead = pace.pace().scale(ticks);
        double length = ahead.length();
        if (length > LONGEST_LEAD) {
            ahead = ahead.scale(LONGEST_LEAD / length);
        }
        for (double part = 1.0D; part > 0.2D; part -= 0.25D) {
            Vec3 spot = at.add(ahead.scale(part));
            if (this.floor().open(spot.x, spot.z)) {
                return spot;
            }
        }
        return at;
    }

    private void runStrikes(long now) {
        for (ToreterrorStrike strike : List.copyOf(this.strikes)) {
            strike.land(now);
            if (strike.mark.live(now)) {
                for (LivingEntity victim : this.level.getEntitiesOfClass(LivingEntity.class, strike.area(), this::canHit)) {
                    if (strike.touches(victim, this.floor(), now)) {
                        strike.remember(victim);
                        this.hit(strike, victim);
                    }
                }
            }
            if (strike.mark.expired(now) && this.strikes.remove(strike)) {
                this.core.marksChanged();
            }
        }
    }

    private void hit(ToreterrorStrike strike, LivingEntity victim) {
        DamageSource source = switch (strike.source) {
            case SHELL -> AntarchyDamageSources.toreterrorSpin(this.level, this.boss);
            case SLAM -> AntarchyDamageSources.toreterrorJump(this.level, this.boss);
            case WATER -> AntarchyDamageSources.waterSoaked(this.level, this.boss, this.boss);
        };
        boolean heavy = strike.source == ToreterrorStrike.Source.SHELL || strike.source == ToreterrorStrike.Source.SLAM;
        if (!ToreterrorDamage.deal(this.level, victim, source, strike.damage * this.boss.glimmerEchoDamageMultiplier(), heavy)) {
            return;
        }
        if (strike.source == ToreterrorStrike.Source.WATER) {
            victim.clearFire();
        }
        Vec3 away = BossGeometry.awayFrom(strike.mark, victim, LANE_PUSH_FORWARD);
        victim.push(away.x * strike.knockback, 0.35D, away.z * strike.knockback);
        EntityMotionSync.mark(victim);
    }

    private boolean canHit(LivingEntity entity) {
        return this.boss.canTargetEntity(entity) && !(entity instanceof Turtle) && !(entity instanceof BomberEntity);
    }

    void strike(ToreterrorStrike strike) {
        this.strikes.add(strike);
        this.core.marksChanged();
    }

    void draw(GroundMark mark) {
        this.core.draw(mark);
    }

    void erase(GroundMark mark) {
        this.core.erase(mark);
    }

    void cue(long at, Runnable action) {
        this.core.cue(at, action);
    }

    List<GroundMark> marks() {
        List<GroundMark> marks = new ArrayList<>();
        for (ToreterrorStrike strike : this.strikes) {
            marks.add(strike.mark);
        }
        return marks;
    }

    private void sendMarks() {
        if (!this.core.takeMarksChanged()) {
            return;
        }
        List<GroundMark> marks = this.marks();
        marks.addAll(this.core.drawings());
        this.boss.showMarks(marks);
    }

    boolean staysFair(GroundMark... added) {
        double reach = 0.0D;
        for (GroundMark mark : added) {
            reach = Math.max(reach, mark.reach());
        }
        return BossFightCore.staysFair(this.level, this::floor, this.boss::canTargetEntity, this.marks(), added, reach, true, this.now(), REACTION_TICKS);
    }

    WaterBombEntity bomb(MotionPath path, float scale) {
        WaterBombEntity bomb = WaterBombEntity.scripted(this.level, this.boss, path, scale);
        GlimmerEchoes.markSummon(this.boss, bomb);
        this.addProp(bomb);
        return bomb;
    }

    void addProp(Entity entity) {
        this.props.add(entity);
        this.level.addFreshEntity(entity);
    }

    ServerLevel level() {
        return this.level;
    }

    List<LivingEntity> foes() {
        return BossFightCore.foes(this.level, this.boss.groundSpot(), FOE_RANGE, this.boss::canTargetEntity, this.boss.getTarget());
    }

    @Nullable
    LivingEntity aim() {
        List<LivingEntity> foes = this.foes();
        if (foes.isEmpty()) {
            return null;
        }
        LivingEntity target = this.boss.getTarget();
        if (target != null && foes.contains(target) && this.random().nextBoolean()) {
            return target;
        }
        return foes.get(this.random().nextInt(foes.size()));
    }

    Vec3 aimSpot() {
        LivingEntity foe = this.aim();
        return foe != null ? foe.position() : this.boss.groundSpot().add(this.boss.facing().scale(8.0D));
    }

    Vec3 lookSpot() {
        LivingEntity target = this.boss.getTarget();
        if (this.boss.canTargetEntity(target)) {
            return target.position();
        }
        Player nearest = this.level.getNearestPlayer(this.boss.getX(), this.boss.getY(), this.boss.getZ(), FOE_RANGE,
                entity -> entity instanceof LivingEntity living && this.boss.canTargetEntity(living));
        return nearest != null ? nearest.position() : this.boss.groundSpot().add(this.boss.facing().scale(8.0D));
    }

    static double angleTo(Vec3 from, Vec3 to) {
        return BossGeometry.angleTo(from, to);
    }

    static Vec3 direction(double angle) {
        return BossGeometry.direction(angle);
    }

    private record Pace(Vec3 at, Vec3 pace) {
    }
}
