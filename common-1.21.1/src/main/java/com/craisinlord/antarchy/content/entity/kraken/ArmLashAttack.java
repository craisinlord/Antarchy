package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class ArmLashAttack extends KrakenAttack {
    static final double TURN = 0.66D;
    static final double WARN = 1.265D;
    static final double GLOW_FROM = TURN;
    static final double SWING_FROM = TURN + WARN;
    static final double HIT_FROM = SWING_FROM + 0.1D;
    static final double HIT_TO = SWING_FROM + 1.9D;
    static final double GLOW_TO = HIT_TO;
    static final double LENGTH = SWING_FROM + 2.6D;
    private static final double AIM = TURN - 0.33D;
    private static final double SMASH = 1.55D;
    private static final double SPLASH = 1.6D;
    private static final double LOW_FROM = 1.6D;
    private static final double LOW_SECONDS = 1.0D;
    private static final double SHORTEST = 6.0D;
    private static final double LONGEST = 21.5D;
    private static final double RADIUS = 1.3D;
    private static final double PADDING = 0.4D;
    private static final double FLYER_SLACK = 1.5D;
    private static final float DAMAGE = 1.0F;
    private static final double KNOCKBACK = 1.1D;
    private static final double LIFT = 0.35D;
    private static final double RING_DELAY = 0.4D;
    private static final double RING_START = 2.0D;
    private static final double RING_SPEED = 8.0D;
    private static final double RING_RADIUS = 20.0D;
    private static final double RING_WIDTH = 1.2D;
    private static final double RING_HEIGHT = 1.0D;
    private static final double RING_SECONDS = RING_DELAY + (RING_RADIUS - RING_START) / RING_SPEED;
    private static final int RING_POINTS = 48;
    private static final float RING_DAMAGE = 0.5F;
    private static final double[][] LEAN = {
            {-WARN, 0.0D, 0.0D}, {-0.11D, -2.5D, 2.2D}, {0.9D, -1.5D, 2.5D}, {1.5D, 3.0D, -1.5D}, {1.75D, 3.2D, -1.8D}, {2.6D, 0.0D, 0.0D}};

    private final LivingEntity victim;
    private final boolean left;
    private final KrakenArms.Clip clip;
    private final Set<UUID> struck = new HashSet<>();
    private final Set<UUID> ringStruck = new HashSet<>();
    @Nullable
    private Vec3 ringCenter;
    private long ringFrom;

    ArmLashAttack(KrakenFight fight, LivingEntity victim) {
        super(fight);
        this.victim = victim;
        this.left = fight.random().nextBoolean();
        this.clip = this.left ? KrakenArms.Clip.SWING_LEFT : KrakenArms.Clip.SWING_RIGHT;
    }

    @Override
    protected KrakenAction action() {
        return this.left ? KrakenAction.LASH_LEFT : KrakenAction.LASH_RIGHT;
    }

    @Override
    boolean fits() {
        if (!KrakenArms.ready()) {
            return false;
        }
        if (this.victim.isFallFlying()) {
            return this.flyerPass(0.0D).gap() <= RADIUS + PADDING + FLYER_SLACK;
        }
        double distance = KrakenFight.flat(this.victim.position().subtract(this.boss.base())).length();
        return distance >= SHORTEST && distance <= LONGEST;
    }

    @Override
    protected void script() {
        this.boss.followPath(this.pathNow().to(1.0D, this.boss.base(), MotionPath.Ease.LINEAR).build());
        this.track(this.victim);
        this.at(AIM, this::aim);
        this.at(SWING_FROM, () -> this.sound(AntarchySoundEvents.KRAKEN_SPIN.get(), 2.4F, 0.95F));
        this.at(SWING_FROM + SPLASH, this::splash);
        this.at(SWING_FROM + LOW_FROM, this::lowArm);
    }

    private void aim() {
        Vec3 feet = this.boss.base();
        float yaw;
        if (this.fight.canHit(this.victim) && this.victim.isFallFlying()) {
            yaw = this.flyerPass(AIM).yaw();
        } else {
            Vec3 target = this.fight.canHit(this.victim) ? this.victim.position() : feet.add(KrakenFight.ahead(this.boss.facingYaw()).scale(15.0D));
            yaw = KrakenArms.yawToPass(this.clip, SMASH, feet, target);
        }
        this.face(yaw);
        this.boss.turnTo(yaw, 360.0F);
        Vec3 ahead = KrakenFight.ahead(yaw);
        MotionPath.Builder path = MotionPath.from(this.tick(SWING_FROM + LEAN[0][0]), feet);
        double start = this.tick(SWING_FROM + LEAN[0][0]);
        for (double[] key : LEAN) {
            Vec3 at = feet.add(ahead.x * key[1], key[2], ahead.z * key[1]);
            path.to(this.tick(SWING_FROM + key[0]) - start, at, MotionPath.Ease.SMOOTH);
        }
        this.boss.followPath(path.build());
    }

    private KrakenArms.Pass flyerPass(double time) {
        Vec3 feet = this.boss.base();
        double ticksPerSecond = KrakenFight.TICKS / this.speed();
        float yaw = KrakenFight.yawTo(feet, this.victim.position());
        KrakenArms.Pass pass = null;
        for (int round = 0; round < 2; round++) {
            Vec3 ahead = KrakenFight.ahead(yaw);
            pass = KrakenArms.pass(this.clip, HIT_FROM - SWING_FROM, HIT_TO - SWING_FROM, seconds -> {
                double[] lean = leanAt(seconds);
                Vec3 body = feet.add(ahead.x * lean[0], lean[1], ahead.z * lean[0]);
                return this.fight.lead(this.victim, (SWING_FROM + seconds - time) * ticksPerSecond).subtract(body);
            });
            yaw = pass.yaw();
        }
        return pass;
    }

    private static double[] leanAt(double seconds) {
        for (int i = 1; i < LEAN.length; i++) {
            if (seconds <= LEAN[i][0]) {
                double f = (seconds - LEAN[i - 1][0]) / (LEAN[i][0] - LEAN[i - 1][0]);
                return new double[]{LEAN[i - 1][1] + (LEAN[i][1] - LEAN[i - 1][1]) * f, LEAN[i - 1][2] + (LEAN[i][2] - LEAN[i - 1][2]) * f};
            }
        }
        return new double[]{0.0D, 0.0D};
    }

    @Override
    protected void everyTick(long now) {
        this.ring(now);
        double time = this.time();
        if (time < HIT_FROM || time > HIT_TO) {
            return;
        }
        Vec3[] arm = KrakenArms.world(this.clip, time - SWING_FROM, this.boss.position(), this.boss.facingYaw());
        AABB area = new AABB(arm[1], arm[1]);
        for (Vec3 point : arm) {
            area = area.minmax(new AABB(point, point));
        }
        for (LivingEntity entity : this.fight.level().getEntitiesOfClass(LivingEntity.class, area.inflate(RADIUS + 2.0D), this.fight::canHit)) {
            if (this.struck.contains(entity.getUUID()) || !touches(arm, entity, RADIUS + PADDING, 1)) {
                continue;
            }
            this.struck.add(entity.getUUID());
            this.fight.hit(entity, DAMAGE, this.boss.base(), KNOCKBACK, LIFT);
        }
    }

    static boolean touches(Vec3[] arm, LivingEntity entity, double reach, int from) {
        double half = entity.getBbWidth() * 0.5D;
        for (double up : new double[]{0.1D, entity.getBbHeight() * 0.5D, entity.getBbHeight() - 0.1D}) {
            if (KrakenArms.distance(arm, entity.position().add(0.0D, up, 0.0D), from) < reach + half) {
                return true;
            }
        }
        return false;
    }

    private void splash() {
        Vec3 hand = KrakenArms.world(this.clip, SPLASH, this.boss.position(), this.boss.facingYaw())[KrakenArms.HAND];
        Vec3 water = this.fight.site().onSea(hand);
        KrakenEffects.splash(this.fight.level(), this.boss, water, 5.0D);
        this.soundAt(water, SoundEvents.GENERIC_SPLASH, 3.0F, 0.55F);
        this.boss.shake(0.35F, 8);
        if (this.boss.isGlimmerEcho()) {
            this.ringCenter = this.fight.aloft() ? hand : water;
            this.ringFrom = this.fight.now() + Math.round(RING_DELAY * KrakenFight.TICKS);
            this.until(Math.max(LENGTH, SWING_FROM + SPLASH + RING_SECONDS * this.speed()));
            this.soundAt(this.ringCenter, SoundEvents.AMETHYST_BLOCK_RESONATE, 2.5F, 0.6F);
        }
    }

    private void ring(long now) {
        Vec3 center = this.ringCenter;
        if (center == null || now < this.ringFrom) {
            return;
        }
        double radius = RING_START + RING_SPEED * (now - this.ringFrom) / KrakenFight.TICKS;
        if (radius > RING_RADIUS) {
            this.ringCenter = null;
            return;
        }
        if ((now - this.ringFrom) % 2L == 0L) {
            GlimmerEchoes.ring(this.fight.level(), center, radius, RING_POINTS);
        }
        AABB area = AABB.ofSize(center, radius * 2.0D + 4.0D, RING_HEIGHT * 2.0D + 4.0D, radius * 2.0D + 4.0D);
        for (LivingEntity entity : this.fight.level().getEntitiesOfClass(LivingEntity.class, area, this.fight::canHit)) {
            double half = entity.getBbWidth() * 0.5D;
            double flat = Math.hypot(entity.getX() - center.x, entity.getZ() - center.z);
            double middle = entity.getY() + entity.getBbHeight() * 0.5D;
            if (this.ringStruck.contains(entity.getUUID()) || Math.abs(flat - radius) > RING_WIDTH + half
                    || Math.abs(middle - center.y) > RING_HEIGHT + entity.getBbHeight() * 0.5D) {
                continue;
            }
            this.ringStruck.add(entity.getUUID());
            this.fight.hit(entity, RING_DAMAGE, center, KNOCKBACK, LIFT);
        }
    }

    private void lowArm() {
        Vec3 hand = KrakenArms.world(this.clip, LOW_FROM, this.boss.position(), this.boss.facingYaw())[KrakenArms.HAND];
        KrakenLimb.reach(this.fight, hand, LOW_SECONDS);
    }
}
