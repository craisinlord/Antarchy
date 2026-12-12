package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
    private static final double LAP = 12.0D;
    private static final int LAPS = 3;
    private static final double HUSH = 2.0D;
    private static final double SURFACING = 2.6D;
    private static final double SHORT_WAIT = 8.0D;
    private static final double LONGEST = 600.0D;
    private static final double WALL = 26.0D;
    private static final double MIDDLE = 5.0D;
    private static final double RING_SLACK = 3.0D;
    private static final double RING_HEIGHT = 6.0D;
    private static final int OUTSIDE_TICKS = 100;
    private static final int SHUT_OUT_TICKS = 160;
    private static final float[] SPIN = {0.29F, 0.36F, 0.42F};
    private static final float[] PULL = {1.7F, 2.0F, 2.4F};
    private static final int[] PIPES = {0, 4, 6};
    private static final double[] PIPE_TURN = {0.0D, 0.12D, 0.16D};
    private static final double PIPE_LEAD = 1.6D;
    private static final double PIPE_FIRST = 0.4D;
    private static final double PIPE_PADDING = 0.4D;
    private static final double PIPE_BELOW = 3.0D;
    private static final int PIPE_COOLDOWN = 20;
    private static final float PIPE_SHARE = 0.3F;
    private static final float MIDDLE_SHARE = 0.5F;
    private static final double THROW_OUT = 1.5D;
    private static final double THROW_UP = 0.7D;
    private static final int[] HEARTBEAT = {30, 20, 12};
    private static final int BOLT_TICKS = 50;
    private static final int STORM_TICKS = 6000;
    private static final double EMERGE_DEPTH = -40.0D;
    private static final double OVERSHOOT = 5.0D;

    private final BlockPos altar;
    private final int ink;
    @Nullable
    private final UUID summoner;
    private final boolean whirlpool;
    private final Map<UUID, Integer> riders = new HashMap<>();
    private final Map<Long, Long> pipeHits = new HashMap<>();
    private Vec3 middle = Vec3.ZERO;
    private Phase phase = Phase.OFFERING;
    private long phaseStart;
    private int lap;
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
        this.narrate("begin");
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
                this.heartbeat(now, HEARTBEAT[0], 0.6F);
                double wait = this.whirlpool ? OFFERING : SHORT_WAIT;
                if (seconds >= wait) {
                    if (this.whirlpool) {
                        this.startWhirl(now);
                    } else {
                        this.enter(Phase.HUSH, now);
                    }
                }
            }
            case LAPS -> this.tickLaps(now, seconds);
            case HUSH -> {
                if (seconds >= HUSH) {
                    this.emerge(now);
                }
            }
            case SURFACING -> {
                if (seconds >= SURFACING) {
                    this.finishNow();
                }
            }
        }
    }

    private void startWhirl(long now) {
        KrakenWater.Whirl whirl = new KrakenWater.Whirl(this.middle, WALL, now);
        this.boss.water().setWhirl(whirl);
        this.narrate("answer");
        this.soundAt(this.middle, SoundEvents.ELDER_GUARDIAN_CURSE, 4.0F, 0.5F);
        this.enter(Phase.LAPS, now);
        this.beginLap(0, now);
    }

    private void beginLap(int lap, long now) {
        this.lap = lap;
        this.phaseStart = now;
        this.pipeHits.clear();
        KrakenWater.Whirl whirl = this.boss.water().whirl();
        if (whirl == null) {
            return;
        }
        whirl.drive(SPIN[lap], PULL[lap]);
        whirl.clearPipes();
        int pipes = PIPES[lap];
        long from = now + Math.round(PIPE_LEAD * KrakenFight.TICKS) - KrakenWater.Whirl.PIPE_TELL_TICKS;
        long to = now + Math.round(LAP * KrakenFight.TICKS);
        for (int i = 0; i < pipes; i++) {
            double angle = i * Mth.TWO_PI / pipes + PIPE_FIRST;
            whirl.addPipe(angle, i % 2 == 0 ? -1 : 1, PIPE_TURN[lap], Math.max(now, from), to);
        }
        this.boss.waterChanged();
        if (lap == 1) {
            this.narrate("spouts");
        } else if (lap == 2) {
            this.narrate("turn");
        }
    }

    private void tickLaps(long now, double seconds) {
        KrakenWater.Whirl whirl = this.boss.water().whirl();
        if (whirl == null) {
            this.fail();
            return;
        }
        this.heartbeat(now, HEARTBEAT[this.lap], 0.6F + this.lap * 0.15F);
        if (now % 15L == 0L) {
            this.soundAt(this.middle, SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE, 4.0F + this.lap, 0.55F);
        }
        if (now >= this.nextBolt) {
            this.nextBolt = now + BOLT_TICKS - this.lap * 10L;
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
                this.spitOut(player, now);
                return;
            }
            this.pipes(whirl, player, now);
        }
        if (seconds >= LAP) {
            if (this.lap + 1 < LAPS) {
                this.beginLap(this.lap + 1, now);
            } else {
                whirl.clearPipes();
                whirl.calmFrom(now);
                this.boss.waterChanged();
                this.enter(Phase.HUSH, now);
            }
        }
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

    private void spitOut(Player player, long now) {
        player.invulnerableTime = 0;
        this.fight.hit(player, MIDDLE_SHARE, this.middle, 0.0D, 0.0D);
        Vec3 away = KrakenFight.flat(player.position().subtract(this.middle));
        away = away.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : away.normalize();
        player.setDeltaMovement(away.x * THROW_OUT, THROW_UP, away.z * THROW_OUT);
        player.hurtMarked = true;
        KrakenEffects.splash(this.fight.level(), this.boss, this.middle, 4.0D);
        this.soundAt(this.middle, SoundEvents.GENERIC_SPLASH, 3.0F, 0.5F);
        this.narrate("spat");
        this.beginLap(this.lap, now);
    }

    private void pipes(KrakenWater.Whirl whirl, Player player, long now) {
        List<KrakenWater.Whirl.Pipe> pipes = whirl.pipes();
        for (int i = 0; i < pipes.size(); i++) {
            KrakenWater.Whirl.Pipe pipe = pipes.get(i);
            if (!pipe.harmful(now)) {
                continue;
            }
            Vec3 at = whirl.pipeAt(pipe, now);
            Vec3 bottom = new Vec3(at.x, this.middle.y - PIPE_BELOW, at.z);
            Vec3 top = new Vec3(at.x, this.middle.y + KrakenWater.Whirl.WALL_HEIGHT, at.z);
            if (!ArmLashAttack.touches(new Vec3[]{bottom, top}, player, KrakenWater.Whirl.PIPE_RADIUS + PIPE_PADDING, 0)) {
                continue;
            }
            long key = player.getUUID().getLeastSignificantBits() * 31L + i;
            if (now < this.pipeHits.getOrDefault(key, Long.MIN_VALUE)) {
                continue;
            }
            this.pipeHits.put(key, now + PIPE_COOLDOWN);
            this.fight.hit(player, PIPE_SHARE, at, 0.8D, 0.6D);
            KrakenEffects.splash(this.fight.level(), this.boss, new Vec3(at.x, this.middle.y, at.z), 2.0D);
        }
    }

    private void enter(Phase phase, long now) {
        this.phase = phase;
        this.phaseStart = now;
        if (phase == Phase.HUSH) {
            this.narrate("hush");
            KrakenEffects.weather(this.fight.level(), STORM_TICKS, 0, false, false);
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
        Component title = Component.translatable("message.antarchy.kraken_ritual.title").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.BOLD);
        for (Player player : this.fight.level().players()) {
            if (player instanceof ServerPlayer serverPlayer && player.distanceToSqr(this.middle) < KrakenFight.FIGHT_RANGE * KrakenFight.FIGHT_RANGE * 4.0D) {
                serverPlayer.connection.send(new ClientboundSetTitlesAnimationPacket(5, 50, 20));
                serverPlayer.connection.send(new ClientboundSetTitleTextPacket(title));
            }
        }
        this.enter(Phase.SURFACING, now);
    }

    private void fail() {
        this.narrate("fizzle");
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
            return;
        }
        this.boss.water().setWhirl(null);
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

    private void narrate(String key) {
        Component message = Component.translatable("message.antarchy.kraken_ritual." + key).withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC);
        for (Player player : this.fight.level().players()) {
            if (player.distanceToSqr(this.middle) < KrakenFight.FIGHT_RANGE * KrakenFight.FIGHT_RANGE * 4.0D) {
                player.displayClientMessage(message, true);
            }
        }
    }

    private enum Phase {
        OFFERING,
        LAPS,
        HUSH,
        SURFACING
    }
}
