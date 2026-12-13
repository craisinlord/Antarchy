package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.MotionPath;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class KrakenSummoning extends KrakenAttack {
    private static final double OFFERING = 2.0D;
    /** One spin of the whirlpool: about six seconds of current alone, then its squids and bombs. */
    private static final double CURRENT = 13.4D;
    private static final double HUSH = 1.75D;
    private static final double SURFACING = 2.6D;
    private static final double SHORT_WAIT = 8.0D;
    private static final double LONGEST = 600.0D;
    private static final double WALL = 26.0D;
    private static final double MIDDLE = 5.0D;
    private static final double RING_SLACK = 3.0D;
    private static final double RING_HEIGHT = 6.0D;
    private static final int OUTSIDE_TICKS = 100;
    private static final int SHUT_OUT_TICKS = 160;
    private static final float SPIN = 0.42F;
    private static final float PULL = 2.4F;
    /** {strike, seconds of warning, 0 squid or 1 bomb}, in seconds from when the whirlpool starts. One at a time. */
    private static final double[][] HAZARDS = {{7.2D, 1.1D, 0.0D}, {9.6D, 2.0D, 1.0D}, {11.0D, 1.1D, 0.0D}, {13.2D, 2.0D, 1.0D}};
    private static final double LEAP = 1.0D;
    private static final double SETTLE = 0.1D;
    private static final double HANG_OUT = 9.0D;
    private static final double HANG_SIDE = 3.0D;
    private static final double HANG_UP = 5.5D;
    private static final double OUT_OF_SEA = 3.0D;
    private static final double BOMB_SURFACES = 1.4D;
    private static final double BOMB_RADIUS = 4.0D;
    private static final double BOMB_FLOAT = 0.2D;
    private static final double THROW_OUT = 1.5D;
    private static final double THROW_UP = 0.7D;
    private static final int CALM_HEARTBEAT = 20;
    private static final int HAZARD_HEARTBEAT = 12;
    private static final int BOLT_TICKS = 50;
    private static final int STORM_TICKS = 6000;
    private static final double EMERGE_DEPTH = -40.0D;
    private static final double OVERSHOOT = 5.0D;
    private static final double SWELL_RADIUS = 11.0D;
    private static final double SWELL_HEIGHT = 7.0D;
    private static final double SWELL_FROM = 0.85D;
    private static final double SWELL_PEAK = 0.05D;
    private static final double SWELL_GONE = 0.2D;

    private final BlockPos altar;
    private final int ink;
    @Nullable
    private final UUID summoner;
    private final boolean whirlpool;
    private final Map<UUID, Integer> riders = new HashMap<>();
    private Vec3 middle = Vec3.ZERO;
    private Phase phase = Phase.OFFERING;
    private long phaseStart;
    private long whirlStart;
    private int hazard;
    private int picked;
    private int empty;
    private boolean ridden;
    private boolean settled;
    private long nextHeartbeat;
    private long nextBolt;

    KrakenSummoning(KrakenFight fight, BlockPos altar, int ink, @Nullable UUID summoner, boolean whirlpool) {
        super(fight);
        this.altar = altar;
        this.ink = ink;
        this.summoner = summoner;
        this.whirlpool = whirlpool;
    }

    @Override
    protected KrakenAction action() {
        return KrakenAction.NONE;
    }

    @Override
    protected double speed() {
        return 1.0D;
    }

    @Override
    protected void script() {
        this.until(LONGEST);
        KrakenSite site = this.fight.site();
        this.middle = new Vec3(this.altar.getX() + 0.5D, site.seaY(), this.altar.getZ() + 0.5D);
        this.boss.followPath(this.pathNow().to(1.0D, new Vec3(this.middle.x, site.sunk(this.middle.x, this.middle.z, EMERGE_DEPTH), this.middle.z), MotionPath.Ease.LINEAR).build());
        this.phaseStart = this.fight.now();
        this.soundAt(this.middle, SoundEvents.CONDUIT_ACTIVATE, 5.0F, 0.5F);
        this.soundAt(this.middle, SoundEvents.SQUID_SQUIRT, 3.0F, 0.5F);
        KrakenEffects.weather(this.fight.level(), 0, STORM_TICKS, true, true);
    }

    @Override
    protected void everyTick(long now) {
        double seconds = (now - this.phaseStart) / KrakenFight.TICKS;
        switch (this.phase) {
            case OFFERING -> {
                if (now % 2L == 0L) {
                    this.fight.level().sendParticles(ParticleTypes.SQUID_INK, this.altar.getX() + 0.5D, this.altar.getY() + 1.1D, this.altar.getZ() + 0.5D, 8, 0.35D, 0.2D, 0.35D, 0.12D);
                    this.fight.level().sendParticles(ParticleTypes.SQUID_INK, this.middle.x, this.middle.y, this.middle.z, 10, 1.0D + seconds * 2.0D, 0.1D, 1.0D + seconds * 2.0D, 0.02D);
                }
                this.heartbeat(now, CALM_HEARTBEAT, 0.6F);
                double wait = this.whirlpool ? OFFERING : SHORT_WAIT;
                if (seconds >= wait) {
                    if (this.whirlpool) {
                        this.startWhirl(now);
                    } else {
                        this.enter(Phase.HUSH, now);
                    }
                }
            }
            case WHIRL -> this.tickWhirl(now, seconds);
            case HUSH -> {
                if (seconds >= HUSH) {
                    this.emerge(now);
                }
            }
            case SURFACING -> {
                KrakenWater.Swell swell = this.boss.water().swell();
                if (swell != null && swell.over(now)) {
                    this.boss.water().setSwell(null);
                    this.boss.waterChanged();
                }
                if (seconds >= SURFACING) {
                    this.finishNow();
                }
            }
        }
    }

    private void startWhirl(long now) {
        KrakenWater.Whirl whirl = new KrakenWater.Whirl(this.middle, WALL, now);
        whirl.drive(SPIN, PULL);
        this.boss.water().setWhirl(whirl);
        this.boss.waterChanged();
        this.soundAt(this.middle, SoundEvents.ELDER_GUARDIAN_CURSE, 4.0F, 0.5F);
        this.whirlStart = now;
        this.enter(Phase.WHIRL, now);
    }

    private void tickWhirl(long now, double seconds) {
        KrakenWater.Whirl whirl = this.boss.water().whirl();
        if (whirl == null) {
            this.fail();
            return;
        }
        boolean hunted = seconds >= HAZARDS[0][0] - HAZARDS[0][1] - LEAP;
        this.heartbeat(now, hunted ? HAZARD_HEARTBEAT : CALM_HEARTBEAT, hunted ? 0.9F : 0.6F);
        if (now % 15L == 0L) {
            this.soundAt(this.middle, SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE, 5.0F, 0.55F);
        }
        if (now >= this.nextBolt) {
            this.nextBolt = now + BOLT_TICKS;
            double angle = this.fight.random().nextDouble() * Mth.TWO_PI;
            this.bolt(this.middle.add(Math.sin(angle) * (WALL + 14.0D), 0.0D, Math.cos(angle) * (WALL + 14.0D)));
        }
        if (!this.watchRiders(now)) {
            this.fail();
            return;
        }
        for (Player player : this.fight.players()) {
            if (!this.riders.containsKey(player.getUUID())) {
                continue;
            }
            player.setAirSupply(player.getMaxAirSupply());
            if (this.flatDistance(player) < MIDDLE) {
                this.throwOut(player);
            }
        }
        while (this.hazard < HAZARDS.length) {
            double[] next = HAZARDS[this.hazard];
            boolean squid = next[2] < 0.5D;
            double begins = next[0] - next[1] - (squid ? LEAP : BOMB_SURFACES);
            if (seconds < begins) {
                break;
            }
            this.hazard++;
            Player victim = this.pickRider();
            if (victim != null) {
                if (squid) {
                    this.squid(victim, next[0], next[1]);
                } else {
                    this.bomb(whirl, victim, next[0], next[1]);
                }
            }
        }
        if (seconds >= CURRENT) {
            whirl.calmFrom(now);
            this.boss.waterChanged();
            this.enter(Phase.HUSH, now);
        }
    }

    /** The riders take turns, so with several players each one gets something. */
    @Nullable
    private Player pickRider() {
        List<Player> riding = this.fight.players().stream().filter(player -> this.riders.containsKey(player.getUUID()) && this.fight.canHit(player)).toList();
        if (riding.isEmpty()) {
            return null;
        }
        return riding.get(this.picked++ % riding.size());
    }

    /** A Missile Squid leaps out of the water by the wall and points at where the current is carrying you. It won't turn. */
    private void squid(Player victim, double strike, double tell) {
        Vec3 me = victim.position();
        Vec3 out = KrakenFight.flat(me.subtract(this.middle));
        out = out.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : out.normalize();
        Vec3 side = new Vec3(out.z, 0.0D, -out.x);
        Vec3 hang = me.add(out.scale(HANG_OUT)).add(side.scale(HANG_SIDE)).add(0.0D, HANG_UP, 0.0D);
        Vec3 direction = me.subtract(hang).normalize();
        double seaY = this.fight.site().seaY();
        Vec3 start = new Vec3(hang.x - direction.x * 2.0D, Math.min(seaY - OUT_OF_SEA, hang.y - 9.0D), hang.z - direction.z * 2.0D);
        long fires = this.whirlTick(strike);
        long hangs = fires - Math.round((tell + SETTLE) * KrakenFight.TICKS);
        long leaves = hangs - Math.round((LEAP - SETTLE) * KrakenFight.TICKS);
        KrakenMissile.launch(this.fight, victim, start, hang, leaves, hangs, fires, true);
        KrakenEffects.splash(this.fight.level(), this.boss, new Vec3(hang.x, seaY, hang.z), 1.5D);
    }

    /** An Octopus Bomb bobs up right beside you and rides the current with you, then swells and bursts. */
    private void bomb(KrakenWater.Whirl whirl, Player victim, double strike, double tell) {
        Vec3 spot = new Vec3(victim.getX(), this.fight.site().seaY() - BOMB_FLOAT, victim.getZ());
        long surfaces = this.fight.now();
        KrakenBomb.drift(this.fight, spot, surfaces, this.whirlTick(strike - tell), this.whirlTick(strike), BOMB_RADIUS);
        KrakenEffects.splash(this.fight.level(), this.boss, spot, 1.0D);
        this.soundAt(spot, SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, 2.0F, 1.2F);
    }

    private long whirlTick(double seconds) {
        return this.whirlStart + Math.round(seconds * KrakenFight.TICKS);
    }

    private boolean watchRiders(long now) {
        for (Player player : this.fight.players()) {
            if (this.inRing(player)) {
                this.riders.put(player.getUUID(), 0);
            }
        }
        Iterator<Map.Entry<UUID, Integer>> iterator = this.riders.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Integer> rider = iterator.next();
            Player player = this.fight.level().getPlayerByUUID(rider.getKey());
            if (player == null || !player.isAlive() || player.isRemoved()) {
                iterator.remove();
                continue;
            }
            if (!this.inRing(player)) {
                int outside = rider.getValue() + 1;
                if (outside > OUTSIDE_TICKS) {
                    iterator.remove();
                } else {
                    rider.setValue(outside);
                }
            }
        }
        if (!this.riders.isEmpty()) {
            this.ridden = true;
            this.empty = 0;
            return true;
        }
        return !this.ridden && ++this.empty < SHUT_OUT_TICKS;
    }

    private boolean inRing(Player player) {
        return this.flatDistance(player) <= WALL + RING_SLACK && Math.abs(player.getY() - this.middle.y) <= RING_HEIGHT && this.fight.canHit(player);
    }

    private double flatDistance(Player player) {
        return KrakenFight.flat(player.position().subtract(this.middle)).length();
    }

    /** Pulled into the middle: thrown back out to the wall. It doesn't hurt. */
    private void throwOut(Player player) {
        Vec3 away = KrakenFight.flat(player.position().subtract(this.middle));
        away = away.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : away.normalize();
        player.setDeltaMovement(away.x * THROW_OUT, THROW_UP, away.z * THROW_OUT);
        player.hurtMarked = true;
        KrakenEffects.splash(this.fight.level(), this.boss, this.middle, 4.0D);
        this.soundAt(this.middle, SoundEvents.GENERIC_SPLASH, 3.0F, 0.5F);
    }

    private void enter(Phase phase, long now) {
        this.phase = phase;
        this.phaseStart = now;
        if (phase == Phase.HUSH) {
            KrakenEffects.weather(this.fight.level(), STORM_TICKS, 0, false, false);
            // the sea heaves up in a mound where it's about to break through
            this.boss.water().setSwell(new KrakenWater.Swell(this.middle, SWELL_RADIUS, SWELL_HEIGHT, now + Math.round((HUSH - SWELL_FROM) * KrakenFight.TICKS),
                    now + Math.round((HUSH - SWELL_PEAK) * KrakenFight.TICKS), now + Math.round((HUSH + SWELL_GONE) * KrakenFight.TICKS)));
            this.boss.waterChanged();
        }
    }

    private void emerge(long now) {
        this.boss.water().setWhirl(null);
        this.boss.waterChanged();
        this.boss.emerged();
        KrakenEffects.weather(this.fight.level(), 0, STORM_TICKS, true, true);
        this.fight.beginStage(KrakenStage.SEA);
        KrakenSite site = this.fight.site();
        double feet = site.seaFeet(this.middle.x, this.middle.z);
        Vec3 deep = new Vec3(this.middle.x, site.sunk(this.middle.x, this.middle.z, EMERGE_DEPTH), this.middle.z);
        this.boss.followPath(MotionPath.from(now, deep)
                .to(24.0D, new Vec3(this.middle.x, feet + OVERSHOOT, this.middle.z), MotionPath.Ease.OUT)
                .to(52.0D, new Vec3(this.middle.x, feet, this.middle.z), MotionPath.Ease.SMOOTH)
                .build());
        this.boss.startAction(KrakenAction.ROAR, now + 12L, 1.0F);
        Player target = this.summoner == null ? null : this.fight.level().getPlayerByUUID(this.summoner);
        if (target != null && this.fight.canHit(target)) {
            this.boss.setTarget(target);
            this.boss.turnTo(KrakenFight.yawTo(this.middle, target.position()), 360.0F);
        }
        this.soundAt(this.middle, AntarchySoundEvents.KRAKEN_SUMMON.get(), 8.0F, 1.0F);
        this.soundAt(this.middle, AntarchySoundEvents.KRAKEN_ROAR.get(), 8.0F, 0.8F);
        KrakenEffects.splash(this.fight.level(), this.boss, this.middle, 16.0D);
        KrakenEffects.bubbles(this.fight.level(), this.middle, 6.0D, 80);
        this.boss.shake(1.6F, 40);
        this.enter(Phase.SURFACING, now);
    }

    private void fail() {
        this.soundAt(this.middle, SoundEvents.FIRE_EXTINGUISH, 2.0F, 0.6F);
        this.finishNow();
        this.stop();
    }

    @Override
    protected void stop() {
        if (this.settled) {
            return;
        }
        this.settled = true;
        if (this.phase == Phase.SURFACING) {
            if (this.boss.water().swell() != null) {
                this.boss.water().setSwell(null);
                this.boss.waterChanged();
            }
            return;
        }
        this.boss.water().setWhirl(null);
        this.boss.water().setSwell(null);
        this.boss.waterChanged();
        this.boss.emerged();
        refund(this.fight.level(), this.altar, this.ink);
        if (!this.boss.isRemoved()) {
            this.boss.discard();
        }
    }

    static void refund(ServerLevel level, BlockPos altar, int ink) {
        if (ink > 0 && level.isLoaded(altar)) {
            Containers.dropItemStack(level, altar.getX() + 0.5D, altar.getY() + 1.0D, altar.getZ() + 0.5D, new ItemStack(Items.INK_SAC, ink));
        }
    }

    private void heartbeat(long now, int interval, float pitch) {
        if (now >= this.nextHeartbeat) {
            this.soundAt(this.middle, SoundEvents.WARDEN_HEARTBEAT, 6.0F, pitch);
            this.nextHeartbeat = now + interval;
        }
    }

    private void bolt(Vec3 at) {
        if (!this.fight.level().isLoaded(BlockPos.containing(at))) {
            return;
        }
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(this.fight.level());
        if (bolt != null) {
            Vec3 sea = this.fight.site().onSea(at);
            bolt.moveTo(sea.x, sea.y, sea.z);
            bolt.setVisualOnly(true);
            this.fight.level().addFreshEntity(bolt);
        }
    }

    private enum Phase {
        OFFERING,
        WHIRL,
        HUSH,
        SURFACING
    }
}
