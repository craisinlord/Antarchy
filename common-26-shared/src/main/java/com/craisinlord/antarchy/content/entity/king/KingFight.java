package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.entity.antzilla.AntzillaEntity;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.craisinlord.anthology.boss.BossArmor;
import com.craisinlord.anthology.boss.MotionPath;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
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

public final class KingFight {
    private static final float RIVAL_SHARE = 0.021F;
    public static final double TICKS = 20.0D;
    static final int LAST_ACT = 3;
    private static final double[] PACES = {0.92D, 1.0D, 1.08D};
    private static final int SKIPPED_TICKS_LIMIT = 10;
    private static final double FOE_RANGE = 96.0D;
    private static final double FASTEST = 3.0D;
    private static final double TORN_BURST = 2.6D;

    private final KingEntity boss;
    private final ServerLevel level;
    private final KingEffects effects;
    private final KingTree tree;
    private final KingPlace place;
    private final KingRead read;
    private final KingLaws laws;
    private final KingFlow flow;
    private final KingDefeat defeat;
    private final KingFlyers flyers;
    private final List<KingScript> sides = new ArrayList<>();
    private final List<KingHazard> hazards = new ArrayList<>();
    private final List<Entity> leftovers = new ArrayList<>();
    private final List<Entity> tornHeads = new ArrayList<>();
    private long lastTick;
    @Nullable
    private List<Player> players;
    private long playersAt = Long.MIN_VALUE;
    @Nullable
    private Vec3 wasAt;
    private Vec3 velocity = Vec3.ZERO;

    public KingFight(KingEntity boss, ServerLevel level) {
        this.boss = boss;
        this.level = level;
        this.effects = new KingEffects(this);
        this.tree = new KingTree(this);
        this.place = new KingPlace(this);
        this.read = new KingRead(this);
        this.laws = new KingLaws(this);
        this.flow = new KingFlow(this);
        this.defeat = new KingDefeat(this);
        this.flyers = new KingFlyers(this);
    }

    public KingPlace place() {
        return this.place;
    }

    public KingTree tree() {
        return this.tree;
    }

    public KingFlow flow() {
        return this.flow;
    }

    public KingDefeat defeat() {
        return this.defeat;
    }

    KingLaws laws() {
        return this.laws;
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

    double seconds() {
        return this.now() / TICKS;
    }

    long tick(double later) {
        return this.now() + Math.round(later * TICKS);
    }

    double pace() {
        return PACES[Math.clamp(this.boss.stage(), 1, PACES.length) - 1];
    }

    Vec3 ground(Vec3 at) {
        return this.place.ground(at);
    }

    Vec3 forward() {
        return this.boss.facing();
    }

    private static Vec3 rightOf(Vec3 forward) {
        return new Vec3(-forward.z, 0.0D, forward.x);
    }

    Vec3 body(double ahead, double up, double out) {
        Vec3 forward = this.forward();
        return this.boss.position().add(forward.scale(ahead)).add(rightOf(forward).scale(out)).add(0.0D, up, 0.0D);
    }

    Vec3 mouth(KingHead head) {
        Vec3 at = this.boss.mouth(head, this.now());
        return this.body(at.x, at.y, at.z);
    }

    Vec3 mouth(KingHead head, Vec3 way) {
        Vec3 forward = this.forward();
        double angle = Mth.wrapDegrees(Math.toDegrees(Math.atan2(way.x, way.z) - Math.atan2(forward.x, forward.z)));
        Vec3 at = KingMouths.turned(this.boss.mouth(head, this.now()), Math.toRadians(Math.clamp(angle, -KingGaze.MOST_AIM, KingGaze.MOST_AIM)));
        return this.body(at.x, at.y, at.z);
    }

    private Vec3 neck(KingHead head) {
        return this.body(head.neckAhead(), head.neckUp(), head.neckOut());
    }

    static double angleTo(Vec3 from, Vec3 to) {
        return Math.atan2(to.x - from.x, to.z - from.z);
    }

    static Vec3 heading(double angle) {
        return new Vec3(Math.sin(angle), 0.0D, Math.cos(angle));
    }

    static Vec3 flat(Vec3 from, Vec3 to) {
        Vec3 way = new Vec3(to.x - from.x, 0.0D, to.z - from.z);
        return way.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 0.0D, 1.0D) : way.normalize();
    }

    static double apart(Vec3 a, Vec3 b) {
        return Math.hypot(a.x - b.x, a.z - b.z);
    }

    static double across(Vec3 at, Vec3 from, Vec3 way) {
        return at.subtract(from).dot(rightOf(way));
    }

