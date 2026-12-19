package com.craisinlord.antarchy.content.item;

import com.craisinlord.anthology.multipart.MultipartEntityOwner;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.BossVfx;
import com.craisinlord.antarchy.content.effect.CommandedEntityAccess;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.antarchy.content.entity.royal.RoyalIceSpikeEntity;
import com.craisinlord.antarchy.content.item.royal.RoyalStrikes;
import com.craisinlord.anthology.boss.ground.GroundSurface;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.shake.CameraShakeSync;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class RoyalGuardianSwordAbilities {
    private static final ThreadLocal<Integer> SECONDARY_DAMAGE_DEPTH = ThreadLocal.withInitial(() -> 0);
    private static final ThreadLocal<MeleeAttackContext> MELEE_ATTACK = new ThreadLocal<>();
    private static final float FIRE_SHAKE_INTENSITY = 0.3F;
    private static final int FIRE_SHAKE_DURATION = 7;
    private static final float FIRE_SHAKE_RADIUS = 14.0F;
    private static final float BURST_SCALE = 0.45F;
    private static final float SKY_BOLT_SCALE = 0.7F;
    private static final double SKY_BOLT_HEIGHT = 14.0D;
    private static final int CHAIN_STEP_TICKS = 2;

    private RoyalGuardianSwordAbilities() {
    }

    public static boolean isApplyingSecondaryDamage() {
        return SECONDARY_DAMAGE_DEPTH.get() > 0;
    }

    public static void beginMeleeAttack(Player player, Entity target) {
        Item weapon = player.getMainHandItem().getItem();
        boolean charged = (weapon instanceof RoyalGuardianSwordItem || weapon instanceof RoyalAssailantBattleAxeItem)
                && player.getAttackStrengthScale(0.5F) >= 0.9F;
        MELEE_ATTACK.set(new MeleeAttackContext(player.getUUID(), target.getUUID(), charged));
    }

    public static boolean isChargedMeleeAttack(Player player, LivingEntity target) {
        MeleeAttackContext context = MELEE_ATTACK.get();
        return context != null && context.charged && context.playerId.equals(player.getUUID())
                && (context.targetId.equals(target.getUUID()) || hasPart(target, context.targetId));
    }

    private static boolean hasPart(LivingEntity target, UUID id) {
        if (!(target instanceof MultipartEntityOwner owner)) {
            return false;
        }
        for (Entity part : owner.anthology$getMultipartParts()) {
            if (part != null && part.getUUID().equals(id)) {
                return true;
            }
        }
        return false;
    }

    public static void endMeleeAttack(Player player) {
        MeleeAttackContext context = MELEE_ATTACK.get();
        if (context != null && context.playerId.equals(player.getUUID())) MELEE_ATTACK.remove();
    }

    public static boolean applySecondaryDamage(Player owner, LivingEntity target, float amount) {
        if (amount <= 0.0F || !canDamageTarget(owner, target, false)) {
            return false;
        }
        int depth = SECONDARY_DAMAGE_DEPTH.get();
        SECONDARY_DAMAGE_DEPTH.set(depth + 1);
        EntityMotionSync.invulnerableTime(target, 0);
        try {
            return owner.level() instanceof ServerLevel serverLevel
                    && target.hurtServer(serverLevel, owner.damageSources().playerAttack(owner), amount);
        } finally {
            if (depth == 0) SECONDARY_DAMAGE_DEPTH.remove();
            else SECONDARY_DAMAGE_DEPTH.set(depth);
        }
    }

    public static void discharge(Player owner, LivingEntity primary, ItemStack swordStack) {
        if (!(owner.level() instanceof ServerLevel level) || !canDamageTarget(owner, primary, true)
                || !(swordStack.getItem() instanceof RoyalGuardianSwordItem)
                || !RoyalGuardianSwordItem.isDischargeReady(swordStack, level.getGameTime())) return;

        RoyalGuardianSwordItem.Mode mode = RoyalGuardianSwordItem.getMode(swordStack);
        if (mode == RoyalGuardianSwordItem.Mode.NONE) {
            return;
        }

        switch (mode) {
            case FIRE -> fireImpact(level, owner, primary);
            case FROST -> frostFan(level, owner, primary);
            case STORM -> chainLightning(level, owner, primary);
            case NONE -> {
            }
        }
        RoyalGuardianSwordItem.startDischargeCooldown(swordStack, level.getGameTime());
    }

    private static void fireImpact(ServerLevel level, Player owner, LivingEntity primary) {
        Vec3 center = middle(primary);
        RoyalStrikes.later(level, 1, () -> {
            applySecondaryDamage(owner, primary, (float) AntarchySettings.royalGuardianSwordFirePrimaryDamage());
            if (primary.isAlive()) {
                primary.setRemainingFireTicks(Math.max(primary.getRemainingFireTicks(), 100));
            }
        });
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(4.0D),
                candidate -> candidate != primary && canDamageTarget(owner, candidate, false))) {
            double distance = Math.sqrt(target.distanceToSqr(center));
            float falloff = (float) Math.max(0.25D, 1.0D - distance / 5.0D);
            applySecondaryDamage(owner, target, (float) AntarchySettings.royalGuardianSwordFireSplashDamage() * falloff);
            target.setRemainingFireTicks(Math.max(target.getRemainingFireTicks(), 80));
        }
        if (level.getGameRules().get(GameRules.MOB_GRIEFING)) {
            placeBoundedFire(level, center, 6);
        }
        BossVfx.play(level, BossVfx.KING_BURST + "fire", center, BURST_SCALE);
        RoyalStrikes.show(level, RoyalStrikes.Kind.FIRE, primary.position(), middle(primary));
        level.playSound(null, BlockPos.containing(center), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0F, 1.05F);
        level.playSound(null, BlockPos.containing(center), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0F, 0.7F);
        CameraShakeSync.sendNearby(level, center, FIRE_SHAKE_INTENSITY, FIRE_SHAKE_DURATION, FIRE_SHAKE_RADIUS);
    }

    private static Vec3 middle(LivingEntity target) {
        return target.getBoundingBox().getCenter();
    }

    private static void placeBoundedFire(ServerLevel level, Vec3 center, int cap) {
        int placed = 0;
        BlockPos base = BlockPos.containing(center);
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-2, -1, -2), base.offset(2, 2, 2))) {
            if (placed >= cap) {
                return;
            }
            if (pos.distToCenterSqr(center.x, center.y, center.z) > 7.0D || !level.isEmptyBlock(pos)) {
                continue;
            }
            BlockPos below = pos.below();
            if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                continue;
            }
            BlockState fire = Blocks.FIRE.defaultBlockState();
            if (fire.canSurvive(level, pos) && level.setBlockAndUpdate(pos, fire)) placed++;
        }
    }

    private static void frostFan(ServerLevel level, Player owner, LivingEntity primary) {
        if (primary.isAlive()) {
            primary.setTicksFrozen(Math.min(primary.getTicksRequiredToFreeze(), primary.getTicksFrozen() + 50));
            primary.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), owner);
        }
        Vec3 forward = primary.position().subtract(owner.position()).multiply(1.0D, 0.0D, 1.0D);
        if (forward.lengthSqr() < 1.0E-5D) forward = owner.getLookAngle().multiply(1.0D, 0.0D, 1.0D);
        if (forward.lengthSqr() < 1.0E-5D) forward = new Vec3(0.0D, 0.0D, 1.0D);
        forward = forward.normalize();
        Vec3 side = new Vec3(-forward.z, 0.0D, forward.x);
        Set<UUID> struck = new HashSet<>();
        boolean upsideDown = GravityApi.isGravityInverted(owner);
        for (int distanceStep = 1; distanceStep <= 5; distanceStep++) {
            double distance = distanceStep * 4.0D;
            for (int lane = -1; lane <= 1; lane++) {
                Vec3 point = owner.position().add(forward.scale(distance))
                        .add(side.scale(lane * (distanceStep % 2 == 0 ? 2.0D : 0.0D)));
                if (distanceStep % 2 != 0 && lane != 0) {
                    continue;
                }
                double ground = GroundSurface.height(level, Mth.floor(point.x), Mth.floor(point.z), owner.getY(), upsideDown);
                if (Double.isNaN(ground)) {
                    continue;
                }
                Vec3 spawn = new Vec3(point.x, ground + (upsideDown ? -0.1D : 0.1D), point.z);
                RoyalStrikes.later(level, distanceStep * 2, () -> {
                    if (!level.hasChunkAt(BlockPos.containing(spawn))) {
                        return;
                    }
                    RoyalIceSpikeEntity spike = RoyalIceSpikeEntity.create(level, spawn, owner,
                            (float) AntarchySettings.royalGuardianSwordFrostSpikeDamage(), 2.2D, 100, 0, 0);
                    spike.setUpsideDown(upsideDown);
                    spike.shareHits(struck);
                    level.addFreshEntity(spike);
                });
            }
        }
        BossVfx.play(level, BossVfx.KING_BURST + "ice", middle(primary), BURST_SCALE);
        RoyalStrikes.show(level, RoyalStrikes.Kind.FROST, primary.position(), middle(primary));
        level.playSound(null, primary.blockPosition(), AntarchySoundEvents.KING_ICE_SPIKES.get(), SoundSource.PLAYERS, 0.8F, 0.95F);
    }

    private static void chainLightning(ServerLevel level, Player owner, LivingEntity primary) {
        Set<UUID> struck = new HashSet<>();
        struck.add(primary.getUUID());
        Vec3 first = middle(primary);
        Vec3 sky = skyAbove(level, primary, first);
        List<Vec3> path = new ArrayList<>(List.of(sky, first));
        RoyalStrikes.later(level, 1, () -> applySecondaryDamage(owner, primary,
                (float) AntarchySettings.royalGuardianSwordStormPrimaryDamage()));
        LivingEntity previous = primary;
        float damage = (float) AntarchySettings.royalGuardianSwordStormJumpDamage();
        double jumpRange = Math.max(0.0D, AntarchySettings.royalGuardianSwordStormJumpRange());
        for (int jump = 0; jump < Math.max(0, AntarchySettings.royalGuardianSwordStormMaxJumps()); jump++) {
            Vec3 origin = middle(previous);
            LivingEntity next = level.getEntitiesOfClass(LivingEntity.class, new AABB(origin, origin).inflate(jumpRange),
                            candidate -> !struck.contains(candidate.getUUID()) && canDamageTarget(owner, candidate, false)
                                    && candidate.distanceToSqr(origin) <= jumpRange * jumpRange)
                    .stream().min(Comparator.comparingDouble((LivingEntity candidate) -> candidate.distanceToSqr(origin))
                            .thenComparingInt(LivingEntity::getId)).orElse(null);
            if (next == null) {
                break;
            }
            struck.add(next.getUUID());
            Vec3 end = middle(next);
            path.add(end);
            float strength = damage;
            RoyalStrikes.later(level, (jump + 1) * CHAIN_STEP_TICKS, () -> {
                BossVfx.play(level, BossVfx.KING_BURST + "crown", end, BURST_SCALE * 0.6F);
                level.playSound(null, BlockPos.containing(end), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.7F, 1.5F);
                if (applySecondaryDamage(owner, next, strength)) {
                    next.setRemainingFireTicks(Math.max(next.getRemainingFireTicks(), 20));
                }
            });
            previous = next;
            damage *= 0.76F;
        }
        RoyalStrikes.show(level, RoyalStrikes.Kind.CHAIN, path);
        if (sky.y - first.y >= SKY_BOLT_HEIGHT - 0.5D) {
            BossVfx.play(level, level.getRandom().nextBoolean() ? BossVfx.KING_BOLT : BossVfx.KING_BOLT_ALT, primary.position(), SKY_BOLT_SCALE);
        }
        BossVfx.play(level, BossVfx.KING_BURST + "crown", first, BURST_SCALE);
        level.playSound(null, primary.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 1.2F, 0.9F);
        level.playSound(null, primary.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.8F, 1.45F);
        CameraShakeSync.sendNearby(level, first, FIRE_SHAKE_INTENSITY, FIRE_SHAKE_DURATION, FIRE_SHAKE_RADIUS);
    }

    private static Vec3 skyAbove(ServerLevel level, LivingEntity primary, Vec3 from) {
        Vec3 sky = from.add(0.0D, SKY_BOLT_HEIGHT, 0.0D);
        return level.clip(new ClipContext(from, sky, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, primary)).getLocation();
    }

    public static boolean isFriendly(Player owner, Entity target) {
        return target == owner || target.isAlliedTo(owner) || owner.isAlliedTo(target)
                || target instanceof OwnableEntity ownable && ownable.getOwnerReference() != null
                && owner.getUUID().equals(ownable.getOwnerReference().getUUID())
                || target instanceof CommandedEntityAccess access && owner.getUUID().equals(access.antarchy$getCommanderUuid());
    }

    public static boolean canDamageTarget(Player owner, LivingEntity target, boolean primary) {
        if (target == null || !primary && !target.isAlive() || isFriendly(owner, target)) {
            return false;
        }
        if (target instanceof Player other) {
            return owner.canHarmPlayer(other);
        }
        if (primary) {
            return true;
        }
        return target instanceof Mob mob && (mob.getType().getCategory() == MobCategory.MONSTER
                || mob.getTarget() == owner || mob.getLastHurtByMob() == owner);
    }

    private record MeleeAttackContext(UUID playerId, UUID targetId, boolean charged) {
    }
}
