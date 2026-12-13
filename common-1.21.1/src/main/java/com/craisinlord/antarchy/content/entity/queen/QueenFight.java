package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.BossArmor;
import com.craisinlord.anthology.boss.ground.EscapePlanner;
import com.craisinlord.anthology.boss.ground.FightFloor;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.antarchy.content.entity.ManticoreEntity;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class QueenFight {
    public static final double TICKS = 20.0D;
    static final int REACTION_TICKS = 10;
    static final int WARNING_GAP_TICKS = 8;
    private static final double[] SPEEDS = {1.1D, 1.18D, 1.28D};
    private static final double SLOWED_PACE = 0.45D;
    private static final int SKIPPED_TICKS_LIMIT = 10;
    private static final double FOE_RANGE = 64.0D;
    private static final double RESCAN_DISTANCE = 18.0D;
    private static final double FLOOR_LEAD = 16.0D;
    private static final double FLOOR_DRIFT = 24.0D;
    private static final int FLOOR_RESCAN_COOLDOWN_TICKS = 40;
    private static final int MANTICORE_COUNT_TICKS = 20;
    private static final int LEFTOVER_PRUNE_TICKS = 20;
    private static final float HIT_SCALE = 1.4F;

    private final QueenEntity boss;
    private final ServerLevel level;
    private final QueenEffects effects;
    private final QueenChooser chooser;
    private final QueenStride stride;
    private final QueenHabits habits;
    private final QueenDefeat defeat;
    private final List<QueenAttack> running = new ArrayList<>();
    private final List<QueenStrike> strikes = new ArrayList<>();
    private final List<Leftover> leftovers = new ArrayList<>();
    private final List<QueenTearEntity> ring = new ArrayList<>();
    private final List<WayBack> wayBacks = new ArrayList<>();
    private final List<Timed> timed = new ArrayList<>();
    @Nullable
    private FightFloor floor;
    @Nullable
    private Vec3 scanned;
    private long scannedAt = Long.MIN_VALUE / 2;
    private int manticores;
    private long manticoresCountedAt = Long.MIN_VALUE / 2;
    private long lastTick;
    private long lastWarning = Long.MIN_VALUE / 2;
    private long slowedUntil;
    @Nullable
    private FrozenMoment frozen;
    private boolean marksChanged;

    public QueenFight(QueenEntity boss, ServerLevel level) {
        this.boss = boss;
        this.level = level;
        this.effects = new QueenEffects(this);
        this.chooser = new QueenChooser(this);
        this.stride = new QueenStride(this);
        this.habits = new QueenHabits(this);
        this.defeat = new QueenDefeat(this);
    }

    public QueenChooser chooser() {
        return this.chooser;
    }

    public QueenDefeat defeat() {
        return this.defeat;
    }

    QueenEntity boss() {
        return this.boss;
    }

    QueenEffects effects() {
        return this.effects;
    }

    QueenStride stride() {
        return this.stride;
    }

    QueenHabits habits() {
        return this.habits;
    }

    ServerLevel level() {
        return this.level;
    }

    RandomSource random() {
        return this.boss.getRandom();
    }

    long now() {
        return this.level.getGameTime();
    }

    public double speed() {
        double base = SPEEDS[Mth.clamp(this.boss.stage(), 1, SPEEDS.length) - 1];
        return this.slowed() ? base * SLOWED_PACE : base;
    }

    boolean slowed() {
        return this.now() < this.slowedUntil;
    }

    void slow(int ticks) {
        this.slowedUntil = Math.max(this.slowedUntil, this.now() + ticks);
    }

    double up() {
        return this.boss.upsideDown() ? -1.0D : 1.0D;
    }

    FightFloor floor() {
        Vec3 bossAt = this.boss.position();
        Vec3 center = bossAt;
        LivingEntity target = this.target();
        if (target != null) {
            Vec3 lead = new Vec3(target.getX() - bossAt.x, 0.0D, target.getZ() - bossAt.z).scale(0.5D);
            if (lead.horizontalDistance() > FLOOR_LEAD) {
                lead = lead.normalize().scale(FLOOR_LEAD);
            }
            center = bossAt.add(lead);
        }
        long now = this.now();
        boolean rescan = this.floor == null || this.scanned == null || this.floor.upsideDown() != this.boss.upsideDown()
                || this.scanned.subtract(bossAt).horizontalDistance() > FLOOR_DRIFT
                || this.scanned.subtract(center).horizontalDistance() > RESCAN_DISTANCE && now - this.scannedAt >= FLOOR_RESCAN_COOLDOWN_TICKS;
        if (rescan) {
            this.scanned = center;
            this.scannedAt = now;
            this.floor = FightFloor.scan(this.level, this.boss.footing(center), this.boss.upsideDown());
        }
        return this.floor;
    }

    int manticores() {
        long now = this.now();
        if (now - this.manticoresCountedAt >= MANTICORE_COUNT_TICKS) {
            this.manticores = ManticoreEntity.countSummonedBy(this.level, this.boss.getUUID());
            this.manticoresCountedAt = now;
        }
        return this.manticores;
    }

    void recountManticores() {
        this.manticoresCountedAt = Long.MIN_VALUE / 2;
    }

    Vec3 ground(Vec3 at) {
        FightFloor floor = this.floor();
        return floor.open(at.x, at.z) ? floor.onGround(at.x, at.z) : this.boss.footing(at);
    }

    Vec3 landing(Vec3 at) {
        Vec3 open = this.floor().nearestOpen(at.x, at.z);
        return open == null ? this.ground(at) : open;
    }

    boolean onFloor(Vec3 at) {
        return this.floor().open(at.x, at.z);
    }

    Vec3 forward() {
        return this.boss.facing();
    }

    Vec3 right() {
        Vec3 forward = this.forward();
        return new Vec3(-forward.z, 0.0D, forward.x).scale(this.up());
    }

    Vec3 body(double ahead, double up, double out) {
        return this.boss.position().add(this.forward().scale(ahead)).add(this.right().scale(out)).add(0.0D, up * this.up(), 0.0D);
    }

    Vec3 mouth(QueenHead head) {
        return this.body(head.mouthAhead(), head.mouthUp(), head.mouthOut());
    }

    Vec3 neck(QueenHead head) {
        return this.body(head.neckAhead(), head.neckUp(), head.neckOut());
    }

    void face(Vec3 at) {
        this.boss.turnTo(angleTo(this.boss.position(), at), 360.0F);
    }

    static double angleTo(Vec3 from, Vec3 to) {
        return Math.atan2(to.x - from.x, to.z - from.z);
    }

    static Vec3 heading(double angle) {
        return new Vec3(Math.sin(angle), 0.0D, Math.cos(angle));
    }

    static Vec3 flat(Vec3 from, Vec3 to) {
        Vec3 difference = new Vec3(to.x - from.x, 0.0D, to.z - from.z);
        return difference.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 0.0D, 1.0D) : difference.normalize();
    }

    @Nullable
    LivingEntity target() {
        LivingEntity target = this.boss.getTarget();
        return target != null && this.boss.canTargetEntity(target) ? target : null;
    }

    List<LivingEntity> foes() {
        List<LivingEntity> foes = new ArrayList<>();
        for (Player player : this.level.players()) {
            if (this.boss.canTargetEntity(player) && player.distanceToSqr(this.boss) < FOE_RANGE * FOE_RANGE) {
                foes.add(player);
            }
        }
        LivingEntity target = this.target();
        if (target != null && !foes.contains(target)) {
            foes.add(target);
        }
        return foes;
    }

    public boolean busy() {
        return !this.running.isEmpty();
    }

    boolean busy(QueenTrack track) {
        for (QueenAttack attack : this.running) {
            if (attack.uses(track)) {
                return true;
            }
        }
        return false;
    }

    List<QueenAttack> running() {
        return this.running;
    }

    boolean canWarnAt(long tick) {
        return Math.abs(tick - this.lastWarning) >= WARNING_GAP_TICKS;
    }

    public void tick() {
        long now = this.now();
        if (this.lastTick != 0L && now - this.lastTick > SKIPPED_TICKS_LIMIT) {
            this.cancel();
        }
        this.lastTick = now;
        this.habits.tick();
        for (QueenAttack attack : List.copyOf(this.running)) {
            if (this.running.contains(attack) && attack.advance(now)) {
                this.running.remove(attack);
                attack.end();
                this.chooser.finished(attack);
            }
        }
        if (!this.busy(QueenTrack.BODY)) {
            this.stride.tick(now);
        }
        this.tickWayBacks(now);
        this.timed.removeIf(entry -> {
            if (now < entry.at() && !entry.entity().isRemoved()) {
                return false;
            }
            retire(entry.entity());
            return true;
        });
        if (now % LEFTOVER_PRUNE_TICKS == 0L) {
            this.leftovers.removeIf(leftover -> leftover.entity().isRemoved());
        }
        this.chooser.tick(now);
        this.runStrikes(now);
        this.sendMarks();
    }

    void start(QueenAttack attack) {
        if (attack.uses(QueenTrack.BODY)) {
            this.stride.halt();
        }
        attack.begin(this.now());
        this.running.add(attack);
        if (attack.dangerous()) {
            this.lastWarning = attack.firstWarning();
        }
    }

    public void cancel() {
        for (QueenAttack attack : this.running) {
            attack.end();
        }
        this.running.clear();
        this.wayBacks.clear();
        this.stride.halt();
        if (!this.strikes.isEmpty()) {
            this.strikes.clear();
            this.marksChanged = true;
        }
        this.sendMarks();
    }

    void cancel(Predicate<QueenAttack> which) {
        for (QueenAttack attack : List.copyOf(this.running)) {
            if (which.test(attack)) {
                this.running.remove(attack);
                attack.end();
            }
        }
    }

    void cancelInterruptible() {
        this.cancel(QueenAttack::interruptible);
    }

    void leave(Entity entity, @Nullable QueenHead.Law law) {
        this.leftovers.add(new Leftover(this.orient(entity), law));
    }

    public void clearLeftovers() {
        for (Leftover leftover : this.leftovers) {
            retire(leftover.entity());
        }
        this.leftovers.clear();
        this.ring.clear();
    }

    void retireLater(Entity entity, int ticks) {
        this.timed.add(new Timed(entity, this.now() + ticks));
    }

    void watchWayBack(QueenTearEntity tear, QueenHead head, long until) {
        this.wayBacks.add(new WayBack(tear, head, until));
        if (!this.ring.contains(tear)) {
            this.leave(tear, QueenHead.Law.SPACE);
        }
    }

    private void tickWayBacks(long now) {
        this.wayBacks.removeIf(wayBack -> {
            QueenTearEntity tear = wayBack.tear();
            if (tear.isRemoved() || tear.shutting() || this.boss.broken(wayBack.head())) {
                return true;
            }
            if (now >= wayBack.until()) {
                if (!this.ring.contains(tear)) {
                    tear.shut();
                }
                return true;
            }
            FoldedBeam.stepThrough(this, tear, wayBack.head());
            return tear.shutting();
        });
    }

    List<QueenTearEntity> ring() {
        this.ring.removeIf(tear -> tear.isRemoved() || tear.shutting());
        return this.ring;
    }

    void addToRing(QueenTearEntity tear) {
        this.ring.add(tear);
        this.leave(tear, QueenHead.Law.SPACE);
    }

    static void retire(Entity entity) {
        if (entity.isRemoved()) {
            return;
        }
        if (entity instanceof QueenTearEntity tear) {
            tear.shut();
        } else if (entity instanceof QueenShellEntity shell) {
            shell.pop();
        } else {
            entity.discard();
        }
    }

    <T extends Entity> T orient(T entity) {
        boolean upsideDown = this.boss.upsideDown();
        if (entity instanceof QueenTearEntity tear) {
            tear.setUpsideDown(upsideDown);
        } else if (entity instanceof QueenJawsEntity jaws) {
            jaws.setUpsideDown(upsideDown);
        } else if (entity instanceof QueenShellEntity shell) {
            shell.setUpsideDown(upsideDown);
        }
        GlimmerEchoes.markSummon(this.boss, entity);
        return entity;
    }

    void freeze(@Nullable FrozenMoment moment) {
        this.frozen = moment;
    }

    public void thaw() {
        if (this.frozen != null) {
            this.frozen.thaw();
        }
    }

    public boolean storesHits() {
        return this.frozen != null && this.frozen.storing();
    }

    public void storeHit(DamageSource source, float amount) {
        if (this.frozen != null) {
            this.frozen.store(source, amount);
        }
    }

    public void breakHead(QueenHead head) {
        QueenHead.Law law = head.law();
        this.cancel(attack -> attack.uses(QueenTrack.of(head)) || attack.law() == law);
        this.leftovers.removeIf(leftover -> {
            if (leftover.law() != law) {
                return false;
            }
            retire(leftover.entity());
            return true;
        });
        if (head == QueenHead.CENTER) {
            return;
        }
        this.tearOff(head);
    }

    void tearOff(QueenHead head) {
        this.boss.breakHead(head);
        Vec3 neck = this.neck(head);
        Vec3 rest = this.ground(this.mouth(head).lerp(neck, 0.35D).add(this.right().scale(head.side() * 3.0D)));
        float yaw = this.boss.getYRot() + (float) head.side() * 25.0F;
        this.leave(QueenHeadEntity.fall(this.level, head, neck, rest, yaw, this.boss.upsideDown(), this.boss.isGlimmerEcho()), null);
        this.effects.smoke(neck);
        this.effects.sound(AntarchySoundEvents.QUEEN_HURT.get(), neck, 4.0F, 0.55F);
        this.effects.sound(SoundEvents.GENERIC_EXPLODE.value(), neck, 2.0F, 0.6F);
        this.effects.shake(0.6F, 14);
    }

    private record Leftover(Entity entity, @Nullable QueenHead.Law law) {
    }

    private record Timed(Entity entity, long at) {
    }

    private record WayBack(QueenTearEntity tear, QueenHead head, long until) {
    }

    void strike(QueenStrike strike) {
        this.strikes.add(strike);
        if (strike.isShown()) {
            this.marksChanged = true;
        }
    }

    void display(GroundMark mark) {
        this.strike(new QueenStrike(mark, null, null).shown());
    }

    void withdrawLive(Predicate<QueenStrike> which) {
        if (this.strikes.removeIf(which)) {
            this.marksChanged = true;
        }
    }

    boolean staysFair(List<GroundMark> adding) {
        long now = this.now();
        List<GroundMark> before = new ArrayList<>();
        for (QueenStrike strike : this.strikes) {
            if (!strike.mark.expired(now)) {
                before.add(strike.mark);
            }
        }
        List<GroundMark> after = new ArrayList<>(before);
        after.addAll(adding);
        FightFloor floor = this.floor();
        for (LivingEntity foe : this.foes()) {
            if (!(foe instanceof Player)) {
                continue;
            }
            if (!EscapePlanner.staysFair(floor, before, after, foe.getX(), foe.getZ(), now, REACTION_TICKS)) {
                return false;
            }
        }
        return true;
    }

    private void runStrikes(long now) {
        double up = this.up();
        for (int i = this.strikes.size() - 1; i >= 0; i--) {
            QueenStrike strike = this.strikes.get(i);
            strike.land(now);
            if (strike.hit != null && strike.mark.live(now)) {
                for (LivingEntity victim : this.level.getEntitiesOfClass(LivingEntity.class, strike.area(up), this::canHit)) {
                    if (strike.touches(victim, now, up)) {
                        strike.remember(victim);
                        this.hit(strike, victim);
                    }
                }
            }
            if (strike.hit != null && now == strike.mark.strike()) {
                this.habits.landed(strike);
            }
            if (strike.mark.expired(now)) {
                this.strikes.remove(i);
                if (strike.isShown()) {
                    this.marksChanged = true;
                }
            }
        }
    }

    private boolean canHit(LivingEntity entity) {
        return this.boss.canTargetEntity(entity);
    }

    void hit(QueenStrike strike, LivingEntity victim) {
        this.hurt(victim, strike.hit, this.awayFrom(strike.mark, victim));
    }

    void hurt(LivingEntity victim, QueenHit hit, Vec3 away) {
        DamageSource source = hit.magic ? this.level.damageSources().indirectMagic(this.boss, this.boss) : this.level.damageSources().mobAttack(this.boss);
        float damage = (float) this.boss.getAttributeValue(Attributes.ATTACK_DAMAGE) * hit.damage * HIT_SCALE * this.boss.glimmerEchoDamageMultiplier();
        if (!victim.hurt(source, BossArmor.soften(this.level, victim, source, damage)) || hit.knockback <= 0.0D) {
            return;
        }
        this.boss.shove(victim, away.scale(hit.knockback), 0.3D);
    }

    private Vec3 awayFrom(GroundMark mark, LivingEntity victim) {
        Vec3 direction;
        if (mark.shape() == GroundMark.Shape.LANE) {
            double sin = Math.sin(mark.angle());
            double cos = Math.cos(mark.angle());
            double across = (victim.getX() - mark.x()) * cos - (victim.getZ() - mark.z()) * sin;
            double side = across < 0.0D ? -1.0D : 1.0D;
            direction = new Vec3(sin * 0.5D + cos * side, 0.0D, cos * 0.5D - sin * side);
        } else {
            direction = new Vec3(victim.getX() - mark.x(), 0.0D, victim.getZ() - mark.z());
        }
        return direction.lengthSqr() < 1.0E-4D ? Vec3.ZERO : direction.normalize();
    }

    private void sendMarks() {
        if (!this.marksChanged) {
            return;
        }
        this.marksChanged = false;
        List<GroundMark> shown = new ArrayList<>();
        for (QueenStrike strike : this.strikes) {
            if (strike.isShown()) {
                shown.add(strike.drawn());
            }
        }
        this.boss.showMarks(shown);
    }
}
