package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.MotionPath;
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
    static final double GRIP = 1.5D;
    static final double GRIP_LAND = SWING_FROM + GRIP;
    static final double GRIP_HOLD = 3.0D;
    static final double GRIP_LET_GO = GRIP_LAND + GRIP_HOLD;
    static final double LET_GO = 0.55D;
    static final double GRIP_LENGTH = GRIP_LET_GO + LET_GO + 0.3D;
    private static final double SEA_SWING = 26.0D;
    private static final double SKY_SWING = 60.0D;
    private static final int WRIST = 5;
    private static final int GRIP_KEY_TICKS = 2;
    private static final double AIM = TURN - 0.33D;
    private static final double SMASH = 1.55D;
    private static final double SPLASH = 1.6D;
    private static final double SHORTEST = 6.0D;
    private static final double LONGEST = 21.5D;
    private static final double RADIUS = 1.3D;
    private static final double PADDING = 0.4D;
    private static final double FLYER_SLACK = 1.5D;
    private static final float DAMAGE = 1.0F;
    private static final double KNOCKBACK = 1.1D;
    private static final double LIFT = 0.35D;
    private static final double LEAD_LIMIT = 5.0D;
    private static final double ON_WATER = 3.0D;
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
    private final boolean grip;
    private final double swing;
    private final Set<UUID> struck = new HashSet<>();
    private final Set<UUID> ringStruck = new HashSet<>();
    private float gripYaw;
    private long gripFrom;
    private int gripTicks = 1;
    @Nullable
    private Vec3 ringCenter;
    private long ringFrom;
    @Nullable
    private KrakenWave wave;

    ArmLashAttack(KrakenFight fight, LivingEntity victim, boolean grip) {
        super(fight);
        this.victim = victim;
        this.left = fight.random().nextBoolean();
        this.clip = this.left ? KrakenArms.Clip.SWING_LEFT : KrakenArms.Clip.SWING_RIGHT;
        this.grip = grip && !victim.isFallFlying();
        this.swing = (fight.aloft() ? SKY_SWING : SEA_SWING) * (fight.random().nextBoolean() ? 1.0D : -1.0D);
    }

    @Override
    protected KrakenAction action() {
        if (this.grip) {
            return this.left ? KrakenAction.GRIP_LEFT : KrakenAction.GRIP_RIGHT;
        }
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
        if (this.grip) {
            this.at(GRIP_LAND, this::grip);
            this.at(GRIP_LAND + 0.95D, this::creak);
            this.at(GRIP_LAND + 2.05D, this::creak);
            this.at(GRIP_LET_GO, () -> this.sound(SoundEvents.GENERIC_SPLASH, 2.0F, 0.7F));
            return;
        }
        this.at(SWING_FROM + SPLASH, this::splash);
    }

    private void aim() {
        Vec3 feet = this.boss.base();
        float yaw;
        if (this.fight.canHit(this.victim) && this.victim.isFallFlying()) {
            yaw = this.flyerPass(AIM).yaw();
        } else {
            Vec3 target = this.fight.canHit(this.victim) ? this.swimmerAhead() : feet.add(KrakenFight.ahead(this.boss.facingYaw()).scale(15.0D));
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

    private Vec3 swimmerAhead() {
        Vec3 at = this.victim.position();
        if (this.fight.aloft()) {
            return at;
        }
        Vec3 swum = KrakenFight.flat(this.fight.motionOf(this.victim)).scale(this.ticksBetween(AIM, SWING_FROM + SMASH));
        return at.add(swum.length() > LEAD_LIMIT ? swum.normalize().scale(LEAD_LIMIT) : swum);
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
        if (this.wave != null && this.wave.tick(now)) {
            this.wave = null;
        }
        double time = this.time();
        if (time < HIT_FROM || time > (this.grip ? GRIP_LAND : HIT_TO)) {
            if (this.grip && time >= GRIP_LAND && time < GRIP_LET_GO) {
                this.holdOn();
            }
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

    private void makeWave(double seconds) {
        if (this.fight.aloft()) {
            return;
        }
        Vec3[] arm = KrakenArms.world(this.clip, seconds, this.boss.position(), this.boss.facingYaw());
        double surface = this.fight.site().seaY();
        Vec3 center = arm[KrakenArms.HAND];
        double nearest = Double.MAX_VALUE;
        for (int i = 1; i <= KrakenArms.HAND; i++) {
            double gap = KrakenFight.flat(arm[i].subtract(this.victim.position())).length();
            if (arm[i].y < surface + ON_WATER && gap < nearest) {
                nearest = gap;
                center = arm[i];
            }
        }
        this.wave = new KrakenWave(this.fight, this.fight.site().onSea(center), this.boss.isGlimmerEcho() ? this.ringStruck : this.struck);
    }

    private void splash() {
        Vec3 hand = KrakenArms.world(this.clip, SPLASH, this.boss.position(), this.boss.facingYaw())[KrakenArms.HAND];
        Vec3 water = this.fight.site().onSea(hand);
        this.makeWave(SPLASH);
        this.until(Math.max(LENGTH, SWING_FROM + SPLASH + KrakenWave.SECONDS * this.speed() + 0.1D));
        if (this.fight.aloft()) {
            KrakenEffects.splash(this.fight.level(), water, 5.0D);
        } else {
            KrakenEffects.impact(this.fight.level(), water, 1.2F);
        }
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

    private void grip() {
        this.makeWave(GRIP);
        float yaw = this.boss.facingYaw();
        Vec3[] arm = KrakenArms.world(this.clip, GRIP, this.boss.position(), yaw);
        Vec3 wrist = arm[WRIST];
        Vec3 hand = arm[KrakenArms.HAND];
        Vec3 local = KrakenArms.local(this.clip, GRIP)[WRIST];
        int ticks = this.span(GRIP_HOLD);
        long now = this.fight.now();
        MotionPath.Builder path = MotionPath.from(now, this.feetFor(wrist, local, yaw, now));
        for (int k = GRIP_KEY_TICKS; k <= ticks; k += GRIP_KEY_TICKS) {
            float turned = this.swungYaw(yaw, k / (double) ticks);
            path.to(k, this.feetFor(wrist, local, turned, now + k), MotionPath.Ease.LINEAR);
        }
        this.boss.followPath(path.build());
        this.gripYaw = yaw;
        this.gripFrom = now;
        this.gripTicks = ticks;
        KrakenLimb.reach(this.fight, hand, ticks / KrakenFight.TICKS);
        KrakenEffects.grip(this.fight.level(), hand);
        this.soundAt(hand, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 3.0F, 0.55F);
        this.soundAt(hand, AntarchySoundEvents.KRAKEN_ATTACK.get(), 2.0F, 0.8F);
        this.boss.shake(0.35F, 8);
    }

    private void holdOn() {
        double f = Math.min(1.0D, (this.fight.now() - this.gripFrom) / (double) this.gripTicks);
        this.face(this.swungYaw(this.gripYaw, f));
    }

    private float swungYaw(float from, double f) {
        double eased = f * f * (3.0D - 2.0D * f);
        return (float) (from + this.swing * eased);
    }

    private Vec3 feetFor(Vec3 wrist, Vec3 local, float yaw, long tick) {
        Vec3 offset = KrakenArms.place(local, Vec3.ZERO, yaw);
        return wrist.subtract(offset).subtract(KrakenMotion.sway(tick, yaw));
    }

    private void creak() {
        this.sound(SoundEvents.HONEY_BLOCK_SLIDE, 2.5F, 0.5F);
    }
}
