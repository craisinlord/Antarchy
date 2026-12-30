package com.craisinlord.antarchy.content.entity.ant;

import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

final class AntMarching {
    private static final double MARCH_SEARCH_RADIUS = 12.0D;
    private static final double MARCH_LEADER_LOST_DISTANCE_SQR = 400.0D;
    private static final int MARCH_FOLLOW_REPATH_TICKS = 6;
    private static final int MARCH_URGENT_REPATH_TICKS = 2;
    private static final int MARCH_REPATH_FAILURE_TICKS = 10;
    private static final double MARCH_FOLLOW_SPEED = 0.98D;
    private static final double MARCH_FOLLOW_CATCHUP_SPEED = 1.14D;
    private final BaseAntEntity entity;
    private int nextMarchUrgentRepathTick;

    AntMarching(BaseAntEntity entity) {
        this.entity = entity;
    }

    void refreshMarch() {
        this.validateMarchState();
        if (this.entity.isInMarch()) {
            return;
        }

        if (this.tryJoinNearbyMarch()) {
            return;
        }

        this.startOwnMarch();
    }

    private void validateMarchState() {
        if (!this.entity.isInMarch()) {
            return;
        }

        if (!(this.entity.level() instanceof ServerLevel serverLevel)) {
            if (!this.entity.isMarchLeader()) {
                this.leaveMarch();
            }
            return;
        }

        AntMarchManager manager = this.entity.marchManager(serverLevel);
        if (this.entity.isMarchLeader()) {
            if (manager.getLeader(this.entity.marchLeaderUuid) != this.entity) {
                manager.register(this.entity.marchLeaderUuid, 0, this.entity);
            }
            return;
        }

        if (manager.getPredecessor(this.entity.marchLeaderUuid, this.entity.marchOrder + 1) != this.entity) {
            this.entity.marchLeaderUuid = null;
            this.entity.marchOrder = -1;
            this.entity.nextMarchFollowRepathTick = 0;
            return;
        }

        BaseAntEntity leader = manager.getLeader(this.entity.marchLeaderUuid);
        if (leader == null || !leader.isAlive() || !this.entity.canShareMarchWith(leader)) {
            this.leaveMarch();
            return;
        }

        if (this.entity.distanceToSqr(leader) > MARCH_LEADER_LOST_DISTANCE_SQR) {
            this.leaveMarch();
        }
    }

    private boolean tryJoinNearbyMarch() {
        if (!(this.entity.level() instanceof ServerLevel serverLevel)) {
            return false;
        }

        AntMarchManager manager = this.entity.marchManager(serverLevel);
        List<BaseAntEntity> candidates = manager.getParticipantsNear(this.entity, MARCH_SEARCH_RADIUS, 3.0D);

        BaseAntEntity targetMarchAnt = candidates.stream()
                .filter(ant -> ant.isInMarch() && ant.canAcceptMarchFollower(this.entity) && this.entity.canShareMarchWith(ant))
                .min(Comparator.comparingDouble(this.entity::distanceToSqr))
                .orElse(null);

        if (targetMarchAnt == null) {
            return false;
        }

        BaseAntEntity leader = targetMarchAnt.isMarchLeader()
                ? targetMarchAnt
                : manager.getLeader(targetMarchAnt.marchLeaderUuid);

        if (leader == null || leader == this.entity) {
            return false;
        }

        this.joinMarch(leader, manager.getNextOrder(leader.getUUID()));
        return true;
    }

    private void startOwnMarch() {
        if (this.entity.isInMarch()) {
            return;
        }

        this.entity.marchLeaderUuid = this.entity.getUUID();
        this.entity.marchOrder = 0;
        if (this.entity.level() instanceof ServerLevel serverLevel) {
            this.entity.marchManager(serverLevel).register(this.entity.marchLeaderUuid, this.entity.marchOrder, this.entity);
        }
    }

