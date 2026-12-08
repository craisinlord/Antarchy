package com.craisinlord.antarchy.content.entity.brutalfly;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

final class BrutalflyCocoon {
    private static final int COCOON_HATCH_ANIM_TICKS = 40;
    private static final int COCOON_IDLE_ANIM_TICKS = 70;
    private static final int POST_COCOON_INVULNERABLE_TICKS = 100;
    private static final int AUTO_HATCH_INTERVAL_TICKS = 20 * 60 * 5;
    private static final int AUTO_HATCH_JITTER_TICKS = 20 * 60;
    private static final int AUTO_HATCH_CHECK_TICKS = 20;
    private static final double AUTO_HATCH_PLAYER_RANGE = 32.0D;
    private static final double AUTO_HATCH_GROUP_RANGE = 48.0D;
    private final BrutalflyEntity brutalfly;

    BrutalflyCocoon(BrutalflyEntity brutalfly) {
        this.brutalfly = brutalfly;
    }

    void tickCocoon() {
        if (this.brutalfly.cocoonHitCooldownTicks > 0) {
            this.brutalfly.cocoonHitCooldownTicks--;
        }

        if (this.brutalfly.anchorPos != null) {
            this.brutalfly.setPos(this.brutalfly.anchorPos.getX() + 0.5D, this.brutalfly.anchorPos.getY() - 1.5D, this.brutalfly.anchorPos.getZ() + 0.5D);
            this.brutalfly.setDeltaMovement(Vec3.ZERO);

            if (!this.brutalfly.isHatching && !this.brutalfly.level().getBlockState(this.brutalfly.anchorPos).is(BlockTags.LOGS)) {
                this.startHatching();
                return;
            }
        }

        if (this.brutalfly.isHatching) {
            if (this.brutalfly.cocoonAnimTicks > 0) {
                this.brutalfly.cocoonAnimTicks--;
            }
            if (this.brutalfly.pendingHatchAnim && this.brutalfly.cocoonAnimTicks <= 0) {
                this.brutalfly.pendingHatchAnim = false;
                this.brutalfly.setAnimationState(BrutalflyEntity.ANIM_COCOON_HATCH);
                this.brutalfly.cocoonAnimTicks = COCOON_HATCH_ANIM_TICKS;
            } else if (!this.brutalfly.pendingHatchAnim && this.brutalfly.cocoonAnimTicks <= 0) {
                this.finishHatch();
            }
            return;
        }

        if (this.brutalfly.autoHatch && this.tickAutoHatch()) {
            return;
        }

        if (this.brutalfly.cocoonAnimTicks > 0) {
            this.brutalfly.cocoonAnimTicks--;
            if (this.brutalfly.cocoonAnimTicks <= 0) {
                this.brutalfly.setAnimationState(BrutalflyEntity.ANIM_COCOON);
            }
            return;
        }

        if (this.brutalfly.getAnimationState() == BrutalflyEntity.ANIM_COCOON_IDLE) {
        } else if (this.brutalfly.tickCount % 200 == 17 && this.brutalfly.getRandom().nextFloat() < 0.4F) {
            this.brutalfly.setAnimationState(BrutalflyEntity.ANIM_COCOON_IDLE);
            this.brutalfly.cocoonAnimTicks = COCOON_IDLE_ANIM_TICKS;
        } else if (this.brutalfly.getAnimationState() != BrutalflyEntity.ANIM_COCOON) {
            this.brutalfly.setAnimationState(BrutalflyEntity.ANIM_COCOON);
        }
    }

    private boolean tickAutoHatch() {
        if (this.brutalfly.tickCount % AUTO_HATCH_CHECK_TICKS != 0) {
            return false;
        }
        if (this.brutalfly.level().getNearestPlayer(this.brutalfly.getX(), this.brutalfly.getY(), this.brutalfly.getZ(), AUTO_HATCH_PLAYER_RANGE,
                EntitySelector.NO_CREATIVE_OR_SPECTATOR) == null) {
            return false;
        }
        this.brutalfly.autoHatchTicks += AUTO_HATCH_CHECK_TICKS;
        int due = AUTO_HATCH_INTERVAL_TICKS + Math.floorMod(this.brutalfly.getUUID().hashCode(), AUTO_HATCH_JITTER_TICKS);
        if (this.brutalfly.autoHatchTicks < due) {
            return false;
        }
        this.startHatching();
        return true;
    }

    private void delayNearbyAutoHatches() {
        for (BrutalflyEntity other : this.brutalfly.level().getEntitiesOfClass(BrutalflyEntity.class,
                this.brutalfly.getBoundingBox().inflate(AUTO_HATCH_GROUP_RANGE),
                fly -> fly != this.brutalfly && fly.autoHatch && fly.isCocooned() && !fly.isHatching)) {
            other.autoHatchTicks = 0;
        }
    }

    void startHatching() {
        if (this.brutalfly.autoHatch && !this.brutalfly.level().isClientSide()) {
            this.delayNearbyAutoHatches();
        }
        this.brutalfly.isHatching = true;
        this.brutalfly.pendingHatchAnim = true;
        this.brutalfly.postCocoonInvulnerableTicks = POST_COCOON_INVULNERABLE_TICKS;
        this.brutalfly.setAnimationState(BrutalflyEntity.ANIM_COCOON_HIT);
        this.brutalfly.cocoonAnimTicks = BrutalflyEntity.COCOON_HIT_ANIM_TICKS;
    }

    private void finishHatch() {
        this.brutalfly.getEntityData().set(BrutalflyEntity.IS_COCOONED, false);
        this.brutalfly.bossEvent.setVisible(true);
        this.brutalfly.isHatching = false;
        this.brutalfly.anchorPos = null;
        this.brutalfly.cocoonHits = 0;
        this.brutalfly.cocoonHitCooldownTicks = 0;
        this.brutalfly.refreshDimensions();
        this.brutalfly.setAnimationState(BrutalflyEntity.ANIM_FLY);
        Player nearbyPlayer = this.brutalfly.level().getNearestPlayer(this.brutalfly, 48.0D);
        if (nearbyPlayer != null && !nearbyPlayer.isCreative() && !nearbyPlayer.isSpectator()) {
            this.brutalfly.setTarget(nearbyPlayer);
        }
        this.brutalfly.spitCooldown = 0;
    }
}
