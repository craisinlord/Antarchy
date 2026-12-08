package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.gravity.GravityApi;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

final class QueenGravityEffects {
    private static final int MOMENTUM_LOCK_DURATION = 90;
    private static final double CRUSHING_GRAVITY_STRENGTH = 0.12D;
    private static final int ACCELERATION_DURATION = 360;
    private static final int ACCELERATION_MAJOR_BLOCK_TICKS = 100;
    private static final int[] FROZEN_VOLLEY_FIRE_TICKS = {15, 35, 55};
    private static final int FROZEN_VOLLEY_RELEASE_DELAY_TICKS = 10;
    private final QueenEntity queen;
    private int momentumLockAgeTicks;

    QueenGravityEffects(QueenEntity queen) {
        this.queen = queen;
    }

    private boolean queenCanForceMove(Entity entity) {
        return entity != this.queen && !QueenEntity.isFieldImmune(entity)
                && !(entity instanceof Player player && (player.isCreative() || player.isSpectator()));
    }

    void startMomentumLock(ServerLevel level) {
        this.queen.momentumLockCooldownTicks = this.queen.scaledRoyalCooldown(QueenEntity.MOMENTUM_LOCK_COOLDOWN);
        this.queen.royalEffects.start("momentum_lock", MOMENTUM_LOCK_DURATION, () -> {
            this.queen.frozenVelocities.clear();
            this.queen.frozenPositions.clear();
            this.momentumLockAgeTicks = 0;
            this.queen.frozenVolleyReleaseTicks = 0;
            this.queen.stopRoyalBeamsForDirectedAttack();
            this.queen.getNavigation().stop();
            for (Entity entity : level.getEntitiesOfClass(Entity.class,
                    this.queen.queenEffectBounds(QueenEntity.MOMENTUM_LOCK_RADIUS),
                    entity -> this.queen.withinQueenEffectRange(entity, QueenEntity.MOMENTUM_LOCK_RADIUS))) {
                if (!this.queenCanForceMove(entity)) {
                    continue;
                }
                Vec3 velocity = entity instanceof ServerPlayer
                        ? new Vec3(entity.getX() - entity.xo, entity.getY() - entity.yo, entity.getZ() - entity.zo)
                        : entity.getDeltaMovement();
                this.queen.frozenVelocities.put(entity.getUUID(), velocity);
                this.queen.frozenPositions.put(entity.getUUID(), entity.position());
            }
        }, this::tickMomentumLockEffect, () -> {
            for (Map.Entry<UUID, Vec3> entry : this.queen.frozenVelocities.entrySet()) {
                Entity entity = level.getEntity(entry.getKey());
                if (entity != null && entity.isAlive()) {
                    if (entity instanceof ServerPlayer player) {
                        GravityApi.setWorldVelocity(player, entry.getValue());
                        player.hurtMarked = true;
                    } else {
                        entity.setDeltaMovement(entry.getValue());
                    }
                    entity.hasImpulse = true;
                }
            }
            this.queen.frozenVelocities.clear();
            this.queen.frozenPositions.clear();
            this.queen.frozenVolleyReleaseTicks = FROZEN_VOLLEY_RELEASE_DELAY_TICKS;
            this.queen.startRoyalRecovery(35);
        });
        this.queen.playRoyalSound(AntarchySoundEvents.QUEEN_ROAR.get(), 0.5F);
    }

    private void tickMomentumLockEffect() {
        if (!(this.queen.level() instanceof ServerLevel level)) {
            return;
        }
        this.momentumLockAgeTicks++;
        RoyalHead.Slot[] slots = RoyalHead.Slot.values();
        for (int index = 0; index < FROZEN_VOLLEY_FIRE_TICKS.length && index < slots.length; index++) {
            if (this.momentumLockAgeTicks == FROZEN_VOLLEY_FIRE_TICKS[index]) {
                this.queen.frozenVolley.fireFrozenVolleyBolt(level, this.queen.royalHead(slots[index]));
            }
        }
        for (Iterator<Map.Entry<UUID, Vec3>> iterator = this.queen.frozenVelocities.entrySet().iterator(); iterator.hasNext();) {
            Map.Entry<UUID, Vec3> entry = iterator.next();
            Entity entity = level.getEntity(entry.getKey());
            if (entity == null || !entity.isAlive()) {
                iterator.remove();
                this.queen.frozenPositions.remove(entry.getKey());
                continue;
            }
            Vec3 lockedPosition = this.queen.frozenPositions.get(entry.getKey());
            if (lockedPosition != null && entity.position().distanceToSqr(lockedPosition) > 1.0E-6D) {
                entity.teleportTo(lockedPosition.x, lockedPosition.y, lockedPosition.z);
            }
            entity.setDeltaMovement(Vec3.ZERO);
            entity.fallDistance = 0.0F;
            entity.hasImpulse = true;
            if (this.queen.tickCount % 6 == 0) {
                level.sendParticles(this.queen.royalParticle(ParticleTypes.END_ROD), entity.getX(), entity.getY() + entity.getBbHeight() * 0.5D, entity.getZ(),
                        2, 0.2D, 0.2D, 0.2D, 0.0D);
            }
        }
    }

