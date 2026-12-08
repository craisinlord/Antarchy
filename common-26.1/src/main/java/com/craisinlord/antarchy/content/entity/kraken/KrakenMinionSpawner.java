package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.MissileSquidEntity;
import com.craisinlord.antarchy.content.entity.OctopusBombEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class KrakenMinionSpawner {
    private static final int MINION_CAP = 12;
    private static final double MINION_COUNT_RANGE = 64.0D;
    private static final int GLIMMER_MINION_CAP_BONUS = 4;
    private static final int GLIMMER_EXTRA_MINIONS = 1;
    private final KrakenEntity kraken;

    KrakenMinionSpawner(KrakenEntity kraken) {
        this.kraken = kraken;
    }

    void tickPhaseTwoPressure(LivingEntity target) {
        if (!this.kraken.isPhaseTwo() || this.kraken.phaseSummonCooldown > 0) {
            return;
        }
        int room = this.minionRoom();
        if (room <= 0) {
            this.kraken.phaseSummonCooldown = this.kraken.scaledCooldown(40);
            return;
        }
        int extraMinions = this.kraken.isGlimmerEcho() ? GLIMMER_EXTRA_MINIONS : 0;
        this.spawnMinions(Math.min(room, 1 + this.kraken.getRandom().nextInt(2) + extraMinions), target);
        this.kraken.phaseSummonCooldown = this.kraken.scaledCooldown(90 + this.kraken.getRandom().nextInt(50));
    }

    int minionRoom() {
        int minionCap = this.kraken.isGlimmerEcho() ? MINION_CAP + GLIMMER_MINION_CAP_BONUS : MINION_CAP;
        return minionCap - this.countOwnedMinions();
    }

    private int countOwnedMinions() {
        AABB range = this.kraken.getBoundingBox().inflate(MINION_COUNT_RANGE);
        UUID owner = this.kraken.getUUID();
        return this.kraken.level().getEntitiesOfClass(OctopusBombEntity.class, range, bomb -> bomb.isAlive() && bomb.isOwnedByKraken(owner)).size()
                + this.kraken.level().getEntitiesOfClass(MissileSquidEntity.class, range, squid -> squid.isAlive() && squid.isOwnedByKraken(owner)).size();
    }

    void spawnMinions(int desiredCount, @Nullable LivingEntity currentTarget) {
        if (!(this.kraken.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        int spawned = 0;

        for (int attempt = 0; attempt < desiredCount * 4 && spawned < desiredCount; attempt++) {
            Vec3 spawnPos = this.findBombSpawnPos(currentTarget);
            boolean spawnBomb = this.kraken.getRandom().nextBoolean();

            if (spawnBomb) {
                OctopusBombEntity bomb = AntarchyObjects.OCTOPUS_BOMB.get().create(serverLevel, EntitySpawnReason.MOB_SUMMONED);
                if (bomb == null) {
                    continue;
                }
                bomb.snapTo(spawnPos.x, spawnPos.y, spawnPos.z, this.kraken.getYRot(), 0.0F);
                GlimmerEchoes.markSummon(this.kraken, bomb);
                bomb.setKrakenOwner(this.kraken.getUUID());
                bomb.applyConfiguredStats();
                serverLevel.addFreshEntity(bomb);
                bomb.launchAsProjectile(this.kraken, this.createBombLaunchVelocity(spawnPos, currentTarget));
                serverLevel.sendParticles(GlimmerEchoes.particle(this.kraken, ParticleTypes.BUBBLE), bomb.getX(), bomb.getY() + 0.4D, bomb.getZ(), 14, 0.3D, 0.25D, 0.3D, 0.03D);
            } else {
                MissileSquidEntity squid = AntarchyObjects.MISSILE_SQUID.get().create(serverLevel, EntitySpawnReason.MOB_SUMMONED);
                if (squid == null) {
                    continue;
                }
                squid.snapTo(spawnPos.x, spawnPos.y, spawnPos.z, this.kraken.getYRot(), 0.0F);
                GlimmerEchoes.markSummon(this.kraken, squid);
                squid.setKrakenOwner(this.kraken.getUUID());
                squid.setSpawnedByKraken(true);
                squid.setCanFly(true);
                serverLevel.addFreshEntity(squid);
                serverLevel.sendParticles(GlimmerEchoes.particle(this.kraken, ParticleTypes.BUBBLE), squid.getX(), squid.getY() + 0.4D, squid.getZ(), 14, 0.3D, 0.25D, 0.3D, 0.03D);
            }
            spawned++;
        }

        if (spawned > 0) {
            this.kraken.playSound(AntarchySoundEvents.KRAKEN_ROAR.get(), 1.8F, this.kraken.isPhaseTwo() ? 0.74F : 0.82F);
        }
    }

    private Vec3 findBombSpawnPos(@Nullable LivingEntity currentTarget) {
        Vec3 anchor = currentTarget != null ? currentTarget.position() : this.kraken.position();
        for (int attempt = 0; attempt < 18; attempt++) {
            double angle = this.kraken.getRandom().nextDouble() * Mth.TWO_PI;
            double radius = 7.0D + this.kraken.getRandom().nextDouble() * 8.0D;
            double height = 4.0D + this.kraken.getRandom().nextDouble() * (this.kraken.isPhaseTwo() ? 6.0D : 4.0D);
            BlockPos candidate = BlockPos.containing(
                    anchor.x + Math.cos(angle) * radius,
                    anchor.y + height,
                    anchor.z + Math.sin(angle) * radius
            );
            if (this.isOpenFlightSpace(candidate)) {
                return Vec3.atCenterOf(candidate);
            }
        }

        return this.kraken.position().add(0.0D, this.kraken.getBbHeight() * 0.6D, 0.0D);
    }

    private Vec3 createBombLaunchVelocity(Vec3 spawnPos, @Nullable LivingEntity currentTarget) {
        Vec3 aimPoint = currentTarget != null
                ? currentTarget.getEyePosition()
                : this.kraken.position().add(this.kraken.getViewVector(1.0F).scale(10.0D));
        Vec3 direction = aimPoint.subtract(spawnPos);
        if (direction.lengthSqr() < 1.0E-4D) {
            direction = this.kraken.getViewVector(1.0F);
        }

        Vec3 spread = new Vec3(
                (this.kraken.getRandom().nextDouble() - 0.5D) * 0.18D,
                (this.kraken.getRandom().nextDouble() - 0.5D) * 0.12D,
                (this.kraken.getRandom().nextDouble() - 0.5D) * 0.18D
        );
        return direction.normalize().scale(this.kraken.isPhaseTwo() ? 1.45D : 1.2D).add(spread);
    }

    private boolean isOpenFlightSpace(BlockPos candidate) {
        return (this.kraken.level().isEmptyBlock(candidate) || this.kraken.level().getFluidState(candidate).is(FluidTags.WATER))
                && (this.kraken.level().isEmptyBlock(candidate.above()) || this.kraken.level().getFluidState(candidate.above()).is(FluidTags.WATER));
    }
}
