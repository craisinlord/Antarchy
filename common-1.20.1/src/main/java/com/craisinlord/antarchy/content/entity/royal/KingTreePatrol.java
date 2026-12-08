package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.entity.royal.KingEntity.KingLandingStage;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class KingTreePatrol {
    private static final double TREE_ORBIT_RADIUS = 128.0D;
    private static final double TREE_ORBIT_ANGLE_STEP = 0.014D;
    private static final int TREE_ORBIT_PATH_SAMPLES = 16;
    private static final int[] TREE_ORBIT_SAMPLE_ORDER = {16, 8, 4, 12, 2, 6, 10, 14, 1, 3, 5, 7, 9, 11, 13, 15};
    private static final int TREE_PATROL_SEARCH_RETRY_TICKS = 20;
    private final KingEntity king;
    private int royalBoundaryGraceTicks;

    KingTreePatrol(KingEntity king) {
        this.king = king;
    }

    void tickTreePatrol() {
        Vec3 center = this.king.treePatrolCenter;
        if (center == null) {
            return;
        }
        this.king.treePatrolAngle += TREE_ORBIT_ANGLE_STEP;
        if (this.king.treePatrolAngle >= Math.PI * 2.0D) {
            this.king.treePatrolAngle -= Math.PI * 2.0D;
        }
        Vec3 waypoint = this.king.treePatrolWaypoint;
        if (waypoint != null && ++this.king.treePatrolProgressTicks >= 40) {
            if (this.king.treePatrolProgressPosition != null
                    && this.king.position().distanceToSqr(this.king.treePatrolProgressPosition) < 1.0D
                    && this.king.position().distanceToSqr(waypoint) > 36.0D) {
                this.king.treePatrolWaypoint = null;
                waypoint = null;
                this.king.treePatrolFailures++;
                this.king.treePatrolAngle += 0.35D;
            } else {
                this.king.treePatrolFailures = Math.max(0, this.king.treePatrolFailures - 1);
            }
            this.king.treePatrolProgressPosition = this.king.position();
            this.king.treePatrolProgressTicks = 0;
        }
        if (this.king.treePatrolSearchCooldown > 0) {
            this.king.treePatrolSearchCooldown--;
        }
        if ((waypoint == null || this.king.position().distanceToSqr(waypoint) < 36.0D)
                && this.king.treePatrolSearchCooldown <= 0) {
            waypoint = this.findTreePatrolWaypoint(center, this.king.treePatrolAngle);
            this.king.treePatrolWaypoint = waypoint;
            this.king.treePatrolProgressPosition = this.king.position();
            this.king.treePatrolProgressTicks = 0;
            if (waypoint == null) {
                this.king.treePatrolSearchCooldown = TREE_PATROL_SEARCH_RETRY_TICKS;
            }
        }
        if (waypoint != null) {
            this.king.getMoveControl().setWantedPosition(waypoint.x, waypoint.y, waypoint.z, 1.0D);
            this.king.getLookControl().setLookAt(center.x,
                    (this.king.treePatrolMinimumY + this.king.treePatrolMaximumY) * 0.5D,
                    center.z, 30.0F, 30.0F);
        }
    }

    void tickRoyalBoundary(ServerLevel level) {
        if (!this.king.treePatrolBound || this.king.treePatrolCenter == null) {
            return;
        }
        double boundaryRadius = Math.max(32.0D, AntarchySettings.royalBoundaryRadius());
        LivingEntity target = this.king.getTarget();
        if (target == null || !target.isAlive() || target.level() != level) {
            this.royalBoundaryGraceTicks = 0;
            return;
        }
        double warningRadius = Math.min(boundaryRadius, Math.max(16.0D, AntarchySettings.royalBoundaryWarningRadius()));
        double targetDistance = Math.sqrt(target.position().subtract(this.king.treePatrolCenter).multiply(1.0D, 0.0D, 1.0D).lengthSqr());
        if (targetDistance > warningRadius) {
            if (this.king.tickCount % 5 == 0) {
                level.sendParticles(this.king.royalParticle(ParticleTypes.END_ROD), target.getX(), target.getY() + 1.0D, target.getZ(),
                        4, 0.3D, 0.5D, 0.3D, 0.02D);
            }
            if (this.king.tickCount % 20 == 0 && this.king.activeDecree == null && target instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("boss.antarchy.king.boundary_warning")
                        .withStyle(ChatFormatting.GOLD), true);
            }
            if (targetDistance > boundaryRadius) {
                this.royalBoundaryGraceTicks++;
                if (this.royalBoundaryGraceTicks > Math.max(0, AntarchySettings.royalBoundaryGraceTicks())
                        && this.king.tickCount % 20 == 0) {
                    this.king.invokeJudgment(target);
                }
            }
        } else {
            this.royalBoundaryGraceTicks = 0;
        }
    }

    void applyRoyalBoundaryPull() {
        if (!this.king.treePatrolBound || this.king.treePatrolCenter == null || this.king.royalChargeActive
                || this.king.kingLandingStage != KingLandingStage.AERIAL) {
            return;
        }
        double boundaryRadius = Math.max(32.0D, AntarchySettings.royalBoundaryRadius());
        if (this.horizontalDistanceToTreeSqr() <= boundaryRadius * boundaryRadius) {
            return;
        }
        Vec3 towardCenter = this.king.treePatrolCenter.subtract(this.king.position()).multiply(1.0D, 0.0D, 1.0D);
        if (towardCenter.lengthSqr() <= 0.001D) {
            return;
        }
        towardCenter = towardCenter.normalize();
        double x = this.king.getX() + towardCenter.x * 12.0D;
        double z = this.king.getZ() + towardCenter.z * 12.0D;
        this.king.getMoveControl().setWantedPosition(x, this.king.groundYBelow(x, z) + RoyalBossEntity.FLYING_PREFERRED_HOVER, z, 1.4D);
    }

    private double horizontalDistanceToTreeSqr() {
        if (this.king.treePatrolCenter == null) {
            return 0.0D;
        }
        double dx = this.king.getX() - this.king.treePatrolCenter.x;
        double dz = this.king.getZ() - this.king.treePatrolCenter.z;
        return dx * dx + dz * dz;
    }

    @Nullable
    private Vec3 findTreePatrolWaypoint(Vec3 center, double angle) {
        double currentAngle = Math.atan2(this.king.getZ() - center.z, this.king.getX() - center.x);
        double baseAngle = Double.isFinite(currentAngle) ? currentAngle + 0.24D : angle;
        double[] radii = {TREE_ORBIT_RADIUS, TREE_ORBIT_RADIUS + 20.0D, TREE_ORBIT_RADIUS - 20.0D};
        double[] heightOffsets = {0.0D, 16.0D, -12.0D, 30.0D};
        for (int angleAttempt = 0; angleAttempt < 8; angleAttempt++) {
            double candidateAngle = baseAngle + angleAttempt * 0.16D;
            for (double radius : radii) {
                double x = center.x + Math.cos(candidateAngle) * radius;
                double z = center.z + Math.sin(candidateAngle) * radius;
                double vertical = 0.5D + 0.5D * Math.sin(candidateAngle);
                double baseY = this.king.treePatrolMinimumY
                        + (this.king.treePatrolMaximumY - this.king.treePatrolMinimumY) * vertical;
                for (double heightOffset : heightOffsets) {
                    double y = Mth.clamp(baseY + heightOffset,
                            this.king.treePatrolMinimumY + 8.0D, this.king.treePatrolMaximumY - 8.0D);
                    Vec3 candidate = new Vec3(x, y, z);
                    if (this.clearTreePatrolPath(candidate)) {
                        return candidate;
                    }
                }
            }
        }
        Vec3 outward = this.king.position().subtract(center).multiply(1.0D, 0.0D, 1.0D);
        if (outward.lengthSqr() < 1.0E-4D) {
            outward = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
        }
        Vec3 tangent = new Vec3(-outward.z, 0.0D, outward.x).normalize();
        Vec3 recovery = this.king.position().add(tangent.scale(24.0D)).add(0.0D,
                this.king.treePatrolFailures >= 2 ? 18.0D : 8.0D, 0.0D);
        recovery = new Vec3(recovery.x,
                Mth.clamp(recovery.y, this.king.treePatrolMinimumY + 8.0D, this.king.treePatrolMaximumY - 8.0D), recovery.z);
        if (this.clearTreePatrolPath(recovery)) {
            return recovery;
        }
        return null;
    }

    boolean clearTreePatrolPath(Vec3 destination) {
        Vec3 start = this.king.position();
        AABB bounds = this.king.getBoundingBox();
        for (int sample : TREE_ORBIT_SAMPLE_ORDER) {
            double progress = sample / (double) TREE_ORBIT_PATH_SAMPLES;
            Vec3 point = start.lerp(destination, progress);
            AABB box = bounds.move(point.x - this.king.getX(), point.y - this.king.getY(), point.z - this.king.getZ());
            if (!this.king.royalBoxClear(box)) {
                return false;
            }
        }
        return true;
    }
}