    void tickCrushingGravity() {
        if (!this.queen.royalEffects.active("crushing_gravity")) {
            return;
        }
        if (!(this.queen.level() instanceof ServerLevel level)) {
            return;
        }
        for (Entity entity : level.getEntitiesOfClass(Entity.class,
                this.queen.queenEffectBounds(QueenEntity.CRUSHING_GRAVITY_RADIUS),
                entity -> this.queen.withinQueenEffectRange(entity, QueenEntity.CRUSHING_GRAVITY_RADIUS))) {
            if (!this.queenCanForceMove(entity)) {
                continue;
            }
            double downSign = GravityApi.isGravityInverted(entity) ? 1.0D : -1.0D;
            if (entity instanceof ServerPlayer player) {
                if (level.getGameTime() % RoyalBlackHoleEntity.PLAYER_PUSH_INTERVAL_TICKS == 0L && !player.isPassenger()) {
                    RoyalBlackHoleEntity.pushPlayer(player,
                            new Vec3(0.0D, downSign * CRUSHING_GRAVITY_STRENGTH * RoyalBlackHoleEntity.PLAYER_PUSH_INTERVAL_TICKS, 0.0D),
                            QueenEntity.CRUSHING_PLAYER_MAX_SPEED);
                }
            } else {
                entity.setDeltaMovement(entity.getDeltaMovement().add(0.0D, downSign * CRUSHING_GRAVITY_STRENGTH, 0.0D));
                entity.hasImpulse = true;
            }
            if (entity instanceof LivingEntity living && this.queen.tickCount % 8 == 0) {
                this.queen.spawnCrushingGravityArrow(level, living, downSign, 1.0D);
            }
        }
        if (this.queen.tickCount % 8 == 0) {
            level.sendParticles(this.queen.royalParticle(QueenEntity.ACCEL_DUST), this.queen.getX(), this.queen.getY() + 1.0D, this.queen.getZ(), 20,
                    QueenEntity.CRUSHING_GRAVITY_RADIUS * 0.5D, 1.0D, QueenEntity.CRUSHING_GRAVITY_RADIUS * 0.5D, 0.0D);
        }
    }

    void startRoyalAcceleration() {
        this.queen.accelerationCooldownTicks = this.queen.scaledRoyalCooldown(QueenEntity.ACCELERATION_COOLDOWN);
        this.queen.royalEffects.start("acceleration", ACCELERATION_DURATION, () -> {
            this.queen.setRoyalAccelerated(true);
            this.queen.accelerationMajorBlockTicks = ACCELERATION_MAJOR_BLOCK_TICKS;
            this.queen.playRoyalSound(AntarchySoundEvents.QUEEN_ROAR.get(), 1.4F);
            applyAccelModifier(this.queen.getAttribute(Attributes.MOVEMENT_SPEED), QueenEntity.ACCEL_SPEED_ID);
            applyAccelModifier(this.queen.getAttribute(Attributes.FLYING_SPEED), QueenEntity.ACCEL_FLY_ID);
        }, this::tickRoyalAccelerationEffect, () -> {
            this.queen.setRoyalAccelerated(false);
            removeAccelModifier(this.queen.getAttribute(Attributes.MOVEMENT_SPEED), QueenEntity.ACCEL_SPEED_ID);
            removeAccelModifier(this.queen.getAttribute(Attributes.FLYING_SPEED), QueenEntity.ACCEL_FLY_ID);
            this.queen.startRoyalRecovery(30);
        });
    }

    private static void applyAccelModifier(AttributeInstance attribute, ResourceLocation id) {
        UUID uuid = UUID.nameUUIDFromBytes(id.toString().getBytes(StandardCharsets.UTF_8));
        if (attribute == null || attribute.getModifier(uuid) != null) {
            return;
        }
        attribute.addTransientModifier(new AttributeModifier(uuid, id.toString(), 0.9D, AttributeModifier.Operation.MULTIPLY_BASE));
    }

    static void removeAccelModifier(AttributeInstance attribute, ResourceLocation id) {
        if (attribute != null) {
            attribute.removeModifier(UUID.nameUUIDFromBytes(id.toString().getBytes(StandardCharsets.UTF_8)));
        }
    }

    private void tickRoyalAccelerationEffect() {
        if (this.queen.accelerationMajorBlockTicks > 0) {
            this.queen.accelerationMajorBlockTicks--;
        }
        if (!this.queen.isRoyalAccelerated()) {
            return;
        }
        if (this.queen.level() instanceof ServerLevel level && this.queen.tickCount % 2 == 0) {
            level.sendParticles(this.queen.royalParticle(QueenEntity.ACCEL_DUST),
                    this.queen.getX() + (this.queen.getRandom().nextDouble() - 0.5D) * this.queen.getBbWidth(),
                    this.queen.getY() + this.queen.getRandom().nextDouble() * this.queen.getBbHeight(),
                    this.queen.getZ() + (this.queen.getRandom().nextDouble() - 0.5D) * this.queen.getBbWidth(),
                    6, 0.4D, 0.6D, 0.4D, 0.02D);
        }
    }
}
