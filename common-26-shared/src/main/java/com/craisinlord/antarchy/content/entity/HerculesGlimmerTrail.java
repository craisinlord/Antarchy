package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.content.damage.AntarchyDamageSources;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class HerculesGlimmerTrail {
    private static final int GLIMMER_TRAIL_LINGER_TICKS = 40;
    private static final int GLIMMER_TRAIL_MAX_POINTS = 32;
    private static final double GLIMMER_TRAIL_RADIUS = 1.5D;
    private static final float GLIMMER_TRAIL_DAMAGE = 2.0F;
    private static final int GLIMMER_TRAIL_HIT_INTERVAL = 10;
    private static final double GLIMMER_FOLLOW_UP_RANGE = 36.0D;
    private final HerculesBeetleEntity beetle;
    private int glimmerTrailTicks;
    private final List<Vec3> glimmerTrail = new ArrayList<>();
    private final Map<UUID, Integer> glimmerTrailHits = new HashMap<>();

    HerculesGlimmerTrail(HerculesBeetleEntity beetle) {
        this.beetle = beetle;
    }

    void recordGlimmerTrailPoint() {
        if (this.glimmerTrail.size() >= GLIMMER_TRAIL_MAX_POINTS) {
            this.glimmerTrail.removeFirst();
        }
        this.glimmerTrail.add(this.beetle.position().add(this.beetle.toWorld(0.0D, 0.5D, 0.0D)));
        this.glimmerTrailTicks = GLIMMER_TRAIL_LINGER_TICKS;
    }

    void tickGlimmerTrail() {
        if (this.glimmerTrail.isEmpty()) {
            return;
        }
        if (!(this.beetle.level() instanceof ServerLevel serverLevel) || !this.beetle.isEmpoweredGlimmer() || this.glimmerTrailTicks <= 0) {
            this.glimmerTrail.clear();
            this.glimmerTrailHits.clear();
            return;
        }
        if (this.beetle.chargeTicksRemaining <= 0) {
            this.glimmerTrailTicks--;
        }

        if (this.beetle.tickCount % 4 == 0) {
            int half = (this.glimmerTrail.size() + 1) / 2;
            this.sendGlimmerTrailParticles(serverLevel, 0, half);
            this.sendGlimmerTrailParticles(serverLevel, half, this.glimmerTrail.size());
        }

        float damage = GLIMMER_TRAIL_DAMAGE * this.beetle.glimmerEchoDamageMultiplier();
        for (ServerPlayer player : serverLevel.players()) {
            if (!this.beetle.canHarm(player) || player.distanceToSqr(this.beetle) > 64.0D * 64.0D) {
                continue;
            }
            Integer lastHit = this.glimmerTrailHits.get(player.getUUID());
            if (lastHit != null && this.beetle.tickCount - lastHit < GLIMMER_TRAIL_HIT_INTERVAL) {
                continue;
            }
            AABB reach = player.getBoundingBox().inflate(GLIMMER_TRAIL_RADIUS);
            for (Vec3 point : this.glimmerTrail) {
                if (reach.contains(point)) {
                    player.hurtServer(serverLevel, AntarchyDamageSources.herculesBeetleObliteration(serverLevel, this.beetle), damage);
                    this.glimmerTrailHits.put(player.getUUID(), this.beetle.tickCount);
                    break;
                }
            }
        }

        if (this.glimmerTrailTicks <= 0) {
            this.glimmerTrail.clear();
            this.glimmerTrailHits.clear();
        }
    }

    private void sendGlimmerTrailParticles(ServerLevel serverLevel, int from, int to) {
        if (from >= to) {
            return;
        }
        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;
        for (int i = from; i < to; i++) {
            Vec3 point = this.glimmerTrail.get(i);
            minX = Math.min(minX, point.x);
            minY = Math.min(minY, point.y);
            minZ = Math.min(minZ, point.z);
            maxX = Math.max(maxX, point.x);
            maxY = Math.max(maxY, point.y);
            maxZ = Math.max(maxZ, point.z);
        }
        serverLevel.sendParticles(GlimmerEchoes.dust(), (minX + maxX) * 0.5D, (minY + maxY) * 0.5D, (minZ + maxZ) * 0.5D,
                (to - from) * 2,
                Math.max(0.4D, (maxX - minX) * 0.3D),
                Math.max(0.3D, (maxY - minY) * 0.3D),
                Math.max(0.4D, (maxZ - minZ) * 0.3D),
                0.0D);
    }

    void tryGlimmerFollowUpCharge() {
        if (this.beetle.glimmerFollowUpCharge) {
            this.beetle.glimmerFollowUpCharge = false;
            return;
        }
        if (!this.beetle.isEmpoweredGlimmer()
                || this.beetle.isKnockedDown()
                || this.beetle.isVehicle()
                || this.beetle.isLeashed()
                || !this.beetle.isAlive()
                || this.beetle.getHealth() > this.beetle.getMaxHealth() * 0.5F) {
            return;
        }
        LivingEntity target = this.beetle.getTarget();
        if (target == null || !target.isAlive() || !this.beetle.canAttack(target)
                || this.beetle.distanceToSqr(target) > GLIMMER_FOLLOW_UP_RANGE * GLIMMER_FOLLOW_UP_RANGE) {
            return;
        }
        this.beetle.glimmerFollowUpCharge = true;
        this.beetle.startCharge(target.position().subtract(this.beetle.position()), HerculesBeetleEntity.MAX_CHARGE_TICKS, false);
        if (!this.beetle.isChargeAnimationActive() && this.beetle.getAnimationState() != HerculesBeetleEntity.ANIM_OPEN_WINGS) {
            this.beetle.glimmerFollowUpCharge = false;
        }
    }
}
