package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class EmperorScorpionSummons {
    private final EmperorScorpionEntity emperor;

    EmperorScorpionSummons(EmperorScorpionEntity emperor) {
        this.emperor = emperor;
    }

    int countOwnedNearbyScorpionMinions() {
        UUID ownerId = this.emperor.getUUID();
        return this.emperor.level().getEntitiesOfClass(
                ScorpionEntity.class,
                this.emperor.getBoundingBox().inflate(EmperorScorpionEntity.NEARBY_SCORPION_CHECK_RADIUS),
                scorpion -> scorpion.isAlive() && scorpion.isSummonedFor(ownerId)
        ).size();
    }

    boolean summonScorpionMinion() {
        if (!(this.emperor.level() instanceof ServerLevel serverLevel)) {
            return false;
        }

        ScorpionEntity scorpion = AntarchyObjects.SCORPION.get().create(serverLevel, EntitySpawnReason.MOB_SUMMONED);
        if (scorpion == null) {
            return false;
        }

        BlockPos spawnPos = this.findSummonSpawnPos(scorpion);
        if (spawnPos == null) {
            scorpion.discard();
            return false;
        }
        Vec3 spawnCenter = Vec3.atCenterOf(spawnPos);
        scorpion.snapTo(spawnCenter.x, spawnCenter.y, spawnCenter.z, this.emperor.getRandom().nextFloat() * 360.0F, 0.0F);
        GlimmerEchoes.markSummon(this.emperor, scorpion);
        scorpion.finalizeSpawn(serverLevel, serverLevel.getCurrentDifficultyAt(spawnPos), EntitySpawnReason.MOB_SUMMONED, null);
        scorpion.setPersistenceRequired();
        scorpion.setSummonOwner(this.emperor.getUUID());
        if (this.emperor.getTarget() instanceof LivingEntity target) {
            scorpion.setTarget(target);
        }
        serverLevel.addFreshEntity(scorpion);
        this.emperor.summonedScorpionIds.add(scorpion.getUUID());
        serverLevel.sendParticles(GlimmerEchoes.particle(this.emperor, ParticleTypes.POOF), spawnCenter.x, spawnCenter.y, spawnCenter.z, 12, 0.5D, 0.3D, 0.5D, 0.02D);
        this.emperor.playSound(AntarchySoundEvents.EMPEROR_SCORPION_ROAR.get(), 0.8F, 1.3F);
        return true;
    }

    @Nullable
    private BlockPos findSummonSpawnPos(ScorpionEntity scorpion) {
        GravityDirection direction = GravityApi.getGravityDirection(this.emperor);
        LivingEntity target = this.emperor.getTarget();
        Vec3[] anchors = target != null ? new Vec3[]{target.position(), this.emperor.position()} : new Vec3[]{this.emperor.position()};
        for (Vec3 anchor : anchors) {
            for (int attempt = 0; attempt < 4; attempt++) {
                Vec3 localRing = Vec3.directionFromRotation(0.0F, this.emperor.getRandom().nextFloat() * 360.0F)
                        .scale(2.75D + this.emperor.getRandom().nextDouble() * 1.75D);
                BlockPos found = this.findSummonFloor(scorpion, anchor.add(GravityRotationUtil.vecPlayerToWorld(localRing, direction)));
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    @Nullable
    private BlockPos findSummonFloor(ScorpionEntity scorpion, Vec3 center) {
        BlockPos base = BlockPos.containing(center);
        if (!this.emperor.level().hasChunkAt(base)) {
            return null;
        }
        Direction gravityDown = GravityRotationUtil.getGravityDownDirection(this.emperor);
        Direction gravityUp = gravityDown.getOpposite();
        for (int step = -2; step <= 2; step++) {
            BlockPos candidate = base.relative(gravityUp, step);
            BlockPos support = candidate.relative(gravityDown);
            if (this.emperor.level().isEmptyBlock(candidate)
                    && this.emperor.level().isEmptyBlock(candidate.relative(gravityUp))
                    && this.emperor.level().getBlockState(support).isFaceSturdy(this.emperor.level(), support, gravityUp)) {
                Vec3 candidateCenter = Vec3.atCenterOf(candidate);
                if (this.emperor.level().noCollision(scorpion, scorpion.getType().getSpawnAABB(candidateCenter.x, candidateCenter.y, candidateCenter.z))) {
                    return candidate;
                }
            }
        }
        return null;
    }
}