    static double along(Vec3 at, Vec3 from, Vec3 way) {
        return (at.x - from.x) * way.x + (at.z - from.z) * way.z;
    }

    static Vec3 spot(Vec3 from, Vec3 way, double ahead, double out) {
        return from.add(way.scale(ahead)).add(rightOf(way).scale(out));
    }

    static double smooth(double share) {
        double f = Math.clamp(share, 0.0D, 1.0D);
        return f * f * (3.0D - 2.0D * f);
    }

    List<KingHead> heads() {
        List<KingHead> heads = new ArrayList<>();
        for (KingHead head : KingHead.values()) {
            if (!this.boss.broken(head)) {
                heads.add(head);
            }
        }
        return heads;
    }

    KingHead anyHead() {
        List<KingHead> heads = this.heads();
        return heads.isEmpty() ? KingHead.CROWN : heads.get(this.random().nextInt(heads.size()));
    }

    KingHead sideHead() {
        return this.heads().stream().filter(head -> head != KingHead.CROWN).findFirst().orElse(KingHead.CROWN);
    }

    void play(KingMove move, double rate) {
        this.boss.startMove(KingTrack.CROWN, move, this.now(), (float) rate);
    }

    void play(KingMove move) {
        this.play(move, 1.0D);
    }

    void base(KingMove move) {
        this.boss.startMove(KingTrack.BODY, move, this.now(), 1.0F);
    }

    void stand() {
        this.boss.endMove(KingTrack.BODY);
    }

    void glide(Vec3 to, double seconds, double hop, MotionPath.Ease ease) {
        this.boss.followPath(MotionPath.from(this.now(), this.boss.position()).arc(Math.max(1L, Math.round(seconds * TICKS)), to, ease, hop).build());
    }

    void turn(double angle, double seconds) {
        Vec3 forward = this.forward();
        double from = Math.atan2(forward.x, forward.z);
        double by = Math.toRadians(Mth.wrapDegrees(Math.toDegrees(angle - from)));
        this.side().during(seconds, share -> this.boss.turnTo(from + by * smooth(share), 360.0F));
    }

    KingScript side() {
        KingScript script = new KingScript(this.seconds());
        this.sides.add(script);
        return script;
    }

    <T extends KingHazard> T hazard(T hazard) {
        this.hazards.add(hazard);
        return hazard;
    }

    void stop(KingHazard hazard) {
        if (this.hazards.remove(hazard)) {
            hazard.stop();
        }
    }

    void leave(Entity entity) {
        this.leftovers.add(entity);
    }

    Vec3 velocity() {
        return this.velocity;
    }

    void measure() {
        Vec3 at = this.boss.position();
        Vec3 gone = this.wasAt == null ? Vec3.ZERO : at.subtract(this.wasAt);
        this.velocity = gone.length() > FASTEST ? Vec3.ZERO : gone;
        this.wasAt = at;
    }

    public void tick() {
        long now = this.now();
        boolean skipped = this.lastTick != 0L && now - this.lastTick > SKIPPED_TICKS_LIMIT;
        this.lastTick = now;
        if (skipped) {
            this.flow.restart();
        }
        this.measure();
        this.read.tick(now);
        this.place.tick(now);
        this.laws.tick(now);
        this.flow.tick(this.seconds());
        this.flyers.tick(now);
        for (KingScript side : List.copyOf(this.sides)) {
            if (this.sides.contains(side) && side.tick(this.seconds())) {
                this.sides.remove(side);
            }
        }
        for (KingHazard hazard : List.copyOf(this.hazards)) {
            if (this.hazards.contains(hazard) && hazard.tick(now)) {
                this.stop(hazard);
            }
        }
        this.leftovers.removeIf(Entity::isRemoved);
    }

    public void cancel() {
        this.sides.clear();
        for (KingHazard hazard : this.hazards) {
            hazard.stop();
        }
        this.hazards.clear();
        this.laws.cancel();
        this.boss.open(KingOpening.NONE, 0L);
        this.boss.stopPath();
        this.stand();
        this.boss.endMove(KingTrack.CROWN);
    }

    public void clearLeftovers() {
        for (Entity leftover : this.leftovers) {
            retire(leftover);
        }
        this.leftovers.clear();
        this.read.clear();
        this.flyers.clear();
        this.place.end();
    }

