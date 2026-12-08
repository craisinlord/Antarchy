package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.entity.royal.RoyalBossEntity.Phase;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class QueenDebrisAttacks {
    private static final double DEBRIS_CYCLONE_GATHER_RADIUS = 13.0D;
    private static final double DEBRIS_CYCLONE_ORBIT_RADIUS = 6.0D;
    private static final int DEBRIS_CYCLONE_BLOCK_COUNT = 12;
    private static final int GLIMMER_DEBRIS_CYCLONE_BLOCK_COUNT = 8;
    private static final double DEBRIS_CYCLONE_LAUNCH_SPEED = 1.35D;
    private static final double GRAVITIC_UPHEAVAL_RADIUS = 26.0D;
    private static final int GRAVITIC_UPHEAVAL_BLOCK_COUNT = 80;
    private static final int GLIMMER_GRAVITIC_UPHEAVAL_BLOCK_COUNT = 40;
    private static final int GRAVITIC_UPHEAVAL_RISE_TICKS = 35;
    private static final int GRAVITIC_UPHEAVAL_HANG_TICKS = 15;
    private static final int GRAVITIC_UPHEAVAL_DURATION = GRAVITIC_UPHEAVAL_RISE_TICKS + GRAVITIC_UPHEAVAL_HANG_TICKS;
    private static final double GRAVITIC_UPHEAVAL_RISE_SPEED = 0.55D;
    private static final float DEBRIS_CYCLONE_HIT_DAMAGE = 16.0F;
    private static final float GRAVITIC_UPHEAVAL_HIT_DAMAGE = 18.0F;
    private static final float GRAVITY_SLAM_HIT_DAMAGE = 19.0F;
    private static final String DEBRIS_HIT_WINDOW = "debris";
    private static final int DEBRIS_HIT_WINDOW_TICKS = 60;
    private static final double DEBRIS_HIT_INFLATE = 0.6D;
    private static final double DEBRIS_HIT_SCAN_RANGE = 96.0D;
    private static final double INVERTED_DEBRIS_ACCELERATION = 0.04D;
    private static final double GRAVITY_SLAM_SPEED = 1.3D;
    private static final double GRAVITY_SLAM_SHOCK_DAMAGE = 19.0D;
    private final QueenEntity queen;
    private int graviticUpheavalAgeTicks;
    private final List<FallingBlockEntity> debrisCycloneBlocks = new ArrayList<>();
    private final List<FallingBlockEntity> graviticUpheavalBlocks = new ArrayList<>();
    private final Map<FallingBlockEntity, Float> trackedDebris = new HashMap<>();
    private boolean graviticUpheavalFallStarted;

    QueenDebrisAttacks(QueenEntity queen) {
        this.queen = queen;
    }

    void gatherDebrisCycloneBlocks(ServerLevel level) {
        this.discardDebrisCycloneBlocks();
        boolean glimmer = this.queen.isGlimmerEcho();
        if (!glimmer && !level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            return;
        }
        Vec3 center = this.queen.position();
        double radius = DEBRIS_CYCLONE_GATHER_RADIUS;
        int gathered = 0;
        int blockCount = glimmer ? GLIMMER_DEBRIS_CYCLONE_BLOCK_COUNT : DEBRIS_CYCLONE_BLOCK_COUNT;
        for (int attempt = 0; attempt < 140 && gathered < blockCount; attempt++) {
            BlockPos pos = BlockPos.containing(
                    center.x + (this.queen.getRandom().nextDouble() * 2.0D - 1.0D) * radius,
                    center.y + (this.queen.getRandom().nextDouble() * 2.0D - 1.0D) * radius * 0.6D,
                    center.z + (this.queen.getRandom().nextDouble() * 2.0D - 1.0D) * radius);
            if (pos.distToCenterSqr(center.x, center.y, center.z) > radius * radius
                    || pos.getY() < level.getMinBuildHeight() || pos.getY() >= level.getMaxBuildHeight()) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (!state.is(AntarchyTags.Blocks.QUEEN_GRABBABLE_BLOCKS) || level.getBlockEntity(pos) != null
                    || state.getDestroySpeed(level, pos) < 0.0F || state.getCollisionShape(level, pos).isEmpty()) {
                continue;
            }
            FallingBlockEntity block = this.liftQueenDebris(level, pos, pos.above(), state);
            if (block == null) {
                continue;
            }
            block.setNoGravity(true);
            block.setDeltaMovement(Vec3.ZERO);
            block.hurtMarked = true;
            this.debrisCycloneBlocks.add(block);
            gathered++;
        }
    }

    @Nullable
    private FallingBlockEntity liftQueenDebris(ServerLevel level, BlockPos pos, BlockPos glimmerPos, BlockState state) {
        if (!this.queen.isGlimmerEcho()) {
            return FallingBlockEntity.fall(level, pos, state);
        }
        if (!level.getBlockState(glimmerPos).isAir()) {
            return null;
        }
        FallingBlockEntity block = FallingBlockEntity.fall(level, glimmerPos, state);
        block.disableDrop();
        block.dropItem = false;
        return block;
    }

    void discardDebrisCycloneBlocks() {
        for (FallingBlockEntity block : this.debrisCycloneBlocks) {
            if (block.isAlive()) {
                block.discard();
            }
        }
        this.debrisCycloneBlocks.clear();
    }

    void tickDebrisCycloneTelegraph(ServerLevel level) {
        if (this.queen.debrisCycloneTelegraphTicks <= 0) {
            return;
        }
        int elapsed = QueenEntity.DEBRIS_CYCLONE_TELEGRAPH_TICKS - this.queen.debrisCycloneTelegraphTicks;
        double progress = elapsed / (double) QueenEntity.DEBRIS_CYCLONE_TELEGRAPH_TICKS;
        double orbitRadius = Mth.lerp(Math.min(1.0D, progress * 1.6D), 1.0D, DEBRIS_CYCLONE_ORBIT_RADIUS);
        double spinSpeed = Mth.lerp(progress, 0.12D, 0.55D);
        int count = this.debrisCycloneBlocks.size();
        GravityDirection gravity = GravityApi.getGravityDirection(this.queen);
        for (int index = 0; index < count; index++) {
            FallingBlockEntity block = this.debrisCycloneBlocks.get(index);
            if (!block.isAlive()) {
                continue;
            }
            double angle = spinSpeed * this.queen.tickCount + Mth.TWO_PI * index / Math.max(1, count);
            double localX = Math.cos(angle) * orbitRadius;
            double localZ = Math.sin(angle) * orbitRadius;
            double localY = this.queen.getBbHeight() * 0.5D + Math.sin(this.queen.tickCount * 0.1D + index) * 0.4D;
            Vec3 point = this.queen.position().add(GravityRotationUtil.vecPlayerToWorld(localX, localY, localZ, gravity));
            block.setPos(point.x - 0.5D, point.y - 0.5D, point.z - 0.5D);
            block.setDeltaMovement(Vec3.ZERO);
            if (this.queen.tickCount % 2 == 0) {
                level.sendParticles(this.queen.royalParticle(ParticleTypes.CRIT), point.x, point.y, point.z, 2, 0.15D, 0.15D, 0.15D, 0.01D);
            }
        }
        this.queen.telegraphEffects.playQueenTelegraphBeat(level, this.queen.debrisCycloneTelegraphTicks, QueenEntity.DEBRIS_CYCLONE_TELEGRAPH_TICKS, 0.9F);
        this.queen.debrisCycloneTelegraphTicks--;
    }

    void performDebrisCycloneLaunch(ServerLevel level, LivingEntity target) {
        Vec3 aimPoint = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        for (FallingBlockEntity block : this.debrisCycloneBlocks) {
            if (!block.isAlive()) {
                continue;
            }
            Vec3 toTarget = aimPoint.subtract(block.position());
            double distance = Math.max(1.0D, toTarget.length());
            boolean inverted = GravityApi.isGravityInverted(this.queen);
            Vec3 launch = toTarget.normalize().scale(DEBRIS_CYCLONE_LAUNCH_SPEED)
                    .add(0.0D, (inverted ? -1.0D : 1.0D) * Math.min(0.35D, distance * 0.03D), 0.0D);
            block.setNoGravity(inverted);
            block.setDeltaMovement(launch);
            block.hurtMarked = true;
            this.trackedDebris.put(block, DEBRIS_CYCLONE_HIT_DAMAGE);
        }
        this.debrisCycloneBlocks.clear();
        this.queen.playRoyalSound(AntarchySoundEvents.QUEEN_ROAR.get(), 1.05F);
        level.sendParticles(this.queen.royalParticle(ParticleTypes.EXPLOSION), this.queen.getX(), this.queen.getY() + this.queen.getBbHeight() * 0.5D, this.queen.getZ(),
                4, 0.6D, 0.6D, 0.6D, 0.02D);
    }

    void tickGraviticUpheavalTelegraph(ServerLevel level) {
        if (this.queen.graviticUpheavalTelegraphTicks <= 0) {
            return;
        }
        int elapsed = QueenEntity.GRAVITIC_UPHEAVAL_TELEGRAPH_TICKS - this.queen.graviticUpheavalTelegraphTicks;
        if (this.queen.tickCount % 3 == 0) {
            double progress = elapsed / (double) QueenEntity.GRAVITIC_UPHEAVAL_TELEGRAPH_TICKS;
            double radius = Mth.lerp(progress, 4.0D, GRAVITIC_UPHEAVAL_RADIUS);
            Vec3 center = this.queen.graviticUpheavalCenter != null ? this.queen.graviticUpheavalCenter : this.queen.position();
            this.queen.telegraphEffects.spawnQueenTelegraphRing(level, center, radius, 48, ParticleTypes.REVERSE_PORTAL);
        }
        this.queen.telegraphEffects.playQueenTelegraphBeat(level, this.queen.graviticUpheavalTelegraphTicks, QueenEntity.GRAVITIC_UPHEAVAL_TELEGRAPH_TICKS, 0.5F);
        this.queen.graviticUpheavalTelegraphTicks--;
    }

    void startGraviticUpheaval(ServerLevel level) {
        this.graviticUpheavalBlocks.clear();
        this.queen.playRoyalSound(AntarchySoundEvents.QUEEN_ROAR.get(), 0.75F);
        if (this.queen.isGlimmerEcho() || level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            Vec3 center = this.queen.graviticUpheavalCenter != null ? this.queen.graviticUpheavalCenter : this.queen.position();
            boolean inverted = GravityApi.isGravityInverted(this.queen);
            int gathered = 0;
            int blockCount = this.queen.isGlimmerEcho() ? GLIMMER_GRAVITIC_UPHEAVAL_BLOCK_COUNT : GRAVITIC_UPHEAVAL_BLOCK_COUNT;
            for (int attempt = 0; attempt < GRAVITIC_UPHEAVAL_BLOCK_COUNT * 3
                    && gathered < blockCount; attempt++) {
                double angle = this.queen.getRandom().nextDouble() * Mth.TWO_PI;
                double radius = this.queen.getRandom().nextDouble() * GRAVITIC_UPHEAVAL_RADIUS;
                double x = center.x + Math.cos(angle) * radius;
                double z = center.z + Math.sin(angle) * radius;
                BlockPos pos = inverted
                        ? BlockPos.containing(x, this.queen.ceilingYAbove(x, z, center.y - 1.0D) + 0.5D, z)
                        : BlockPos.containing(x, this.queen.groundYBelow(x, z, center.y + 1.0D) - 0.5D, z);
                BlockState state = level.getBlockState(pos);
                if (!state.is(AntarchyTags.Blocks.QUEEN_GRABBABLE_BLOCKS) || level.getBlockEntity(pos) != null
                        || state.getDestroySpeed(level, pos) < 0.0F || state.getCollisionShape(level, pos).isEmpty()) {
                    continue;
                }
                FallingBlockEntity block = this.liftQueenDebris(level, pos, inverted ? pos.below() : pos.above(), state);
                if (block == null) {
                    continue;
                }
                block.setNoGravity(true);
                double upward = 0.35D + this.queen.getRandom().nextDouble() * GRAVITIC_UPHEAVAL_RISE_SPEED;
                block.setDeltaMovement(
                        (this.queen.getRandom().nextDouble() - 0.5D) * 0.06D,
                        inverted ? -upward : upward,
                        (this.queen.getRandom().nextDouble() - 0.5D) * 0.06D);
                block.hurtMarked = true;
                this.graviticUpheavalBlocks.add(block);
                gathered++;
            }
        }
        this.graviticUpheavalAgeTicks = 0;
        this.graviticUpheavalFallStarted = false;
        this.queen.royalEffects.start("gravitic_upheaval", GRAVITIC_UPHEAVAL_DURATION,
                () -> {}, this::tickGraviticUpheaval, this::endGraviticUpheaval);
    }

    private void tickGraviticUpheaval() {
        this.graviticUpheavalAgeTicks++;
        if (!this.graviticUpheavalFallStarted && this.graviticUpheavalAgeTicks >= GRAVITIC_UPHEAVAL_RISE_TICKS) {
            this.graviticUpheavalFallStarted = true;
            this.releaseGraviticUpheaval();
        }
        Vec3 center = this.queen.graviticUpheavalCenter != null ? this.queen.graviticUpheavalCenter : this.queen.position();
        if (!this.graviticUpheavalFallStarted && this.graviticUpheavalBlocks.isEmpty() && this.queen.tickCount % 3 == 0
                && this.queen.level() instanceof ServerLevel ringLevel) {
            this.queen.telegraphEffects.spawnQueenTelegraphRing(ringLevel, center, GRAVITIC_UPHEAVAL_RADIUS, 48, ParticleTypes.REVERSE_PORTAL);
        }
        if (this.queen.level() instanceof ServerLevel level && this.queen.tickCount % 5 == 0) {
            level.sendParticles(this.queen.royalParticle(ParticleTypes.REVERSE_PORTAL), center.x, center.y, center.z,
                    6, GRAVITIC_UPHEAVAL_RADIUS * 0.5D, 1.0D, GRAVITIC_UPHEAVAL_RADIUS * 0.5D, 0.01D);
        }
    }

    private void releaseGraviticUpheaval() {
        boolean slam = this.queen.phase() == Phase.THREE;
        boolean inverted = GravityApi.isGravityInverted(this.queen);
        double fallSign = inverted ? 1.0D : -1.0D;
        boolean anyBlocks = false;
        for (FallingBlockEntity block : this.graviticUpheavalBlocks) {
            if (!block.isAlive()) {
                continue;
            }
            anyBlocks = true;
            block.setNoGravity(inverted);
            if (slam) {
                block.setDeltaMovement(block.getDeltaMovement().multiply(0.2D, 0.0D, 0.2D)
                        .add(0.0D, fallSign * GRAVITY_SLAM_SPEED, 0.0D));
                block.hurtMarked = true;
            }
            this.trackedDebris.put(block, slam ? GRAVITY_SLAM_HIT_DAMAGE : GRAVITIC_UPHEAVAL_HIT_DAMAGE);
        }
        this.graviticUpheavalBlocks.clear();
        if (!(this.queen.level() instanceof ServerLevel level)) {
            return;
        }
        if (slam) {
            this.queen.triggerAnim("wing_action", "wing_gust");
            this.queen.playRoyalSound(AntarchySoundEvents.QUEEN_ROAR.get(), 0.42F);
            this.queen.spawnQueenWingPressure(level);
        }
        Vec3 center = this.queen.graviticUpheavalCenter != null ? this.queen.graviticUpheavalCenter : this.queen.position();
        if (slam) {
            AABB bounds = new AABB(center, center).inflate(GRAVITIC_UPHEAVAL_RADIUS, 24.0D, GRAVITIC_UPHEAVAL_RADIUS);
            for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, bounds, this.queen::canDamageWithRoyalAttack)) {
                double dx = living.getX() - center.x;
                double dz = living.getZ() - center.z;
                if (dx * dx + dz * dz > GRAVITIC_UPHEAVAL_RADIUS * GRAVITIC_UPHEAVAL_RADIUS) {
                    continue;
                }
                double downSign = GravityApi.isGravityInverted(living) ? 1.0D : -1.0D;
                this.queen.spawnCrushingGravityArrow(level, living, downSign, 1.0D);
                if (living instanceof ServerPlayer player) {
                    RoyalBlackHoleEntity.pushPlayer(player, new Vec3(0.0D, downSign * 0.9D, 0.0D), QueenEntity.CRUSHING_PLAYER_MAX_SPEED);
                } else {
                    living.setDeltaMovement(living.getDeltaMovement().add(0.0D, downSign * 0.9D, 0.0D));
                    living.hasImpulse = true;
                }
            }
        }
        if (!anyBlocks) {
            this.queen.telegraphEffects.spawnQueenTelegraphRing(level, center, GRAVITIC_UPHEAVAL_RADIUS, 48, ParticleTypes.EXPLOSION);
            DamageSource source = this.queen.damageSources().mobAttack(this.queen);
            AABB shock = new AABB(center, center).inflate(GRAVITIC_UPHEAVAL_RADIUS, 8.0D, GRAVITIC_UPHEAVAL_RADIUS);
            for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, shock, this.queen::canDamageWithRoyalAttack)) {
                double dx = living.getX() - center.x;
                double dz = living.getZ() - center.z;
                if (dx * dx + dz * dz <= GRAVITIC_UPHEAVAL_RADIUS * GRAVITIC_UPHEAVAL_RADIUS) {
                    living.hurt(source, this.queen.scaleRoyalDamage(GRAVITY_SLAM_SHOCK_DAMAGE));
                }
            }
        }
    }

    private void endGraviticUpheaval() {
        this.graviticUpheavalBlocks.clear();
        this.queen.graviticUpheavalCenter = null;
        this.queen.startRoyalRecovery(30);
    }

    void tickTrackedDebris() {
        if (this.trackedDebris.isEmpty() || !(this.queen.level() instanceof ServerLevel level)) {
            return;
        }
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class,
                this.queen.getBoundingBox().inflate(DEBRIS_HIT_SCAN_RANGE), this.queen::canDamageWithRoyalAttack);
        DamageSource source = this.queen.damageSources().mobAttack(this.queen);
        boolean griefing = level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        for (Iterator<Map.Entry<FallingBlockEntity, Float>> iterator = this.trackedDebris.entrySet().iterator(); iterator.hasNext();) {
            Map.Entry<FallingBlockEntity, Float> entry = iterator.next();
            FallingBlockEntity block = entry.getKey();
            if (!block.isAlive()) {
                iterator.remove();
                continue;
            }
            AABB box = block.getBoundingBox().expandTowards(block.getDeltaMovement()).inflate(DEBRIS_HIT_INFLATE);
            for (LivingEntity living : candidates) {
                if (living.isAlive() && box.intersects(living.getBoundingBox())
                        && this.queen.royalHitWindowOpen(DEBRIS_HIT_WINDOW, living)
                        && living.hurt(source, this.queen.scaleRoyalDamage(entry.getValue()))) {
                    this.queen.claimRoyalHitWindow(DEBRIS_HIT_WINDOW, living, DEBRIS_HIT_WINDOW_TICKS);
                }
            }
            if (block.isNoGravity()) {
                block.setDeltaMovement(block.getDeltaMovement().add(0.0D, INVERTED_DEBRIS_ACCELERATION, 0.0D));
                if (this.queen.tickCount % 5 == 0) {
                    block.hurtMarked = true;
                }
                if (block.verticalCollision && block.getDeltaMovement().y > 0.0D) {
                    this.settleInvertedDebris(level, block, griefing);
                    iterator.remove();
                }
            }
        }
    }

    void releaseQueenDebris() {
        boolean inverted = GravityApi.isGravityInverted(this.queen);
        List<FallingBlockEntity> blocks = new ArrayList<>(this.debrisCycloneBlocks);
        blocks.addAll(this.graviticUpheavalBlocks);
        blocks.addAll(this.trackedDebris.keySet());
        for (FallingBlockEntity block : blocks) {
            this.releaseStrandedDebris(block, inverted);
        }
        this.debrisCycloneBlocks.clear();
        this.graviticUpheavalBlocks.clear();
        this.trackedDebris.clear();
    }

    private void releaseStrandedDebris(FallingBlockEntity block, boolean inverted) {
        if (!block.isAlive()) {
            return;
        }
        if (inverted) {
            block.discard();
        } else {
            block.setNoGravity(false);
            block.hurtMarked = true;
        }
    }

    void sweepStrandedDebris(ServerLevel level) {
        boolean inverted = GravityApi.isGravityInverted(this.queen);
        for (FallingBlockEntity block : level.getEntitiesOfClass(FallingBlockEntity.class,
                this.queen.getBoundingBox().inflate(DEBRIS_HIT_SCAN_RANGE), FallingBlockEntity::isNoGravity)) {
            this.releaseStrandedDebris(block, inverted);
        }
    }

    private void settleInvertedDebris(ServerLevel level, FallingBlockEntity block, boolean griefing) {
        BlockPos pos = block.blockPosition();
        if (griefing && !this.queen.isGlimmerEcho() && level.getBlockState(pos).isAir()) {
            level.setBlock(pos, block.getBlockState(), 3);
        }
        block.discard();
    }
}
