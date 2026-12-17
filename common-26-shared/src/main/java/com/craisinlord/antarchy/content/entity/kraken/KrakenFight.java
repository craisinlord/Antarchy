package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.damage.AntarchyDamageSources;
import com.craisinlord.anthology.boss.BossArmor;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class KrakenFight {
    public static final double TICKS = 20.0D;
    public static final double ROAR_LENGTH = 3.0D;
    static final double FIGHT_RANGE = 72.0D;
    private static final double[] SPEEDS = {1.1D, 1.18D, 1.25D};
    private static final int SKIPPED_TICKS_LIMIT = 10;
    private static final int LEAVE_TICKS = 600;
    private static final int GROUNDED_TICKS = 200;
    private static final double FALL_PROTECTION_RANGE = 96.0D;
    private static final double SINK_ON_LEAVE = 30.0D;
    private static final double FASTEST_MOTION = 4.0D;

    private final KrakenEntity boss;
    private final ServerLevel level;
    private final KrakenSite site;
    private final KrakenSky sky;
    private final KrakenMotion motion;
    private final KrakenChooser chooser;
    private final List<Entity> props = new ArrayList<>();
    private final Map<UUID, Long> grounded = new HashMap<>();
    private final Map<UUID, Vec3> lastSeen = new HashMap<>();
    private final Map<UUID, Vec3> motions = new HashMap<>();
    private List<Player> players = List.of();
    private long playersAt = Long.MIN_VALUE;

    @Nullable
    private KrakenAttack attack;
    @Nullable
    private KrakenAttack side;
    private long lastTick;
    private int alone;

    KrakenFight(KrakenEntity boss, ServerLevel level) {
        this.boss = boss;
        this.level = level;
        this.site = new KrakenSite(level);
        this.sky = new KrakenSky(this);
        this.motion = new KrakenMotion(this);
        this.chooser = new KrakenChooser(this);
    }

    KrakenEntity boss() {
        return this.boss;
    }

    ServerLevel level() {
        return this.level;
    }

    KrakenSite site() {
        return this.site;
    }

    KrakenSky sky() {
        return this.sky;
    }

    KrakenMotion motion() {
        return this.motion;
    }

    KrakenChooser chooser() {
        return this.chooser;
    }

    RandomSource random() {
        return this.boss.getRandom();
    }

    long now() {
        return this.level.getGameTime();
    }

    KrakenStage stage() {
        return this.boss.stage();
    }

    boolean aloft() {
        return this.stage().aloft();
    }

    double speed() {
        return switch (this.stage()) {
            case SKY -> SPEEDS[1];
            case LAST -> SPEEDS[2];
            default -> SPEEDS[0];
        };
    }

    boolean busy() {
        return this.attack != null;
    }

    boolean running(Class<? extends KrakenAttack> kind) {
        return kind.isInstance(this.attack) || kind.isInstance(this.side);
    }

    void tick() {
        long now = this.now();
        if (this.lastTick != 0L && now - this.lastTick > SKIPPED_TICKS_LIMIT) {
            this.cancel();
        }
        this.lastTick = now;
        this.props.removeIf(Entity::isRemoved);
        this.trackMotion();
        this.protectFallers(now);
        if (this.tickLeaving()) {
            return;
        }
        this.sky.tick(now);
        KrakenAttack main = this.attack;
        if (main != null && main.advance(now) && this.attack == main) {
            this.endAttack();
        }
        KrakenAttack second = this.side;
        if (second != null && second.advance(now) && this.side == second) {
            this.endSide();
        }
        if (this.stage().fighting()) {
            this.chooser.watch();
            if (this.attack == null) {
                KrakenAttack next = this.chooser.next();
                if (next != null) {
                    this.start(next);
                }
            }
            if (this.side == null) {
                KrakenAttack extra = this.chooser.extra();
                if (extra != null) {
                    this.startSide(extra);
                }
            }
        }
        if (this.attack == null) {
            this.motion.idle(now);
        }
        this.motion.sounds(now);
    }

    private boolean tickLeaving() {
        if (this.alone >= LEAVE_TICKS) {
            return true;
        }
        if (!this.stage().fighting() || !this.players().isEmpty()) {
            this.alone = 0;
            return false;
        }
        if (++this.alone < LEAVE_TICKS) {
            return false;
        }
        this.cancel();
        this.boss.sinkAway(SINK_ON_LEAVE);
        return true;
    }

    void start(KrakenAttack next) {
        this.attack = next;
        next.begin(this.now());
    }

    void startSide(KrakenAttack next) {
        this.side = next;
        next.begin(this.now());
    }

    void replace(KrakenAttack next) {
        KrakenAttack ended = this.attack;
        this.attack = null;
        if (ended != null) {
            ended.stop();
        }
        this.start(next);
    }

    private void endAttack() {
        KrakenAttack ended = this.attack;
        this.attack = null;
        if (ended != null) {
            ended.stop();
        }
        this.boss.endAction();
        this.chooser.rest();
    }

    private void endSide() {
        KrakenAttack ended = this.side;
        this.side = null;
        if (ended != null) {
            ended.stop();
        }
        this.chooser.sideDone();
    }

    void cancel() {
        KrakenAttack ended = this.attack;
        KrakenAttack extra = this.side;
        this.attack = null;
        this.side = null;
        if (ended != null) {
            ended.stop();
        }
        if (extra != null) {
            extra.stop();
        }
        this.props.forEach(Entity::discard);
        this.props.clear();
        this.boss.endAction();
    }

    void beginStage(KrakenStage stage) {
        this.boss.setStage(stage);
        this.chooser.stageChanged();
    }

    void addProp(Entity entity) {
        this.props.add(entity);
        this.level.addFreshEntity(entity);
    }

    List<Player> players() {
        long now = this.now();
        if (this.playersAt != now) {
            List<Player> players = new ArrayList<>();
            for (Player player : this.level.players()) {
                if (this.canHit(player) && player.distanceToSqr(this.boss.base()) < FIGHT_RANGE * FIGHT_RANGE) {
                    players.add(player);
                }
            }
            this.players = List.copyOf(players);
            this.playersAt = now;
        }
        return this.players;
    }

    boolean canHit(@Nullable LivingEntity entity) {
        if (entity == null || !entity.isAlive() || entity.isRemoved() || entity.level() != this.level || entity == this.boss) {
            return false;
        }
        if (entity instanceof Player player) {
            return !player.isCreative() && !player.isSpectator();
        }
        return entity == this.boss.getTarget() && !(entity instanceof KrakenEntity);
    }

    boolean steering(LivingEntity entity) {
        if (entity.isAutoSpinAttack()) {
            return false;
        }
        boolean wet = entity.isInWater() || entity.onGround() || entity.isFallFlying() || entity.isPassenger();
        return wet || this.motionOf(entity).y > -0.6D;
    }

    Vec3 motionOf(Entity entity) {
        Vec3 motion = this.motions.get(entity.getUUID());
        return motion != null ? motion : entity.getDeltaMovement();
    }

    Vec3 lead(LivingEntity entity, double ticks) {
        Vec3 at = entity.position();
        return entity.isFallFlying() ? at.add(this.motionOf(entity).scale(Math.max(0.0D, ticks))) : at;
    }

    private void trackMotion() {
        List<Player> players = this.players();
        for (Player player : players) {
            UUID id = player.getUUID();
            Vec3 here = player.position();
            Vec3 before = this.lastSeen.put(id, here);
            Vec3 moved = before == null ? Vec3.ZERO : here.subtract(before);
            this.motions.put(id, moved.length() > FASTEST_MOTION ? Vec3.ZERO : moved);
        }
        this.lastSeen.keySet().removeIf(id -> players.stream().noneMatch(player -> player.getUUID().equals(id)));
        this.motions.keySet().retainAll(this.lastSeen.keySet());
    }

    @Nullable
    LivingEntity target() {
        LivingEntity target = this.boss.getTarget();
        if (this.canHit(target) && target.distanceToSqr(this.boss.base()) < FIGHT_RANGE * FIGHT_RANGE) {
            return target;
        }
        LivingEntity nearest = null;
        for (Player player : this.players()) {
            if (nearest == null || player.distanceToSqr(this.boss.base()) < nearest.distanceToSqr(this.boss.base())) {
                nearest = player;
            }
        }
        if (nearest != null) {
            this.boss.setTarget(nearest);
        }
        return nearest;
    }

    @Nullable
    LivingEntity steeringTarget() {
        LivingEntity target = this.target();
        if (target != null && this.steering(target)) {
            return target;
        }
        for (Player player : this.players()) {
            if (this.steering(player)) {
                return player;
            }
        }
        return null;
    }

    @Nullable
    Player furthest() {
        Player furthest = null;
        for (Player player : this.players()) {
            if (this.steering(player) && (furthest == null || player.distanceToSqr(this.boss.base()) > furthest.distanceToSqr(this.boss.base()))) {
                furthest = player;
            }
        }
        return furthest;
    }

    boolean hit(LivingEntity victim, float share, Vec3 from, double knockback, double lift) {
        if (!this.canHit(victim)) {
            return false;
        }
        DamageSource source = AntarchyDamageSources.krakenMauling(this.level, this.boss);
        float damage = (float) this.boss.getAttributeValue(Attributes.ATTACK_DAMAGE) * share;
        if (!victim.hurtServer(this.level, source, BossArmor.soften(this.level, victim, source, damage))) {
            return false;
        }
        this.ground(victim);
        if (victim.getVehicle() instanceof AbstractBoat) {
            victim.stopRiding();
        }
        Vec3 away = victim.position().subtract(from).multiply(1.0D, 0.0D, 1.0D);
        if (knockback > 0.0D && away.lengthSqr() > 1.0E-4D) {
            away = away.normalize().scale(knockback);
            victim.setDeltaMovement(victim.getDeltaMovement().multiply(0.3D, 0.3D, 0.3D).add(away.x, lift, away.z));
            EntityMotionSync.mark(victim);
        }
        return true;
    }

    void ground(LivingEntity victim) {
        if (victim.isFallFlying() && victim instanceof Player player) {
            player.stopFallFlying();
            victim.setDeltaMovement(victim.getDeltaMovement().multiply(0.15D, 0.0D, 0.15D));
            EntityMotionSync.mark(victim);
        }
        if (victim.isAutoSpinAttack()) {
            ((KrakenSpinAccess) victim).antarchy$stopSpin();
            victim.setDeltaMovement(victim.getDeltaMovement().multiply(0.15D, 0.0D, 0.15D));
            EntityMotionSync.mark(victim);
        }
        this.grounded.put(victim.getUUID(), this.now() + GROUNDED_TICKS);
        victim.resetFallDistance();
    }

    private void protectFallers(long now) {
        this.grounded.values().removeIf(until -> until < now);
        for (ServerPlayer player : this.level.players()) {
            if (player.isSpectator() || player.distanceToSqr(this.boss.base()) > FALL_PROTECTION_RANGE * FALL_PROTECTION_RANGE) {
                continue;
            }
            if (this.stage().protectsFalls() || this.grounded.containsKey(player.getUUID())) {
                player.resetFallDistance();
            }
        }
    }

    void soundAt(Vec3 at, SoundEvent sound, float volume, float pitch) {
        this.level.playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, volume, pitch);
    }

    void save(CompoundTag tag) {
        this.site.save(tag);
        this.sky.save(tag);
        this.chooser.save(tag);
    }

    void load(CompoundTag tag) {
        this.site.load(tag);
        this.sky.load(tag);
        this.chooser.load(tag);
    }

    static float yawTo(Vec3 from, Vec3 to) {
        double dx = to.x - from.x;
        double dz = to.z - from.z;
        if (dx * dx + dz * dz < 1.0E-6D) {
            return 0.0F;
        }
        return Mth.wrapDegrees((float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F);
    }

    static Vec3 ahead(float yaw) {
        float radians = yaw * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(radians), 0.0D, Mth.cos(radians));
    }

    static Vec3 flat(Vec3 vector) {
        return new Vec3(vector.x, 0.0D, vector.z);
    }
}