    public void clearHeads() {
        this.tornHeads.forEach(Entity::discard);
        this.tornHeads.clear();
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

    public void flinch(KingHead head) {
        long now = this.now();
        for (KingTrack track : KingTrack.ALL) {
            if (!this.boss.move(track).isStance() && this.boss.move(track).playing(this.boss.moveTime(track, now))) {
                return;
            }
        }
        this.boss.startMove(KingTrack.of(head), KingMove.flinch(head), now, 1.0F);
    }

    void tearOff(KingHead head) {
        Vec3 neck = this.neck(head);
        this.boss.breakHead(head);
        Vec3 rest = this.ground(this.place.inside(this.mouth(head).lerp(neck, 0.35D).add(rightOf(this.forward()).scale(head.sign() * 3.0D)), 2.0D));
        float yaw = this.boss.getYRot() + (float) head.sign() * 25.0F;
        this.tornHeads.add(KingHeadEntity.fall(this.level, this.boss, head, neck, rest, yaw, this.boss.isGlimmerEcho()));
        this.effects.burst(head, neck, TORN_BURST);
        this.effects.smoke(neck);
        this.effects.sound(AntarchySoundEvents.KING_HURT.get(), neck, 5.0F, 0.6F);
        this.effects.sound(SoundEvents.GENERIC_EXPLODE.value(), neck, 2.0F, 0.6F);
        this.effects.shake(0.8F, 16);
    }

    @Nullable
    LivingEntity target() {
        LivingEntity target = this.watched();
        if (target == null || this.place.spares(target)) {
            List<LivingEntity> foes = this.foes();
            return foes.isEmpty() ? null : foes.getFirst();
        }
        return target;
    }

    Vec3 aim() {
        LivingEntity target = this.target();
        return target == null ? this.place.middle() : target.position();
    }

    boolean rival() {
        return this.watched() instanceof AntzillaEntity && !this.place.onTree();
    }

    boolean duel() {
        return this.rival() && this.players().isEmpty();
    }

    void pickTarget() {
        if (this.rival()) {
            return;
        }
        List<Player> players = this.players();
        if (players.size() > 1) {
            this.boss.setTarget(players.get(this.random().nextInt(players.size())));
        }
    }

    @Nullable
    private LivingEntity watched() {
        LivingEntity target = this.boss.getTarget();
        return target != null && this.boss.canTargetEntity(target) ? target : null;
    }

    @Nullable
    public LivingEntity gazeFor(KingHead head) {
        LivingEntity target = this.watched();
        if (target == null || head == KingHead.CROWN) {
            return target;
        }
        Comparator<LivingEntity> near = Comparator.comparingDouble(player -> player.distanceToSqr(this.boss));
        return this.players().stream().map(LivingEntity.class::cast).min(head == KingHead.FIRE ? near : near.reversed()).orElse(target);
    }

    List<Player> players() {
        long now = this.now();
        if (this.players == null || this.playersAt != now || this.players.stream().anyMatch(player -> player.isRemoved() || !player.isAlive())) {
            List<Player> found = new ArrayList<>();
            for (Player player : this.level.players()) {
                if (this.boss.canTargetEntity(player) && !this.place.spares(player)
                        && (player.distanceToSqr(this.boss) < FOE_RANGE * FOE_RANGE || this.place.near(player))) {
                    found.add(player);
                }
            }
            this.players = Collections.unmodifiableList(found);
            this.playersAt = now;
        }
        return this.players;
    }

    List<LivingEntity> foes() {
        List<LivingEntity> foes = new ArrayList<>(this.players());
        LivingEntity target = this.watched();
        if (target != null && !foes.contains(target) && !this.place.spares(target)) {
            foes.add(target);
        }
        return foes;
    }

    @Nullable
    KingHead mouthNear(double reach) {
        KingHead nearest = null;
        double least = reach;
        for (KingHead head : this.heads()) {
            Vec3 mouth = this.mouth(head);
            for (LivingEntity foe : this.foes()) {
                double away = apart(mouth, foe.position());
                if (away < least) {
                    least = away;
                    nearest = head;
                }
            }
        }
        return nearest;
    }

    boolean hurt(LivingEntity victim, KingHit hit, Vec3 away) {
        DamageSource source = hit.magic ? this.level.damageSources().indirectMagic(this.boss, this.boss) : this.level.damageSources().mobAttack(this.boss);
        float damage = (float) this.boss.getAttributeValue(Attributes.ATTACK_DAMAGE) * hit.damage * this.boss.glimmerEchoDamageMultiplier();
        if (victim instanceof AntzillaEntity) {
            damage = victim.getMaxHealth() * RIVAL_SHARE * hit.damage;
        }
        if (!victim.hurtServer(this.level, source, BossArmor.soften(this.level, victim, source, damage))) {
            return false;
        }
        if (hit.knockback > 0.0D) {
            this.boss.shove(victim, away.scale(hit.knockback), 0.3D);
        }
        if (victim instanceof Player player) {
            this.laws.knock(player);
        }
        return true;
    }
}