    private void joinMarch(BaseAntEntity leader, int order) {
        if (this.entity.isInMarch()) {
            this.leaveMarch();
        }
        this.entity.marchLeaderUuid = leader.getUUID();
        this.entity.marchOrder = order;
        this.entity.nextMarchFollowRepathTick = 0;
        if (this.entity.level() instanceof ServerLevel serverLevel) {
            this.entity.marchManager(serverLevel).register(this.entity.marchLeaderUuid, this.entity.marchOrder, this.entity);
        }
    }

    void leaveMarch() {
        if (!this.entity.isInMarch()) {
            return;
        }

        if (this.entity.level() instanceof ServerLevel serverLevel) {
            this.entity.marchManager(serverLevel).unregister(this.entity.marchLeaderUuid, this.entity.marchOrder);
        }
        this.entity.marchLeaderUuid = null;
        this.entity.marchOrder = -1;
        this.entity.nextMarchFollowRepathTick = 0;
    }

    boolean handleMarchFollowing() {
        if (!(this.entity.level() instanceof ServerLevel serverLevel)) {
            return false;
        }

        AntMarchManager manager = this.entity.marchManager(serverLevel);
        BaseAntEntity leader = manager.getLeader(this.entity.marchLeaderUuid);
        if (leader == null) {
            this.leaveMarch();
            return false;
        }

        BaseAntEntity predecessor = manager.getPredecessor(this.entity.marchLeaderUuid, this.entity.marchOrder);
        if (predecessor == null) {
            predecessor = leader;
        }

        Vec3 followTarget = this.getMarchFollowTarget(predecessor);
        double distanceToTarget = this.entity.distanceToSqr(followTarget.x, followTarget.y, followTarget.z);
        boolean navDone = this.entity.getNavigation().isDone();
        boolean urgent = navDone || distanceToTarget > 4.0D;
        if (distanceToTarget > 0.04D
                && this.entity.tickCount >= (urgent ? this.nextMarchUrgentRepathTick : this.entity.nextMarchFollowRepathTick)
                && !(navDone && this.entity.blockPosition().equals(BlockPos.containing(followTarget.x, followTarget.y, followTarget.z)))) {
            double followSpeed = distanceToTarget > 4.0D ? MARCH_FOLLOW_CATCHUP_SPEED : MARCH_FOLLOW_SPEED;
            boolean moved = this.entity.getNavigation().moveTo(followTarget.x, followTarget.y, followTarget.z, followSpeed);
            Path path = this.entity.getNavigation().getPath();
            if (!moved || (navDone && (path == null || !path.canReach()))) {
                this.entity.nextMarchFollowRepathTick = this.entity.tickCount + MARCH_REPATH_FAILURE_TICKS;
                this.nextMarchUrgentRepathTick = this.entity.nextMarchFollowRepathTick;
            } else {
                this.entity.nextMarchFollowRepathTick = this.entity.tickCount + MARCH_FOLLOW_REPATH_TICKS;
                this.nextMarchUrgentRepathTick = this.entity.tickCount + MARCH_URGENT_REPATH_TICKS;
            }
        }
        return true;
    }

    private Vec3 getMarchFollowTarget(BaseAntEntity predecessor) {
        Vec3 direction = predecessor.getDeltaMovement();
        Vec3 horizontal = new Vec3(direction.x, 0.0D, direction.z);
        if (horizontal.lengthSqr() < 1.0E-4D) {
            float yawRadians = predecessor.getYRot() * ((float) Math.PI / 180.0F);
            horizontal = new Vec3(-Mth.sin(yawRadians), 0.0D, Mth.cos(yawRadians));
        }
        if (horizontal.lengthSqr() < 1.0E-4D) {
            horizontal = new Vec3(0.0D, 0.0D, 1.0D);
        }

        return predecessor.position().subtract(horizontal.normalize().scale(0.85D)).add(0.0D, 0.05D, 0.0D);
    }
}
