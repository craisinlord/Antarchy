package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.damage.AntarchyDamageSources;
import com.craisinlord.antarchy.content.entity.kraken.KrakenEntity.MarkedStrike;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class KrakenStorm {
    private static final double GLIMMER_STRIKE_HEIGHT = 20.0D;
    private static final int STRIKE_TELEGRAPH_TICKS = 25;
    private static final int STRIKE_TELEGRAPH_TICKS_PHASE_TWO = 20;
    private static final double STRIKE_RADIUS = 3.0D;
    private static final double STRIKE_REACH_ABOVE = 64.0D;
    private static final int MAX_MARKED_STRIKES = 6;
    private static final int STRIKE_NO_SKY_RETRY_TICKS = 20;
    private static final int STORM_REFRESH_TICKS = 100;
    private static final int STORM_DURATION_TICKS = 300;
    private static final Map<ServerLevel, Set<UUID>> STORM_HOLDERS = new WeakHashMap<>();
    private final KrakenEntity kraken;

    KrakenStorm(KrakenEntity kraken) {
        this.kraken = kraken;
    }

    void tickLightning(@Nullable LivingEntity target) {
        if (!(this.kraken.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        if (this.kraken.stormActive && --this.kraken.lightningAmbientCooldown <= 0) {
            this.kraken.lightningAmbientCooldown = this.kraken.scaledCooldown(this.kraken.isPhaseTwo() ? 35 + this.kraken.getRandom().nextInt(35) : 80 + this.kraken.getRandom().nextInt(80));
            int ambientBolts = this.kraken.isPhaseTwo() ? 4 : 2;
            for (int i = 0; i < ambientBolts; i++) {
                Vec3 strikePos = this.getRandomStormStrikePos(serverLevel);
                if (serverLevel.hasChunkAt(BlockPos.containing(strikePos))) {
                    this.spawnVisualLightning(serverLevel, strikePos);
                }
            }
        }

        this.tickMarkedStrikes(serverLevel);

        if (target != null) {
            if (--this.kraken.lightningStrikeCooldown <= 0) {
                if (serverLevel.canSeeSky(target.blockPosition().above())) {
                    this.kraken.lightningStrikeCooldown = this.kraken.scaledCooldown(this.kraken.isPhaseTwo() ? 40 + this.kraken.getRandom().nextInt(30) : 60 + this.kraken.getRandom().nextInt(80));
                    this.markStrikes(serverLevel, target);
                } else {
                    this.kraken.lightningStrikeCooldown = STRIKE_NO_SKY_RETRY_TICKS;
                }
            }
        } else {
            this.kraken.lightningStrikeCooldown = Math.max(this.kraken.lightningStrikeCooldown, this.kraken.scaledCooldown(this.kraken.isPhaseTwo() ? 30 : 60));
        }
    }

    private void markStrikes(ServerLevel serverLevel, LivingEntity target) {
        int telegraph = this.kraken.isPhaseTwo() ? STRIKE_TELEGRAPH_TICKS_PHASE_TWO : STRIKE_TELEGRAPH_TICKS;
        this.addMarkedStrike(serverLevel, target.getX(), target.getZ(), telegraph);
        if (!this.kraken.isPhaseTwo()) {
            return;
        }
        Vec3 lead = target.getDeltaMovement().multiply(telegraph, 0.0D, telegraph);
        this.addMarkedStrike(serverLevel, target.getX() + lead.x, target.getZ() + lead.z, telegraph);
        double angle = this.kraken.getRandom().nextDouble() * Mth.TWO_PI;
        double distance = 6.0D + this.kraken.getRandom().nextDouble() * 4.0D;
        this.addMarkedStrike(serverLevel, target.getX() + Math.cos(angle) * distance, target.getZ() + Math.sin(angle) * distance, telegraph);
        this.kraken.playSound(SoundEvents.RESPAWN_ANCHOR_CHARGE, 2.0F, 1.2F);
    }

    private void addMarkedStrike(ServerLevel serverLevel, double x, double z, int telegraph) {
        BlockPos column = BlockPos.containing(x, this.kraken.getY(), z);
        if (this.kraken.markedStrikes.size() >= MAX_MARKED_STRIKES || !serverLevel.hasChunkAt(column)) {
            return;
        }
        int y = serverLevel.getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ());
        Vec3 position = new Vec3(x, y, z);
        this.kraken.markedStrikes.add(new MarkedStrike(position, telegraph));
        serverLevel.playSound(null, x, y, z, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.HOSTILE, 1.5F, 1.6F);
    }

    private void tickMarkedStrikes(ServerLevel serverLevel) {
        Iterator<MarkedStrike> strikes = this.kraken.markedStrikes.iterator();
        while (strikes.hasNext()) {
            MarkedStrike strike = strikes.next();
            if (strike.ticks % 5 == 0) {
                if (this.kraken.isGlimmerEcho()) {
                    GlimmerEchoes.ring(serverLevel, strike.position, STRIKE_RADIUS, 16);
                } else {
                    this.kraken.sendRing(serverLevel, strike.position, STRIKE_RADIUS, ParticleTypes.ELECTRIC_SPARK);
                }
            }
            if (--strike.ticks <= 0) {
                this.resolveMarkedStrike(serverLevel, strike.position);
                strikes.remove();
            }
        }
    }

    private void resolveMarkedStrike(ServerLevel serverLevel, Vec3 position) {
        this.spawnVisualLightning(serverLevel, position);
        AABB column = new AABB(position.x - STRIKE_RADIUS, position.y - 2.0D, position.z - STRIKE_RADIUS,
                position.x + STRIKE_RADIUS, position.y + STRIKE_REACH_ABOVE, position.z + STRIKE_RADIUS);
        double radiusSqr = STRIKE_RADIUS * STRIKE_RADIUS;
        float damage = (this.kraken.isPhaseTwo() ? 12.0F : AntarchySettings.krakenLightningDamagePhaseOne()) * this.kraken.glimmerEchoDamageMultiplier();
        for (LivingEntity victim : serverLevel.getEntitiesOfClass(LivingEntity.class, column, this.kraken::isStrikeCandidate)) {
            double dx = victim.getX() - position.x;
            double dz = victim.getZ() - position.z;
            if (dx * dx + dz * dz <= radiusSqr && serverLevel.canSeeSky(victim.blockPosition().above())) {
                victim.hurtServer(serverLevel, AntarchyDamageSources.krakenLightning(serverLevel, this.kraken), damage);
            }
        }
    }

    void tickStormOwnership(LivingEntity target) {
        if (target instanceof Player && (!this.kraken.stormActive || this.kraken.tickCount % STORM_REFRESH_TICKS == 0)) {
            this.setKrakenStormActive(true);
        }
    }

    private void setKrakenStormActive(boolean active) {
        if (!(this.kraken.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        if (active) {
            this.kraken.stormActive = true;
            STORM_HOLDERS.computeIfAbsent(serverLevel, level -> new HashSet<>()).add(this.kraken.getUUID());
            serverLevel.getServer().setWeatherParameters(0, STORM_DURATION_TICKS, true, true);
            return;
        }

        if (this.kraken.stormActive) {
            this.kraken.stormActive = false;
            Set<UUID> holders = STORM_HOLDERS.get(serverLevel);
            if (holders != null) {
                holders.remove(this.kraken.getUUID());
                holders.removeIf(holder -> serverLevel.getEntity(holder) == null);
                if (holders.isEmpty()) {
                    STORM_HOLDERS.remove(serverLevel);
                }
            }
        }
    }

    void clearKrakenStorm() {
        this.setKrakenStormActive(false);
    }

    private Vec3 getRandomStormStrikePos(ServerLevel serverLevel) {
        double lx = this.kraken.getX() + (this.kraken.getRandom().nextDouble() - 0.5D) * 56.0D;
        double lz = this.kraken.getZ() + (this.kraken.getRandom().nextDouble() - 0.5D) * 56.0D;
        int ly = serverLevel.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(lx), Mth.floor(lz));
        return new Vec3(lx, ly, lz);
    }

    private void spawnVisualLightning(ServerLevel serverLevel, Vec3 strikePos) {
        if (this.kraken.isGlimmerEcho()) {
            this.spawnGlimmerStrike(serverLevel, strikePos);
            return;
        }

        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(serverLevel, EntitySpawnReason.TRIGGERED);
        if (bolt == null) {
            return;
        }

        bolt.snapTo(strikePos.x, strikePos.y, strikePos.z);
        bolt.setVisualOnly(true);
        serverLevel.addFreshEntity(bolt);
    }

    private void spawnGlimmerStrike(ServerLevel serverLevel, Vec3 strikePos) {
        GlimmerEchoes.column(serverLevel, strikePos, GLIMMER_STRIKE_HEIGHT, 60);
        GlimmerEchoes.burst(serverLevel, strikePos.add(0.0D, GLIMMER_STRIKE_HEIGHT, 0.0D), 1.5D, 20);
        GlimmerEchoes.burst(serverLevel, strikePos.add(0.0D, 0.5D, 0.0D), 1.2D, 36);
        serverLevel.playSound(null, strikePos.x, strikePos.y, strikePos.z,
                SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 4.0F, 1.3F + this.kraken.getRandom().nextFloat() * 0.2F);
        serverLevel.playSound(null, strikePos.x, strikePos.y, strikePos.z,
                SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 1.5F, 0.7F);
    }
}
