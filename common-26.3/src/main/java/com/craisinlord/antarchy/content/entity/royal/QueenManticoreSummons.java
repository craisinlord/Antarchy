package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.ManticoreEntity;
import com.craisinlord.antarchy.content.entity.portal.DimensionalTearEntity;
import com.craisinlord.antarchy.content.entity.royal.attack.RoyalAttackLane;
import com.craisinlord.antarchy.content.entity.royal.attack.RoyalAttackScheduler;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.anthology.gravity.GravityApi;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class QueenManticoreSummons {
    private static final int FAILED_SUMMON_RETRY_TICKS = 20;
    private static final int POSITION_ATTEMPTS_PER_MANTICORE = 8;
    private static final int GLIMMER_MANTICORE_SUMMON_BONUS = 1;
    private final QueenEntity queen;
    private boolean manticoreAnimationPending;

    QueenManticoreSummons(QueenEntity queen) {
        this.queen = queen;
    }

    void tickManticoreSummon() {
        if (this.queen.isRoyalRecoveryActive()) {
            return;
        }
        if (this.queen.manticoreSummonCooldownTicks > 0) {
            this.queen.manticoreSummonCooldownTicks--;
            return;
        }
        if (!(this.queen.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        LivingEntity target = this.queen.getTarget();
        if (target == null || !target.isAlive() || !this.queen.canAttack(target)) {
            return;
        }

        int currentCount = ManticoreEntity.countSummonedBy(serverLevel, this.queen.getUUID());
        int cap = this.queen.manticoreCap();
        if (currentCount >= cap) {
            this.queen.manticoreSummonCooldownTicks = FAILED_SUMMON_RETRY_TICKS;
            return;
        }

        int requested = AntarchySettings.queenManticoreSummonCount()
                + (this.queen.isGlimmerEcho() ? GLIMMER_MANTICORE_SUMMON_BONUS : 0);
        int summonCount = Math.min(requested, cap - currentCount);
        int spawned = this.spawnManticoreTears(serverLevel, target, summonCount);

        this.queen.manticoreSummonCooldownTicks = spawned > 0
                ? this.queen.scaledRoyalCooldown(this.queen.cooldown(Math.max(20, AntarchySettings.queenManticoreSummonCooldownTicks())))
                : FAILED_SUMMON_RETRY_TICKS;
        if (spawned > 0) {
            this.queen.startRoyalRecovery(45);
            this.manticoreAnimationPending = true;
            this.queen.playRoyalSound(AntarchySoundEvents.QUEEN_ROAR.get(), 0.8F + this.queen.getRandom().nextFloat() * 0.12F);
            serverLevel.sendParticles(this.queen.royalParticle(ParticleTypes.PORTAL), this.queen.getX(), this.queen.getY() + 2.0D, this.queen.getZ(),
                    36, 3.0D, 2.0D, 3.0D, 0.15D);
        }
    }

    void tickPendingManticoreAnimation() {
        if (!this.manticoreAnimationPending
                || !this.queen.attackScheduler.ready("manticore_summon_animation", RoyalAttackLane.BODY)) {
            return;
        }
        if (this.queen.beginRoyalAttack("manticore_summon_animation", RoyalAttackLane.BODY, 1, 0, 1,
                this.queen.animationRecovery(59, 0, 1, 0),
                new RoyalAttackScheduler.Action() {
                    @Override public void onStart() {
                        QueenManticoreSummons.this.manticoreAnimationPending = false;
                        QueenManticoreSummons.this.queen.triggerAnim("body_action", "minion_spawn");
                    }
                })) {
            this.manticoreAnimationPending = false;
        }
    }

    private int spawnManticoreTears(ServerLevel level, LivingEntity target, int count) {
        int pairs = Math.max(1, Math.min(3, (count + 1) / 2));
        int created = 0;
        int remaining = count;
        Vec3 towardTarget = target.position().subtract(this.queen.position()).multiply(1.0D, 0.0D, 1.0D);
        if (towardTarget.lengthSqr() < 1.0E-4D) {
            towardTarget = this.queen.getViewVector(1.0F).multiply(1.0D, 0.0D, 1.0D);
        }
        towardTarget = towardTarget.normalize();
        Vec3 behindTarget = target.position().add(towardTarget.scale(8.0D));
        Vec3 lateral = new Vec3(-towardTarget.z, 0.0D, towardTarget.x);
        float tearYaw = (float) Math.toDegrees(Math.atan2(-towardTarget.x, towardTarget.z));
        double vertical = GravityApi.isGravityInverted(this.queen) ? -2.0D : 2.0D;
        for (int i = 0; i < pairs; i++) {
            double forwardScatter = 3.0D + this.queen.getRandom().nextDouble() * 9.0D;
            double lateralScatter = (this.queen.getRandom().nextDouble() * 2.0D - 1.0D) * 11.0D;
            double heightScatter = (this.queen.getRandom().nextDouble() * 2.0D - 1.0D) * 3.0D;
            Vec3 pairCenter = behindTarget
                    .add(towardTarget.scale(forwardScatter))
                    .add(lateral.scale(lateralScatter))
                    .add(0.0D, vertical + heightScatter, 0.0D);
            double pairAngle = this.queen.getRandom().nextDouble() * Mth.TWO_PI;
            Vec3 pairDirection = towardTarget.scale(Math.cos(pairAngle))
                    .add(lateral.scale(Math.sin(pairAngle)));
            double pairSeparation = 3.5D + this.queen.getRandom().nextDouble() * 3.0D;
            Vec3 firstPos = pairCenter.add(pairDirection.scale(pairSeparation));
            Vec3 secondPos = pairCenter.add(pairDirection.scale(-pairSeparation));
            int firstCount = Math.min(3, (remaining + 1) / 2);
            int secondCount = Math.min(3, remaining / 2);
            DimensionalTearEntity first = DimensionalTearEntity.createQueenManticoreTear(level, firstPos,
                    tearYaw, 240, this.queen.getUUID(), firstCount);
            DimensionalTearEntity second = DimensionalTearEntity.createQueenManticoreTear(level, secondPos,
                    tearYaw, 240, this.queen.getUUID(), secondCount);
            first.linkTo(second);
            second.linkTo(first);
            GlimmerEchoes.markSummon(this.queen, first);
            GlimmerEchoes.markSummon(this.queen, second);
            level.addFreshEntity(first);
            level.addFreshEntity(second);
            created++;
            remaining -= firstCount + secondCount;
        }
        return created;
    }

    private boolean spawnManticore(ServerLevel serverLevel, LivingEntity target) {
        double minimumDistance = Math.max(4.0D, this.queen.getBbWidth() * 0.55D);
        double maximumDistance = Math.max(minimumDistance + 1.0D, AntarchySettings.queenManticoreSummonRange());
        for (int attempt = 0; attempt < POSITION_ATTEMPTS_PER_MANTICORE; attempt++) {
            double angle = this.queen.getRandom().nextDouble() * Mth.TWO_PI;
            double distance = Mth.lerp(this.queen.getRandom().nextDouble(), minimumDistance, maximumDistance);
            double x = this.queen.getX() + Math.cos(angle) * distance;
            double y = this.queen.getY() + (this.queen.getRandom().nextDouble() - 0.5D) * 2.0D;
            double z = this.queen.getZ() + Math.sin(angle) * distance;
            ManticoreEntity manticore = AntarchyObjects.MANTICORE.get().create(serverLevel, EntitySpawnReason.MOB_SUMMONED);
            if (manticore == null) {
                return false;
            }
            manticore.snapTo(x, y, z, this.queen.getRandom().nextFloat() * 360.0F, 0.0F);
            BlockPos spawnPos = manticore.blockPosition();
            if (!serverLevel.noCollision(manticore)
                    || !serverLevel.isEmptyBlock(spawnPos)
                    || !ManticoreEntity.canSpawn(AntarchyObjects.MANTICORE.get(), serverLevel, EntitySpawnReason.MOB_SUMMONED, spawnPos, this.queen.getRandom())) {
                manticore.discard();
                continue;
            }
            manticore.finalizeSpawn(serverLevel, serverLevel.getCurrentDifficultyAt(spawnPos), EntitySpawnReason.MOB_SUMMONED, null);
            manticore.markQueenSummoned(this.queen.getUUID());
            GlimmerEchoes.markSummon(this.queen, manticore);
            manticore.setTarget(target);
            serverLevel.addFreshEntity(manticore);
            return true;
        }
        return false;
    }
}
