package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.royal.KingEntity.KingLandingStage;
import com.craisinlord.antarchy.content.entity.royal.RoyalBossEntity.Phase;
import com.craisinlord.antarchy.content.entity.royal.attack.RoyalAttackLane;
import com.craisinlord.antarchy.content.entity.royal.attack.RoyalAttackScheduler;
import com.craisinlord.antarchy.content.entity.royal.decree.CloseQuartersDecree;
import com.craisinlord.antarchy.content.entity.royal.decree.ComeNoCloserDecree;
import com.craisinlord.antarchy.content.entity.royal.decree.FightMeCowardDecree;
import com.craisinlord.antarchy.content.entity.royal.decree.ShowNoMercyDecree;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class KingCombatMovement {
    private static final int LANDING_STOMP_WINDUP_TICKS = 6;
    private static final double COMBAT_ORBIT_ANGLE_STEP = 0.62D;
    private static final double KING_BEAM_ORBIT_RANGE = 44.0D;
    private static final double FIGHT_ME_ORBIT_RANGE = 20.0D;
    private static final double SHOW_NO_MERCY_ORBIT_RANGE = 16.0D;
    private static final double SHOW_NO_MERCY_HOVER_OFFSET = 2.5D;
    private static final double CLOSE_QUARTERS_WAYPOINT_DISTANCE = 13.0D;
    private static final double CLOSE_QUARTERS_WAYPOINT_VARIANCE = 2.0D;
    private static final int TAKEOFF_GUST_DELAY_TICKS = 14;
    private static final int GROUND_ASSAULT_TICKS = 200;
    private static final int GROUND_ASSAULT_COOLDOWN_MIN = 600;
    private static final int GROUND_ASSAULT_COOLDOWN_VARIANCE = 300;
    private static final int LANDING_TELEGRAPH_TICKS = 24;
    private static final int LANDING_IMPACT_TICKS = 25;
    private static final int TAKEOFF_TICKS = 30;
    private static final int COMBAT_WAYPOINT_MIN_TICKS = 45;
    private static final int COMBAT_WAYPOINT_VARIANCE = 35;
    private static final int GROUND_COMBAT_WAYPOINT_MIN_TICKS = 18;
    private static final int GROUND_COMBAT_WAYPOINT_VARIANCE = 12;
    private static final int LANDING_DESCENT_TIMEOUT_TICKS = 120;
    private static final int LANDING_ROUTE_SAMPLES = 6;
    private static final int[] LANDING_ROUTE_SAMPLE_ORDER = {3, 2, 4, 1, 5};
    private static final int KING_COMBAT_SEARCH_RETRY_TICKS = 10;
    private static final int LANDING_ROUTE_CHECK_LIMIT = 4;
    private static final double GROUND_COMBAT_BITE_DISTANCE = 19.0D;
    private static final double GROUND_COMBAT_BITE_VARIANCE = 4.0D;
    private static final int ELEVATED_TARGET_TAKEOFF_TICKS = 40;
    private final KingEntity king;
    private int kingLandingStageTicks;
    @Nullable
    private Vec3 kingLandingWaypoint;
    @Nullable
    private Vec3 kingCombatProgressPosition;
    private int kingCombatWaypointTicks;
    private int kingCombatProgressTicks;
    private int kingGroundCombatWaypointTicks;
    @Nullable
    private Vec3 kingGroundCombatWaypoint;
    private int kingCombatSearchCooldown;

    KingCombatMovement(KingEntity king) {
        this.king = king;
    }

    void tickKingCombatMovement(LivingEntity target) {
        if (this.king.royalChargeActive) {
            this.king.getNavigation().stop();
            return;
        }
        boolean closeQuarters = this.king.activeDecree instanceof CloseQuartersDecree;
        if (!this.king.isRoyalFlying() && this.king.kingLandingStage == KingLandingStage.AERIAL) {
            this.king.setRoyalFlying(true);
        }
        if (closeQuarters && this.king.isRoyalFlying() && this.king.kingLandingStage == KingLandingStage.AERIAL
                && this.king.kingLandingRetryTicks <= 0) {
            this.beginKingLanding(target);
        } else if (!closeQuarters && !(this.king.activeDecree instanceof ComeNoCloserDecree)
                && this.king.isRoyalFlying() && this.king.kingLandingStage == KingLandingStage.AERIAL
                && this.king.kingLandingRetryTicks <= 0
                && this.king.groundAssaultCooldownTicks-- <= 0 && target.onGround()) {
            this.beginKingLanding(target);
        }

        switch (this.king.kingLandingStage) {
            case TELEGRAPH -> {
                this.king.getNavigation().stop();
                this.king.setDeltaMovement(this.king.getDeltaMovement().scale(0.72D));
                this.tickKingLandingIndicator();
                if (--this.kingLandingStageTicks <= 0) {
                    this.king.kingLandingStage = KingLandingStage.DESCENT;
                    this.kingLandingStageTicks = LANDING_DESCENT_TIMEOUT_TICKS;
                    this.king.playRoyalSound(AntarchySoundEvents.KING_WING_FLAP.get(), 0.72F);
                }
                return;
            }
            case DESCENT -> {
                Vec3 landing = this.kingLandingWaypoint;
                if (landing == null) {
                    this.resetKingCombatMovement();
                    return;
                }
                this.king.setRoyalFlying(true);
                this.king.getMoveControl().setWantedPosition(landing.x, landing.y, landing.z, 1.35D);
                this.tickKingLandingIndicator();
                Vec3 localLandingDelta = GravityRotationUtil.vecWorldToPlayer(
                        this.king.position().subtract(landing), GravityApi.getGravityDirection(this.king));
                double horizontalDistanceSquared = this.king.position().subtract(landing)
                        .multiply(1.0D, 0.0D, 1.0D).lengthSqr();
                boolean reachedLanding = this.king.onGround()
                        || this.king.position().distanceToSqr(landing) <= 2.25D
                        || Math.abs(localLandingDelta.y) <= 1.25D && horizontalDistanceSquared <= 4.0D;
                if (reachedLanding) {
                    this.king.setRoyalFlying(false);
                    AABB snapped = this.king.getBoundingBox().move(0.0D, landing.y - this.king.getY(), 0.0D);
                    if (Math.abs(landing.y - this.king.getY()) > 1.0E-3D && this.king.royalBoxClear(snapped)) {
                        this.king.setPos(this.king.getX(), landing.y, this.king.getZ());
                    }
                    this.king.kingLandingStage = KingLandingStage.IMPACT;
                    this.kingLandingStageTicks = LANDING_IMPACT_TICKS;
                    if (this.king.level() instanceof ServerLevel level) {
                        this.startLandingStomp(level, target);
                    }
                } else if (--this.kingLandingStageTicks <= 0) {
                    this.resetKingCombatMovement();
                    this.king.kingLandingRetryTicks = KingEntity.LANDING_RETRY_TICKS;
                    this.king.groundAssaultCooldownTicks = Math.max(this.king.groundAssaultCooldownTicks, 160);
                }
                return;
            }
            case IMPACT -> {
                this.king.getNavigation().stop();
                this.king.setDeltaMovement(Vec3.ZERO);
                if (--this.kingLandingStageTicks <= 0) {
                    this.king.kingLandingStage = KingLandingStage.GROUND_COMBAT;
                    this.kingLandingStageTicks = closeQuarters
                            ? Math.max(this.groundAssaultTicksForPhase(), this.king.activeDecreeTicks + 20)
                            : this.groundAssaultTicksForPhase();
                    this.kingLandingWaypoint = null;
                }
                return;
            }
            case GROUND_COMBAT -> {
                if (closeQuarters) {
                    this.kingLandingStageTicks = Math.max(this.kingLandingStageTicks, this.king.activeDecreeTicks + 20);
                }
                if (this.kingGroundCombatWaypoint == null || --this.kingGroundCombatWaypointTicks <= 0
                        || this.king.position().distanceToSqr(this.kingGroundCombatWaypoint) < 4.0D) {
                    this.selectKingGroundCombatWaypoint(target);
                }
                if (this.kingGroundCombatWaypoint != null) {
                    this.king.getMoveControl().setWantedPosition(this.kingGroundCombatWaypoint.x,
                            this.kingGroundCombatWaypoint.y, this.kingGroundCombatWaypoint.z, 1.25D);
                }
                boolean targetOutOfReach = this.king.royalElevatedTargetTicks() >= ELEVATED_TARGET_TAKEOFF_TICKS;
                if (--this.kingLandingStageTicks <= 0 && !closeQuarters || targetOutOfReach) {
                    this.beginKingTakeoff(target);
                    if (targetOutOfReach) {
                        this.king.kingLandingRetryTicks = 100;
                    }
                }
                return;
            }
            case TAKEOFF -> {
                if (TAKEOFF_TICKS - this.kingLandingStageTicks == TAKEOFF_GUST_DELAY_TICKS
                        && this.king.level() instanceof ServerLevel level) {
                    this.king.bodyAttacks.performWingGust(level, target);
                    this.king.addGravityAwareImpulse(this.king, GravityRotationUtil.vecPlayerToWorld(
                            0.0D, 0.42D, 0.0D, GravityApi.getGravityDirection(this.king)));
                    this.king.hasImpulse = true;
                }
                if (--this.kingLandingStageTicks <= 0) {
                    this.king.kingLandingStage = KingLandingStage.AERIAL;
                    this.king.groundAssaultCooldownTicks = this.king.scaledRoyalCooldown(GROUND_ASSAULT_COOLDOWN_MIN
                            + this.king.getRandom().nextInt(GROUND_ASSAULT_COOLDOWN_VARIANCE + 1));
                    this.king.kingCombatWaypoint = null;
                }
                return;
            }
            case AERIAL -> {
            }
        }

        if (this.king.kingCombatWaypoint != null && ++this.kingCombatProgressTicks >= 40) {
            if (this.kingCombatProgressPosition != null
                    && this.king.position().distanceToSqr(this.kingCombatProgressPosition) < 1.0D
                    && this.king.position().distanceToSqr(this.king.kingCombatWaypoint) > 16.0D) {
                this.king.kingCombatWaypoint = null;
                this.king.kingStrafeDirection *= -1;
            }
            this.kingCombatProgressPosition = this.king.position();
            this.kingCombatProgressTicks = 0;
        }
        if (this.kingCombatSearchCooldown > 0) {
            this.kingCombatSearchCooldown--;
        }
        if (this.king.kingCombatWaypoint == null
                ? this.kingCombatSearchCooldown <= 0
                : --this.kingCombatWaypointTicks <= 0
                || this.king.position().distanceToSqr(this.king.kingCombatWaypoint) < 16.0D) {
            this.selectKingCombatWaypoint(target);
        }
        if (this.king.kingCombatWaypoint != null) {
            double speed = this.king.projectilePressure >= 30 ? 1.4D : 1.15D;
            this.king.getMoveControl().setWantedPosition(this.king.kingCombatWaypoint.x,
                    this.king.kingCombatWaypoint.y, this.king.kingCombatWaypoint.z, speed);
        }
    }

    private void startLandingStomp(ServerLevel level, LivingEntity target) {
        this.king.attackScheduler.cancel(RoyalAttackLane.BODY);
        this.king.attackScheduler.resetCooldown("stomp");
        this.king.beginRoyalAttack("stomp", RoyalAttackLane.BODY, this.king.bodyAttacks.stompCooldownForPhase(false),
                LANDING_STOMP_WINDUP_TICKS, 1, LANDING_IMPACT_TICKS - LANDING_STOMP_WINDUP_TICKS - 1, new RoyalAttackScheduler.Action() {
                    @Override public void onStart() {
                        KingCombatMovement.this.king.triggerAnim("body_action", "stomp");
                        KingCombatMovement.this.king.playRoyalSound(AntarchySoundEvents.KING_ROAR.get(), 0.68F);
                    }
                    @Override public void onWindup(int elapsedTicks, int remainingTicks) {
                        KingCombatMovement.this.king.bodyAttacks.tickStompWindup(level, elapsedTicks, remainingTicks);
                    }
                    @Override public void onActive(int elapsedTicks) {
                        KingCombatMovement.this.king.bodyAttacks.performStomp(level, target);
                    }
                });
    }

    void beginKingLanding(LivingEntity target) {
        this.kingLandingWaypoint = this.findKingLandingPoint(target);
        if (this.kingLandingWaypoint != null) {
            this.king.kingLandingStage = KingLandingStage.TELEGRAPH;
            this.kingLandingStageTicks = LANDING_TELEGRAPH_TICKS;
            this.king.kingCombatWaypoint = null;
            this.king.playRoyalSound(AntarchySoundEvents.KING_ROAR.get(), 1.12F);
        } else {
            this.kingLandingWaypoint = null;
            this.king.groundAssaultCooldownTicks = 100;
            this.king.kingLandingRetryTicks = KingEntity.LANDING_RETRY_TICKS;
            this.king.kingLandingSearchFailedTicks = KingEntity.LANDING_RETRY_TICKS;
        }
    }

    void beginKingTakeoff(LivingEntity target) {
        this.king.kingLandingStage = KingLandingStage.TAKEOFF;
        this.kingLandingStageTicks = TAKEOFF_TICKS;
        this.king.triggerAnim("wing_action", "wing_gust");
        this.king.playRoyalSound(AntarchySoundEvents.KING_WING_FLAP.get(), 0.92F);
        this.king.setRoyalFlying(true);
    }

    private void tickKingLandingIndicator() {
        if (!(this.king.level() instanceof ServerLevel level) || this.kingLandingWaypoint == null
                || this.king.tickCount % 2 != 0) {
            return;
        }
        double progress = this.king.kingLandingStage == KingLandingStage.TELEGRAPH
                ? 1.0D - this.kingLandingStageTicks / (double) LANDING_TELEGRAPH_TICKS : 1.0D;
        double radius = Mth.lerp(progress, 4.0D, this.king.bodyAttacks.stompRadius());
        for (int index = 0; index < 36; index++) {
            double angle = Mth.TWO_PI * index / 36.0D;
            Vec3 indicator = this.kingLandingWaypoint.add(GravityRotationUtil.vecPlayerToWorld(
                    0.0D, 0.2D, 0.0D, GravityApi.getGravityDirection(this.king)));
            level.sendParticles(this.king.royalParticle(ParticleTypes.ELECTRIC_SPARK),
                    this.kingLandingWaypoint.x + Math.cos(angle) * radius,
                    indicator.y,
                    this.kingLandingWaypoint.z + Math.sin(angle) * radius,
                    1, 0.0D, 0.02D, 0.0D, 0.0D);
        }
    }

    @Nullable
    private Vec3 findKingLandingPoint(LivingEntity target) {
        Vec3 away = this.king.position().subtract(target.position()).multiply(1.0D, 0.0D, 1.0D);
        double baseAngle = away.lengthSqr() > 1.0E-4D ? Math.atan2(away.z, away.x) : this.king.getRandom().nextDouble() * Mth.TWO_PI;
        double[] radii = {20.0D, 23.0D, 17.0D, 13.0D, 9.0D, 6.0D, 0.0D};
        int routeChecks = 0;
        Vec3 unroutedCandidate = null;
        for (int angleIndex = 0; angleIndex < 16; angleIndex++) {
            double angle = baseAngle + angleIndex * Mth.TWO_PI / 16.0D;
            for (double radius : radii) {
                double x = target.getX() + Math.cos(angle) * radius;
                double z = target.getZ() + Math.sin(angle) * radius;
                double y = GravityApi.isGravityInverted(this.king)
                        ? target.position().y - 0.1D
                        : this.king.groundYBelow(x, z, target.getY() + 1.0D) + 0.1D;
                Vec3 candidate = new Vec3(x, y, z);
                AABB box = this.king.getBoundingBox().move(
                        candidate.x - this.king.getX(), candidate.y - this.king.getY(), candidate.z - this.king.getZ());
                if (!this.king.royalBoxClear(box)) {
                    continue;
                }
                if (unroutedCandidate == null) {
                    unroutedCandidate = candidate;
                }
                if (this.clearKingLandingRoute(candidate) || ++routeChecks >= LANDING_ROUTE_CHECK_LIMIT) {
                    return routeChecks >= LANDING_ROUTE_CHECK_LIMIT ? unroutedCandidate : candidate;
                }
            }
        }
        if (unroutedCandidate != null) {
            return unroutedCandidate;
        }
        double fallbackY = GravityApi.isGravityInverted(this.king)
                ? target.position().y - 0.1D
                : this.king.groundYBelow(target.getX(), target.getZ(), target.getY() + 1.0D) + 0.1D;
        Vec3 fallback = new Vec3(target.getX(), fallbackY, target.getZ());
        AABB fallbackBox = this.king.getBoundingBox().move(
                fallback.x - this.king.getX(), fallback.y - this.king.getY(), fallback.z - this.king.getZ());
        if (this.king.royalBoxClear(fallbackBox)) {
            return fallback;
        }
        double directY = GravityApi.isGravityInverted(this.king)
                ? this.king.position().y - 0.1D
                : this.king.groundYBelow(this.king.getX(), this.king.getZ()) + 0.1D;
        Vec3 direct = new Vec3(this.king.getX(), directY, this.king.getZ());
        AABB directBox = this.king.getBoundingBox().move(
                direct.x - this.king.getX(), direct.y - this.king.getY(), direct.z - this.king.getZ());
        return this.king.royalBoxClear(directBox) ? direct : null;
    }

    private boolean clearKingLandingRoute(Vec3 destination) {
        Vec3 start = this.king.position();
        AABB bounds = this.king.getBoundingBox();
        for (int sample : LANDING_ROUTE_SAMPLE_ORDER) {
            Vec3 point = start.lerp(destination, sample / (double) LANDING_ROUTE_SAMPLES);
            AABB box = bounds.move(point.x - this.king.getX(), point.y - this.king.getY(), point.z - this.king.getZ());
            if (!this.king.royalBoxClear(box)) {
                return false;
            }
        }
        return true;
    }

    private double kingAerialWaypointY(double x, double z, LivingEntity target, double hoverOffset) {
        double groundY = this.king.groundYBelow(x, z, target.getY() + 1.0D);
        double desired = target.getY() + hoverOffset;
        return Mth.clamp(desired, groundY + RoyalBossEntity.FLYING_MIN_HOVER,
                Math.max(groundY + RoyalBossEntity.FLYING_MAX_HOVER_ABOVE_GROUND, desired));
    }

    private void selectKingCombatWaypoint(LivingEntity target) {
        Vec3 radial = this.king.position().subtract(target.position()).multiply(1.0D, 0.0D, 1.0D);
        if (radial.lengthSqr() < 1.0E-4D) {
            radial = new Vec3(1.0D, 0.0D, 0.0D);
        }
        radial = radial.normalize();
        double range;
        if (this.king.activeDecree instanceof ShowNoMercyDecree) {
            range = SHOW_NO_MERCY_ORBIT_RANGE;
        } else if (this.king.activeDecree instanceof FightMeCowardDecree) {
            range = FIGHT_ME_ORBIT_RANGE;
        } else if (this.king.activeDecree instanceof ComeNoCloserDecree || this.king.projectilePressure >= 30 || this.kingBeamReady()) {
            range = KING_BEAM_ORBIT_RANGE;
        } else {
            range = this.aerialCombatRangeForPhase();
        }
        double rangeVariance = range >= KING_BEAM_ORBIT_RANGE ? 4.0D : -6.0D;
        double currentAngle = Math.atan2(radial.z, radial.x);
        Vec3 orbitWaypoint = null;
        boolean treeBoundCombat = this.king.treePatrolBound && this.king.treePatrolCenter != null;
        double boundaryRadius = treeBoundCombat
                ? Math.max(32.0D, AntarchySettings.royalBoundaryRadius()) - this.king.getBbWidth() * 0.5D
                : Double.POSITIVE_INFINITY;
        double hoverOffset = this.king.activeDecree instanceof ShowNoMercyDecree ? SHOW_NO_MERCY_HOVER_OFFSET
                : this.king.phase() == Phase.ONE ? 8.0D : this.king.phase() == Phase.TWO ? 6.0D : 4.0D;
        for (int angleAttempt = 0; angleAttempt < 4 && orbitWaypoint == null; angleAttempt++) {
            double angle = currentAngle + this.king.kingStrafeDirection * COMBAT_ORBIT_ANGLE_STEP * (angleAttempt + 1);
            double candidateRange = range + (angleAttempt % 2 == 0 ? 0.0D : rangeVariance);
            double x = target.getX() + Math.cos(angle) * candidateRange;
            double z = target.getZ() + Math.sin(angle) * candidateRange;
            double y = this.kingAerialWaypointY(x, z, target, hoverOffset);
            Vec3 candidate = new Vec3(x, y, z);
            if (treeBoundCombat) {
                double dx = x - this.king.treePatrolCenter.x;
                double dz = z - this.king.treePatrolCenter.z;
                if (dx * dx + dz * dz > boundaryRadius * boundaryRadius) {
                    continue;
                }
            }
            if (this.king.treePatrol.clearTreePatrolPath(candidate)) {
                orbitWaypoint = candidate;
            }
        }
        if (orbitWaypoint == null && treeBoundCombat) {
            this.king.kingStrafeDirection *= -1;
            double angle = currentAngle + this.king.kingStrafeDirection * COMBAT_ORBIT_ANGLE_STEP;
            double x = target.getX() + Math.cos(angle) * range;
            double z = target.getZ() + Math.sin(angle) * range;
            double y = this.kingAerialWaypointY(x, z, target, hoverOffset);
            Vec3 candidate = new Vec3(x, y, z);
            double dx = candidate.x - this.king.treePatrolCenter.x;
            double dz = candidate.z - this.king.treePatrolCenter.z;
            if (dx * dx + dz * dz <= boundaryRadius * boundaryRadius
                    && this.king.treePatrol.clearTreePatrolPath(candidate)) {
                orbitWaypoint = candidate;
            }
        }
        if (orbitWaypoint == null) {
            double angle = currentAngle + this.king.kingStrafeDirection * COMBAT_ORBIT_ANGLE_STEP;
            double x = target.getX() + Math.cos(angle) * range;
            double z = target.getZ() + Math.sin(angle) * range;
            double y = this.kingAerialWaypointY(x, z, target, hoverOffset);
            orbitWaypoint = new Vec3(x, y, z);
            if (treeBoundCombat) {
                orbitWaypoint = this.findRiseInPlaceWaypoint();
            }
        }
        this.king.kingCombatWaypoint = orbitWaypoint;
        this.kingCombatSearchCooldown = orbitWaypoint == null ? KING_COMBAT_SEARCH_RETRY_TICKS : 0;
        this.kingCombatWaypointTicks = COMBAT_WAYPOINT_MIN_TICKS
                + this.king.getRandom().nextInt(COMBAT_WAYPOINT_VARIANCE + 1);
        this.kingCombatProgressPosition = this.king.position();
        this.kingCombatProgressTicks = 0;
    }

    @Nullable
    private Vec3 findRiseInPlaceWaypoint() {
        double risenY = Math.min(this.king.getY() + 16.0D, this.king.treePatrolMaximumY);
        if (risenY - this.king.getY() < 4.0D) {
            return null;
        }
        Vec3 risen = new Vec3(this.king.getX(), risenY, this.king.getZ());
        return this.king.treePatrol.clearTreePatrolPath(risen) ? risen : null;
    }

    private boolean kingBeamReady() {
        if (this.king.royalBeamVolleyGapActive() && !this.anyKingHeadShooting()) {
            return false;
        }
        for (RoyalHead.Slot slot : RoyalHead.Slot.values()) {
            RoyalHead head = this.king.royalHead(slot);
            if (head.shooting() || this.king.attackScheduler.cooldown("beam_" + slot.name()) <= 0) {
                return true;
            }
        }
        return false;
    }

    private boolean anyKingHeadShooting() {
        for (RoyalHead.Slot slot : RoyalHead.Slot.values()) {
            if (this.king.royalHead(slot).shooting()) {
                return true;
            }
        }
        return false;
    }

    void resetKingCombatMovement() {
        this.king.kingLandingStage = KingLandingStage.AERIAL;
        this.kingLandingStageTicks = 0;
        this.kingLandingWaypoint = null;
        this.king.kingCombatWaypoint = null;
        this.kingCombatProgressPosition = null;
        this.kingCombatWaypointTicks = 0;
        this.kingCombatProgressTicks = 0;
        this.kingCombatSearchCooldown = 0;
        this.kingGroundCombatWaypoint = null;
        this.kingGroundCombatWaypointTicks = 0;
        if (this.king.groundAssaultCooldownTicks <= 0) {
            this.king.groundAssaultCooldownTicks = 400;
        }
    }

    private void selectKingGroundCombatWaypoint(LivingEntity target) {
        Vec3 radial = this.king.position().subtract(target.position()).multiply(1.0D, 0.0D, 1.0D);
        if (radial.lengthSqr() < 1.0E-4D) {
            radial = new Vec3(1.0D, 0.0D, 0.0D);
        }
        radial = radial.normalize();
        Vec3 tangent = new Vec3(-radial.z * this.king.kingStrafeDirection, 0.0D,
                radial.x * this.king.kingStrafeDirection);
        double distance = this.king.activeDecree instanceof CloseQuartersDecree
                ? CLOSE_QUARTERS_WAYPOINT_DISTANCE + this.king.getRandom().nextDouble() * CLOSE_QUARTERS_WAYPOINT_VARIANCE
                : GROUND_COMBAT_BITE_DISTANCE + this.king.getRandom().nextDouble() * GROUND_COMBAT_BITE_VARIANCE;
        Vec3 candidate = target.position().add(radial.scale(distance)).add(tangent.scale(4.0D));
        Vec3 waypoint = this.kingGroundPoint(candidate.x, candidate.z, target);
        AABB box = this.king.getBoundingBox().move(waypoint.x - this.king.getX(), waypoint.y - this.king.getY(), waypoint.z - this.king.getZ());
        if (!this.king.royalBoxClear(box)) {
            Vec3 radialOnly = target.position().add(radial.scale(distance));
            waypoint = this.kingGroundPoint(radialOnly.x, radialOnly.z, target);
            box = this.king.getBoundingBox().move(waypoint.x - this.king.getX(), waypoint.y - this.king.getY(), waypoint.z - this.king.getZ());
        }
        this.kingGroundCombatWaypoint = this.king.royalBoxClear(box) ? waypoint : this.king.position();
        this.kingGroundCombatWaypointTicks = GROUND_COMBAT_WAYPOINT_MIN_TICKS
                + this.king.getRandom().nextInt(GROUND_COMBAT_WAYPOINT_VARIANCE + 1);
        if (this.king.getRandom().nextInt(4) == 0) {
            this.king.kingStrafeDirection *= -1;
        }
    }

    private Vec3 kingGroundPoint(double x, double z, LivingEntity target) {
        double y = GravityApi.isGravityInverted(this.king)
                ? target.getY()
                : this.king.groundYBelow(x, z, Math.max(this.king.getY(), target.getY()) + 1.0D);
        return new Vec3(x, y, z);
    }

    private int groundAssaultTicksForPhase() {
        return switch (this.king.phase()) {
            case ONE -> GROUND_ASSAULT_TICKS;
            case TWO -> GROUND_ASSAULT_TICKS + 40;
            case THREE -> GROUND_ASSAULT_TICKS + 80;
        };
    }

    private double aerialCombatRangeForPhase() {
        return switch (this.king.phase()) {
            case ONE -> 34.0D;
            case TWO -> 29.0D;
            case THREE -> 24.0D;
        };
    }
}
