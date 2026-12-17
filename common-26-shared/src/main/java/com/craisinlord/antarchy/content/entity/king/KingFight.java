package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.BossArmor;
import com.craisinlord.anthology.boss.ground.FightFloor;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.anthology.boss.ground.GroundSurface;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class KingFight {
    public static final double TICKS = 20.0D;
    static final int WARNING_GAP_TICKS = 10;
    private static final double[] SPEEDS = {1.1D, 1.18D, 1.28D};
    private static final int SKIPPED_TICKS_LIMIT = 10;
    private static final double FOE_RANGE = 96.0D;
    private static final double RESCAN_DISTANCE = 16.0D;
    private static final int RESCAN_TICKS = 10;
    private static final float HIT_SCALE = 1.4F;
    private static final double BURN_STEP = 3.0D;
    private static final double TORN_BURST = 2.0D;

    private final KingEntity boss;
    private final ServerLevel level;
    private final KingEffects effects;
    private final KingChooser chooser;
    private final KingLaw law;
    private final KingTree tree;
    private final KingDefeat defeat;
    private final KingRead read;
    private final KingCourt court;
    private final List<KingAttack> running = new ArrayList<>();
    private final List<KingStrike> strikes = new ArrayList<>();
    private final List<Entity> leftovers = new ArrayList<>();
    private final List<Burning> burning = new ArrayList<>();
    @Nullable
    private FightFloor floor;
    @Nullable
    private Vec3 scanned;
    private long scannedAt = Long.MIN_VALUE / 2;
    private long lastTick;
    private long lastWarning = Long.MIN_VALUE / 2;
    private boolean marksChanged;
    @Nullable
    private List<Player> players;
    private long playersAt = Long.MIN_VALUE;

    public KingFight(KingEntity boss, ServerLevel level) {
        this.boss = boss;
        this.level = level;
        this.effects = new KingEffects(this);
        this.chooser = new KingChooser(this);
        this.law = new KingLaw(this);
        this.tree = new KingTree(this);
        this.defeat = new KingDefeat(this);
        this.read = new KingRead(this);
        this.court = new KingCourt(this);
    }

    public KingCourt court() {
        return this.court;
    }

    public KingChooser chooser() {
        return this.chooser;
    }

    public KingLaw law() {
        return this.law;
    }

    public KingTree tree() {
        return this.tree;
    }

    public KingDefeat defeat() {
        return this.defeat;
    }

    KingRead read() {
        return this.read;
    }

    KingEntity boss() {
        return this.boss;
    }

    KingEffects effects() {
        return this.effects;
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
        return SPEEDS[Math.clamp(this.boss.stage(), 1, SPEEDS.length) - 1];
    }

    double up() {
        return 1.0D;
    }

    FightFloor floor() {
        Vec3 center = this.boss.position();
        LivingEntity target = this.target();
        if (target != null) {
            Vec3 between = center.lerp(target.position(), 0.5D);
            center = this.boss.isFlying() ? target.position() : new Vec3(between.x, target.getY(), between.z);
        }
        boolean risen = this.scanned == null || Math.abs(this.scanned.y - center.y) > 4.0D;
        boolean moved = risen || this.scanned.subtract(center).horizontalDistance() > RESCAN_DISTANCE;
        if (moved && !risen && this.floor != null && this.boss.isFlying() && this.floor.open(center.x, center.z)) {
            moved = false;
        }
        if (this.floor == null || moved && this.now() - this.scannedAt >= RESCAN_TICKS) {
            this.scanned = center;
            this.scannedAt = this.now();
            this.floor = FightFloor.scan(this.level, this.boss.groundAt(center), false);
        }
        return this.floor;
    }

    void rescan() {
        this.floor = null;
    }

    Vec3 ground(Vec3 at) {
        FightFloor floor = this.floor();
        return floor.open(at.x, at.z) ? floor.onGround(at.x, at.z) : this.boss.groundAt(at);
    }

    boolean onFloor(Vec3 at) {
        return this.floor().open(at.x, at.z);
    }

    Vec3 forward() {
        return this.boss.facing();
    }

    Vec3 right() {
        Vec3 forward = this.forward();
        return new Vec3(-forward.z, 0.0D, forward.x);
    }

    Vec3 body(double ahead, double up, double out) {
        return this.boss.position().add(this.forward().scale(ahead)).add(this.right().scale(out)).add(0.0D, up, 0.0D);
    }

    Vec3 mouth(KingHead head) {
        return this.body(head.mouthAhead(), head.mouthUp(), head.mouthOut());
    }

    Vec3 neck(KingHead head) {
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

    public void flinch(KingHead head) {
        KingTrack track = KingTrack.of(head);
        long now = this.now();
        if (this.busy(track) || this.boss.move(track).playing(this.boss.moveTime(track, now))) {
            return;
        }
        this.boss.startMove(track, KingMove.FLINCH, now, 1.0F);
    }

    @Nullable
    public LivingEntity gazeFor(KingHead head) {
        LivingEntity target = this.target();
        if (target == null) {
            return null;
        }
        List<Player> players = this.players();
        if (head == KingHead.CROWN) {
            Player named = this.law.single(players);
            return named != null ? named : target;
        }
        LivingEntity best = target;
        double bestDistance = target.distanceToSqr(this.boss);
        for (Player player : players) {
            double distance = player.distanceToSqr(this.boss);
            if (head == KingHead.FIRE ? distance > bestDistance : distance < bestDistance) {
                best = player;
                bestDistance = distance;
            }
        }
        return best;
    }

    List<Player> players() {
        long now = this.now();
        if (this.players == null || this.playersAt != now || !this.stillPresent(this.players)) {
            this.players = Collections.unmodifiableList(this.collectPlayers());
            this.playersAt = now;
        }
        return this.players;
    }

    private boolean stillPresent(List<Player> players) {
        for (Player player : players) {
            if (player.isRemoved() || !player.isAlive()) {
                return false;
            }
        }
        return true;
    }

    private List<LivingEntity> foes() {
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

    private List<Player> collectPlayers() {
        List<Player> players = new ArrayList<>();
        for (LivingEntity foe : this.foes()) {
            if (foe instanceof Player player) {
                players.add(player);
            }
        }
        return players;
    }

    boolean busy(KingTrack track) {
        for (KingAttack attack : this.running) {
            if (attack.uses(track)) {
                return true;
            }
        }
        return false;
    }

    int headsActing() {
        int acting = 0;
        for (KingTrack track : KingTrack.ALL) {
            if (track != KingTrack.BODY && this.busy(track)) {
                acting++;
            }
        }
        return acting;
    }

    List<KingAttack> running() {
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
        for (KingAttack attack : List.copyOf(this.running)) {
            if (this.running.contains(attack) && attack.advance(now)) {
                this.running.remove(attack);
                attack.end();
                this.chooser.finished(attack);
            }
        }
        this.leftovers.removeIf(Entity::isRemoved);
        this.read.tick(now);
        this.tree.tick(now);
        this.tickBurning(now);
        this.law.tick(now);
        this.court.tick(now);
        this.chooser.tick(now);
        this.runStrikes(now);
        this.sendMarks();
    }

    void start(KingAttack attack) {
        attack.begin(this.now());
        this.running.add(attack);
        if (attack.dangerous()) {
            this.lastWarning = attack.firstWarning();
        }
    }

    public void cancel() {
        for (KingAttack attack : this.running) {
            attack.end();
        }
        this.running.clear();
        if (!this.strikes.isEmpty()) {
            this.strikes.clear();
            this.marksChanged = true;
        }
        this.boss.stopPath();
        this.sendMarks();
    }

    void cancel(Predicate<KingAttack> which) {
        for (KingAttack attack : List.copyOf(this.running)) {
            if (which.test(attack)) {
                this.running.remove(attack);
                attack.end();
                this.withdraw(strike -> strike.owner == attack);
            }
        }
    }

    void leave(Entity entity) {
        this.leftovers.add(entity);
    }

    public void clearLeftovers() {
        for (Entity leftover : this.leftovers) {
            retire(leftover);
        }
        this.leftovers.clear();
        this.law.clear();
        this.court.clear();
        this.read.clear();
        this.tree.melt();
    }

    static void retire(Entity entity) {
        if (entity.isRemoved()) {
            return;
        }
        if (entity instanceof KingSpikeEntity spike) {
            spike.shatter();
        } else {
            entity.discard();
        }
    }

    public void breakHead(KingHead head) {
        this.cancel(attack -> attack.head() == head || attack.uses(KingTrack.of(head)));
        this.boss.endMove(KingTrack.of(head));
        if (head == KingHead.CROWN) {
            return;
        }
        this.tearOff(head);
        this.boss.raiseStage();
        this.chooser.rest(40);
        this.law.voidDecree();
        this.court.mourn();
        this.tree.climb();
        if (!this.tree.climbing() && !this.tree.here()) {
            this.chooser.convene();
        }
    }

    void tearOff(KingHead head) {
        this.boss.breakHead(head);
        Vec3 neck = this.neck(head);
        Vec3 rest = this.ground(this.mouth(head).lerp(neck, 0.35D).add(this.right().scale(head.sign() * 3.0D)));
        if (Double.isNaN(GroundSurface.height(this.level, Mth.floor(rest.x), Mth.floor(rest.z), rest.y))) {
            Vec3 under = new Vec3(rest.x, this.level.getMinY(), rest.z);
            rest = this.level.clip(new ClipContext(rest, under, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.boss)).getLocation();
        }
        float yaw = this.boss.getYRot() + (float) head.sign() * 25.0F;
        this.leave(KingHeadEntity.fall(this.level, this.boss, head, neck, rest, yaw, this.boss.isGlimmerEcho()));
        this.effects.burst(head, neck, TORN_BURST);
        this.effects.smoke(neck);
        this.effects.sound(AntarchySoundEvents.KING_HURT.get(), neck, 4.0F, 0.55F);
        this.effects.sound(SoundEvents.GENERIC_EXPLODE.value(), neck, 2.0F, 0.6F);
        this.effects.shake(0.6F, 14);
    }

    private record Burning(Vec3 from, Vec3 to, long until) {
    }

    void burn(Vec3 from, Vec3 to, long until) {
        this.burning.add(new Burning(from, to, until));
    }

    private void tickBurning(long now) {
        this.burning.removeIf(burn -> now >= burn.until());
        if (now % 4 != 0) {
            return;
        }
        double offset = now % 8 == 0 ? 0.0D : BURN_STEP;
        for (Burning burn : this.burning) {
            double length = burn.from().distanceTo(burn.to());
            for (double s = offset; s < length; s += BURN_STEP * 2.0D) {
                Vec3 at = burn.from().lerp(burn.to(), s / Math.max(0.1D, length));
                this.level.sendParticles(this.effects.particle(ParticleTypes.FLAME), at.x, at.y + 0.2D, at.z,
                        8, 1.1D, 0.15D, 1.1D, 0.01D);
            }
        }
    }

    void strike(KingStrike strike) {
        this.strikes.add(strike);
        if (strike.isShown()) {
            this.marksChanged = true;
        }
    }

    void withdraw(Predicate<KingStrike> which) {
        long now = this.now();
        if (this.strikes.removeIf(strike -> now < strike.mark.strike() && which.test(strike))) {
            this.marksChanged = true;
        }
    }

    void dropStrikes(Predicate<KingStrike> which) {
        if (this.strikes.removeIf(which)) {
            this.marksChanged = true;
        }
    }

    private void runStrikes(long now) {
        double up = this.up();
        AABB reach = null;
        for (int i = 0; i < this.strikes.size(); i++) {
            KingStrike strike = this.strikes.get(i);
            strike.land(now);
            if (strike.hit != null && strike.mark.live(now)) {
                AABB area = strike.area(up);
                reach = reach == null ? area : reach.minmax(area);
            }
        }
        List<LivingEntity> near = reach == null ? List.of() : this.level.getEntitiesOfClass(LivingEntity.class, reach, this::canHit);
        List<KingStrike> standing = List.copyOf(this.strikes);
        for (int i = standing.size() - 1; i >= 0; i--) {
            KingStrike strike = standing.get(i);
            if (!this.strikes.contains(strike)) {
                continue;
            }
            if (strike.hit != null && strike.mark.live(now) && !near.isEmpty()) {
                AABB area = strike.area(up);
                for (LivingEntity victim : near) {
                    if (!this.strikes.contains(strike)) {
                        break;
                    }
                    if (victim.getBoundingBox().intersects(area) && strike.touches(victim, now, up)) {
                        strike.remember(victim);
                        this.hit(strike, victim);
                    }
                }
            }
            if (strike.mark.expired(now)) {
                this.strikes.remove(strike);
                if (strike.isShown()) {
                    this.marksChanged = true;
                }
            }
        }
    }

    private boolean canHit(LivingEntity entity) {
        return this.boss.canTargetEntity(entity);
    }

    void hit(KingStrike strike, LivingEntity victim) {
        this.hurt(victim, strike.hit, this.awayFrom(strike.mark, victim));
    }

    void hurt(LivingEntity victim, KingHit hit, Vec3 away) {
        DamageSource source = hit.magic ? this.level.damageSources().indirectMagic(this.boss, this.boss) : this.level.damageSources().mobAttack(this.boss);
        float damage = (float) this.boss.getAttributeValue(Attributes.ATTACK_DAMAGE) * hit.damage * HIT_SCALE * this.boss.glimmerEchoDamageMultiplier();
        if (!victim.hurtServer(this.level, source, BossArmor.soften(this.level, victim, source, damage)) || hit.knockback <= 0.0D) {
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
        for (KingStrike strike : this.strikes) {
            if (strike.isShown()) {
                shown.add(strike.drawn());
            }
        }
        this.boss.showMarks(shown);
    }
}
