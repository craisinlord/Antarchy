package com.craisinlord.antarchy.content.entity.nightmare;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class NightmareSwoop {
    private static final int SWOOP_WINDUP = 1;
    private static final int SWOOP_DIVE = 2;
    private static final int SWOOP_WINDUP_TICKS = 14;
    private static final int SWOOP_MAX_DIVE_TICKS = 40;
    private static final int SWOOP_RECOVERY_TICKS = 24;
    private static final int SWOOP_CRASH_RECOVERY_TICKS = 40;
    private static final int SWOOP_CLIP_TICKS = 20;
    private static final int SWOOP_FAILED_RETRY_TICKS = 40;
    private static final int SWOOP_REPEAT_CHANCE_DIVISOR = 4;
    private static final double SWOOP_SPEED = 1.1D;
    private static final double SWOOP_OVERSHOOT_SPEED = 1.0D;
    private static final double SWOOP_OVERSHOOT = 7.0D;
    private static final double SWOOP_MIN_RANGE_SQR = 64.0D;
    private static final double SWOOP_MAX_RANGE_SQR = 400.0D;
    private static final double SWOOP_MAX_VERTICAL = 10.0D;
    private static final double SWOOP_CLIP_LEAD_BLOCKS = 13.0D;
    private static final double SWOOP_COMMIT_ARC_DOT = 0.6D;
    private static final float SWOOP_DAMAGE_MULTIPLIER = 1.2F;
    private final NightmareEntity nightmare;
    private int swoopTicks;
    private double swoopTravelled;
    private double swoopStrikeDistance;
    private boolean swoopClipStarted;
    private boolean swoopRepeatAllowed;
    @Nullable
    private Vec3 swoopDirection;
    @Nullable
    private Vec3 swoopOvershootDirection;
    private final Set<UUID> swoopHits = new HashSet<>();

    NightmareSwoop(NightmareEntity nightmare) {
        this.nightmare = nightmare;
    }

    boolean canStartSwoop(LivingEntity target) {
        if (this.nightmare.attackCooldown > 0 || this.nightmare.swoopCooldown > 0 || !this.nightmare.isNoGravity() || this.nightmare.unseenTargetTicks > 0) {
            return false;
        }
        if (this.nightmare.lastAttackWasSwoop && !this.swoopRepeatAllowed) {
            return false;
        }
        double horizontalDistanceSqr = this.nightmare.horizontalDistanceToSqr(target);
        return horizontalDistanceSqr >= SWOOP_MIN_RANGE_SQR
                && horizontalDistanceSqr <= SWOOP_MAX_RANGE_SQR
                && Math.abs(this.nightmare.verticalOffsetTo(target)) <= SWOOP_MAX_VERTICAL
                && !this.nightmare.isTooCloseToCeiling();
    }

    void startSwoop() {
        this.nightmare.swoopPhase = SWOOP_WINDUP;
        this.swoopTicks = SWOOP_WINDUP_TICKS;
        this.swoopHits.clear();
        this.nightmare.getNavigation().stop();
        this.nightmare.playSound(AntarchySoundEvents.NIGHTMARE_ROAR.get(), 1.2F, 1.15F + this.nightmare.getRandom().nextFloat() * 0.1F);
    }

    void tickSwoop(@Nullable LivingEntity target) {
        if (this.nightmare.swoopPhase == SWOOP_WINDUP) {
            this.tickSwoopWindup(target);
        } else {
            this.tickSwoopDive();
        }
    }

    private void tickSwoopWindup(@Nullable LivingEntity target) {
        if (target == null) {
            this.finishSwoop(SWOOP_FAILED_RETRY_TICKS, false);
            return;
        }
        this.nightmare.getLookControl().setLookAt(target, NightmareEntity.HEAD_YAW_DEGREES, NightmareEntity.HEAD_PITCH_DEGREES);
        this.nightmare.faceTowardTarget(target, NightmareEntity.FLIGHT_TURN_DEGREES);
        this.nightmare.setDeltaMovement(this.nightmare.getDeltaMovement().scale(0.7D).add(this.nightmare.toWorld(new Vec3(0.0D, 0.03D, 0.0D))));
        if (this.swoopTicks % 3 == 0 && this.nightmare.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(AntarchyObjects.NIGHTMARE_FIRE_FLAME.get(), this.nightmare.getX(), this.nightmare.getY() + 2.0D, this.nightmare.getZ(), 6, 1.0D, 0.5D, 1.0D, 0.01D);
        }
        if (--this.swoopTicks > 0) {
            return;
        }
        Vec3 strike = this.nightmare.getFlyingAttackTargetPos(target);
        Vec3 toStrike = strike.subtract(this.nightmare.position());
        Vec3 localForward = this.nightmare.toLocalPlane(toStrike);
        if (toStrike.lengthSqr() < 1.0E-4D || localForward.lengthSqr() < 1.0E-4D || !this.nightmare.isInFront(target.position(), SWOOP_COMMIT_ARC_DOT)) {
            this.finishSwoop(SWOOP_FAILED_RETRY_TICKS, false);
            return;
        }
        Vec3 horizontal = localForward.normalize();
        Vec3 overshootDirection = this.nightmare.toWorld(new Vec3(horizontal.x, 0.2D, horizontal.z).normalize());
        Vec3 overshootEnd = strike.add(overshootDirection.scale(SWOOP_OVERSHOOT));
        if (!this.isSwoopLaneClear(this.nightmare.position(), strike) || !this.isSwoopLaneClear(strike, overshootEnd)) {
            this.finishSwoop(SWOOP_FAILED_RETRY_TICKS, false);
            return;
        }
        this.nightmare.swoopPhase = SWOOP_DIVE;
        this.swoopTicks = SWOOP_MAX_DIVE_TICKS;
        this.swoopTravelled = 0.0D;
        this.swoopStrikeDistance = toStrike.length();
        this.swoopDirection = toStrike.normalize();
        this.swoopOvershootDirection = overshootDirection;
        this.swoopClipStarted = false;
        this.nightmare.lastAttackWasSwoop = true;
        this.nightmare.playSound(AntarchySoundEvents.NIGHTMARE_FLAP.get(), 1.6F, 0.7F);
    }

    private void tickSwoopDive() {
        if (this.swoopDirection == null || this.swoopOvershootDirection == null) {
            this.finishSwoop(SWOOP_FAILED_RETRY_TICKS, false);
            return;
        }
        boolean crashed = this.swoopTravelled > 0.0D && (this.nightmare.horizontalCollision || this.nightmare.verticalCollision);
        boolean pastStrike = this.swoopTravelled >= this.swoopStrikeDistance;
        if (crashed || --this.swoopTicks <= 0 || this.swoopTravelled >= this.swoopStrikeDistance + SWOOP_OVERSHOOT) {
            this.finishSwoop(crashed ? SWOOP_CRASH_RECOVERY_TICKS : SWOOP_RECOVERY_TICKS, crashed);
            return;
        }
        if (!this.swoopClipStarted && this.swoopStrikeDistance - this.swoopTravelled <= SWOOP_CLIP_LEAD_BLOCKS) {
            this.swoopClipStarted = true;
            this.nightmare.swoopClipTicks = SWOOP_CLIP_TICKS;
            this.nightmare.selectSpecialAnimation(this.nightmare.isPhaseTwo() ? NightmareEntity.SPECIAL_FLY_ATTACK_P2 : NightmareEntity.SPECIAL_FLY_ATTACK);
        }
        double speed = pastStrike ? SWOOP_OVERSHOOT_SPEED : SWOOP_SPEED;
        Vec3 velocity = (pastStrike ? this.swoopOvershootDirection : this.swoopDirection).scale(speed);
        this.nightmare.setDeltaMovement(velocity);
        this.nightmare.needsSync = true;
        this.swoopTravelled += speed;
        this.applySwoopContact(velocity);
    }

    private void applySwoopContact(Vec3 velocity) {
        AABB sweep = this.nightmare.getBoundingBox().expandTowards(velocity).inflate(0.4D);
        float damage = (float) this.nightmare.getAttributeValue(Attributes.ATTACK_DAMAGE) * SWOOP_DAMAGE_MULTIPLIER;
        for (LivingEntity victim : this.nightmare.level().getEntitiesOfClass(LivingEntity.class, sweep, this.nightmare::canTargetEntity)) {
            if (!this.nightmare.hasLineOfSight(victim) || !this.swoopHits.add(victim.getUUID())) {
                continue;
            }
            if (this.nightmare.level() instanceof ServerLevel serverLevel && victim.hurtServer(serverLevel, this.nightmare.nightmareDamageSource(), damage)) {
                this.nightmare.playNightmareBiteSound();
                this.nightmare.applyNightmareStrikeEffects(victim);
                this.nightmare.knockAway(victim, 1.35D, 0.35D);
            }
        }
    }

    private boolean isSwoopLaneClear(Vec3 from, Vec3 to) {
        EntityDimensions dimensions = this.nightmare.getType().getDimensions();
        double length = from.distanceTo(to);
        int samples = Math.max(1, Mth.ceil(length / 2.0D));
        for (int i = 1; i <= samples; i++) {
            Vec3 sample = from.lerp(to, i / (double) samples);
            AABB box = dimensions.makeBoundingBox(sample);
            if (!this.nightmare.level().hasChunksAt(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))
                    || !this.nightmare.level().noCollision(this.nightmare, box)) {
                return false;
            }
        }
        return true;
    }

    private void finishSwoop(int recoveryTicks, boolean crashed) {
        boolean failed = this.nightmare.swoopPhase == SWOOP_WINDUP;
        this.nightmare.swoopPhase = NightmareEntity.SWOOP_NONE;
        this.swoopTicks = 0;
        this.swoopDirection = null;
        this.swoopOvershootDirection = null;
        this.swoopHits.clear();
        if (failed) {
            this.nightmare.swoopCooldown = Math.max(this.nightmare.swoopCooldown, recoveryTicks);
            return;
        }
        this.nightmare.attackRecoveryTicks = recoveryTicks;
        this.nightmare.attackCooldown = Math.max(this.nightmare.attackCooldown, recoveryTicks + 10);
        this.swoopRepeatAllowed = this.nightmare.getRandom().nextInt(SWOOP_REPEAT_CHANCE_DIVISOR) == 0;
        int baseCooldown = 140 + this.nightmare.getRandom().nextInt(80);
        this.nightmare.swoopCooldown = this.nightmare.isPhaseTwo() ? baseCooldown * 3 / 4 : baseCooldown;
        this.nightmare.setDeltaMovement(this.nightmare.getDeltaMovement().scale(crashed ? 0.1D : 0.5D));
        if (crashed) {
            this.nightmare.playSound(SoundEvents.GENERIC_SMALL_FALL, 1.5F, 0.6F);
        }
    }

    void cancelSwoop() {
        this.nightmare.swoopPhase = NightmareEntity.SWOOP_NONE;
        this.swoopTicks = 0;
        this.nightmare.swoopClipTicks = 0;
        this.swoopDirection = null;
        this.swoopOvershootDirection = null;
        this.swoopHits.clear();
    }
}
