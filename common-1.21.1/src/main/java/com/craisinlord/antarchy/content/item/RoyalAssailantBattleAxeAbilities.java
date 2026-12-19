package com.craisinlord.antarchy.content.item;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.BossVfx;
import com.craisinlord.antarchy.content.effect.RoyalEffectHooks;
import com.craisinlord.antarchy.content.entity.queen.QueenTearEntity;
import com.craisinlord.antarchy.content.entity.royal.RoyalAssailantBlackHoleEntity;
import com.craisinlord.antarchy.content.item.royal.RoyalStrikes;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.shake.CameraShakeSync;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class RoyalAssailantBattleAxeAbilities {
    static final int DILATED_TICKS = 100;
    private static final String HOLE_READY_AT = "antarchy.royal_assailant_battleaxe.hole_ready_at";
    private static final String RIFT_READY_AT = "antarchy.royal_assailant_battleaxe.rift_ready_at";
    private static final String ECHO_READY_AT = "antarchy.royal_assailant_battleaxe.echo_ready_at";
    private static final double THROW_RANGE = 24.0D;
    private static final double HOLE_SEARCH = 96.0D;
    private static final int HELD_BUTTON_TICKS = 6;
    private static final double SHORTEST_RIFT = 2.0D;
    private static final double RIFT_WALL_GAP = 0.6D;
    private static final double RIFT_STEP = 0.5D;
    private static final double[] RIFT_LIFTS = {0.0D, 0.5D, 1.0D};
    private static final double RIFT_WIDTH = 1.2D;
    private static final int RIFT_MOST_TARGETS = 12;
    private static final double RIFT_TEAR_BEHIND = 1.5D;
    private static final int RIFT_TEAR_TICKS = 14;
    private static final int ECHO_TICKS = 20;
    private static final int ECHO_LONGEST_TICKS = 260;
    private static final double ECHO_RADIUS = 4.0D;
    private static final int MOST_ECHOES = 8;
    private static final Map<UUID, Echo> ECHOES = new HashMap<>();
    private static final Map<UUID, Long> LAST_USE = new HashMap<>();

    private RoyalAssailantBattleAxeAbilities() {
    }

    static boolean use(ServerLevel level, ServerPlayer player, ItemStack stack) {
        long now = level.getGameTime();
        Long last = LAST_USE.put(player.getUUID(), now);
        if (last != null && now >= last && now - last <= HELD_BUTTON_TICKS) {
            return false;
        }
        if (player.isShiftKeyDown()) {
            return riftStep(level, player, stack, now);
        }
        RoyalAssailantBlackHoleEntity open = openHole(level, player);
        if (open == null) {
            return throwHole(level, player, stack, now);
        }
        return open.crush(AntarchySettings.royalAssailantBattleAxeCollapseDamagePerEnemy(),
                AntarchySettings.royalAssailantBattleAxeCollapseMaxDamage());
    }

    private static boolean waits(ServerPlayer player, ItemStack stack, String key, String ability, long now) {
        long left = readyAt(stack, key) - now;
        if (left <= 0L) {
            return false;
        }
        player.displayClientMessage(Component.translatable("message.antarchy.royal_assailant_battleaxe.cooldown",
                Component.translatable("message.antarchy.royal_assailant_battleaxe." + ability), Mth.ceil(left / 20.0D)), true);
        return true;
    }

    private static long readyAt(ItemStack stack, String key) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getLong(key);
    }

    private static void startCooldown(ItemStack stack, String key, long readyAt) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putLong(key, readyAt));
    }

    private static void sound(ServerLevel level, SoundEvent sound, Vec3 at, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    private static void dilate(Player owner, LivingEntity target) {
        if (RoyalEffectHooks.dilatedHolder() != null) {
            target.addEffect(new MobEffectInstance(RoyalEffectHooks.dilatedHolder(), DILATED_TICKS), owner);
        }
    }

    private static HitResult lookingAt(ServerLevel level, Player player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().normalize().scale(range));
        return level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
    }

    private static float shareOfAttack(Player player, double share) {
        return (float) (player.getAttributeValue(Attributes.ATTACK_DAMAGE) * share);
    }

    private static boolean onPath(LivingEntity target, Vec3 start, Vec3 end) {
        AABB box = target.getBoundingBox().inflate(RIFT_WIDTH);
        return box.contains(start) || box.clip(start, end).isPresent();
    }

    private static long echoesOf(Player owner) {
        return ECHOES.values().stream().filter(echo -> echo.owner.equals(owner.getUUID())).count();
    }

    private static Vec3 middle(LivingEntity target) {
        return target.getBoundingBox().getCenter();
    }

    @Nullable
    private static RoyalAssailantBlackHoleEntity openHole(ServerLevel level, Player player) {
        return level.getEntitiesOfClass(RoyalAssailantBlackHoleEntity.class, player.getBoundingBox().inflate(HOLE_SEARCH),
                        hole -> hole.isOwnedBy(player) && hole.isAlive() && !hole.isCollapsing())
                .stream().min(Comparator.comparingDouble(hole -> hole.distanceToSqr(player))).orElse(null);
    }

    private static boolean insideHole(ServerLevel level, Player owner, Vec3 at) {
        return !level.getEntitiesOfClass(RoyalAssailantBlackHoleEntity.class, new AABB(at, at).inflate(HOLE_SEARCH),
                hole -> hole.isOwnedBy(owner) && hole.isAlive() && hole.holds(at)).isEmpty();
    }

    private static boolean throwHole(ServerLevel level, ServerPlayer player, ItemStack stack, long now) {
        if (waits(player, stack, HOLE_READY_AT, "black_hole", now)) {
            return false;
        }
        Vec3 look = player.getLookAngle().normalize();
        Vec3 eye = player.getEyePosition();
        HitResult hit = lookingAt(level, player, THROW_RANGE);
        Vec3 lands = hit.getLocation().subtract(look.scale(0.5D));
        RoyalAssailantBlackHoleEntity hole = RoyalAssailantBlackHoleEntity.create(level, eye.add(look), player.getUUID());
        hole.setGravityInverted(GravityApi.isGravityInverted(player));
        hole.throwTo(lands);
        level.addFreshEntity(hole);
        sound(level, AntarchySoundEvents.QUEEN_BLACK_HOLE_SHOOT.get(), eye, 1.2F, 1.1F);
        startCooldown(stack, HOLE_READY_AT, now + AntarchySettings.royalAssailantBattleAxeBlackHoleCooldownTicks());
        return true;
    }

    private static boolean riftStep(ServerLevel level, ServerPlayer player, ItemStack stack, long now) {
        if (player.isPassenger() || waits(player, stack, RIFT_READY_AT, "rift_step", now)) {
            return false;
        }
        Vec3 from = player.position();
        Vec3 to = riftEnd(level, player);
        if (to == null) {
            player.displayClientMessage(Component.translatable("message.antarchy.royal_assailant_battleaxe.no_room"), true);
            return false;
        }
        Vec3 up = middle(player).subtract(from);
        Vec3 start = from.add(up);
        Vec3 end = to.add(up);
        Vec3 way = end.subtract(start);
        double facing = Math.atan2(way.x, way.z);
        QueenTearEntity.open(level, start, facing, QueenTearEntity.Size.SMALL, RIFT_TEAR_TICKS);
        Vec3 behind = end.subtract(way.normalize().scale(RIFT_TEAR_BEHIND));
        QueenTearEntity.open(level, behind, facing, QueenTearEntity.Size.SMALL, RIFT_TEAR_TICKS);
        player.teleportTo(to.x, to.y, to.z);
        player.resetFallDistance();
        RoyalStrikes.show(level, RoyalStrikes.Kind.RIFT, start, end);
        sound(level, AntarchySoundEvents.DIMENSIONAL_TEAR_CREATURE_LEAVES.get(), end, 1.0F, 1.2F);
        startCooldown(stack, RIFT_READY_AT, now + AntarchySettings.royalAssailantBattleAxeRiftCooldownTicks());
        float damage = shareOfAttack(player, AntarchySettings.royalAssailantBattleAxeRiftDamageShare());
        List<LivingEntity> cut = level.getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(RIFT_WIDTH + 1.0D),
                target -> RoyalGuardianSwordAbilities.canDamageTarget(player, target, false) && onPath(target, start, end));
        cut.stream().sorted(Comparator.comparingDouble(target -> target.distanceToSqr(start))).limit(RIFT_MOST_TARGETS).forEach(target -> {
            if (RoyalGuardianSwordAbilities.applySecondaryDamage(player, target, damage)) {
                dilate(player, target);
            }
        });
        return true;
    }

    @Nullable
    private static Vec3 riftEnd(ServerLevel level, ServerPlayer player) {
        double range = AntarchySettings.royalAssailantBattleAxeRiftRange();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 eye = player.getEyePosition();
        HitResult hit = lookingAt(level, player, range);
        double up = GravityApi.isGravityInverted(player) ? -1.0D : 1.0D;
        double clear = hit.getType() == HitResult.Type.MISS ? range : hit.getLocation().distanceTo(eye) - RIFT_WALL_GAP;
        for (double far = clear; far >= SHORTEST_RIFT; far -= RIFT_STEP) {
            for (double lift : RIFT_LIFTS) {
                Vec3 move = look.scale(far).add(0.0D, lift * up, 0.0D);
                Vec3 to = player.position().add(move);
                if (level.hasChunkAt(BlockPos.containing(to)) && level.getWorldBorder().isWithinBounds(BlockPos.containing(to))
                        && to.y > level.getMinBuildHeight() && level.noCollision(player, player.getBoundingBox().move(move))) {
                    return to;
                }
            }
        }
        return null;
    }

    static void hit(ServerLevel level, Player owner, LivingEntity target, ItemStack stack) {
        dilate(owner, target);
        long now = level.getGameTime();
        Vec3 at = middle(target);
        ECHOES.values().removeIf(echo -> echo.level.getServer() != level.getServer());
        if (!RoyalGuardianSwordAbilities.isChargedMeleeAttack(owner, target) || ECHOES.containsKey(target.getUUID())) {
            return;
        }
        boolean held = insideHole(level, owner, at);
        if (!held && readyAt(stack, ECHO_READY_AT) > now || echoesOf(owner) >= MOST_ECHOES) {
            return;
        }
        if (!held) {
            startCooldown(stack, ECHO_READY_AT, now + AntarchySettings.royalAssailantBattleAxeEchoCooldownTicks());
        }
        Vec3 side = target.position().subtract(owner.position()).multiply(1.0D, 0.0D, 1.0D);
        side = side.lengthSqr() < 1.0E-4D ? Vec3.ZERO : side.normalize().scale(target.getBbWidth() * 0.5D + 0.3D);
        int longest = ECHO_LONGEST_TICKS + ECHO_TICKS;
        double facing = Math.atan2(side.x, side.z);
        QueenTearEntity tear = QueenTearEntity.open(level, at.add(side), facing, QueenTearEntity.Size.SMALL, longest);
        tear.glow(now, now + longest);
        float damage = shareOfAttack(owner, AntarchySettings.royalAssailantBattleAxeEchoDamageShare());
        Echo echo = new Echo(level, owner.getUUID(), target, tear, side, at, damage);
        ECHOES.put(target.getUUID(), echo);
        RoyalStrikes.later(level, 1, echo::follow);
    }

    private static final class Echo {
        private final ServerLevel level;
        private final UUID owner;
        private final LivingEntity target;
        private final QueenTearEntity tear;
        private final Vec3 side;
        private final float damage;
        private Vec3 at;
        private int left = ECHO_TICKS;
        private int age;

        private Echo(ServerLevel level, UUID owner, LivingEntity target, QueenTearEntity tear, Vec3 side, Vec3 at, float damage) {
            this.level = level;
            this.owner = owner;
            this.target = target;
            this.tear = tear;
            this.side = side;
            this.at = at;
            this.damage = damage;
        }

        private void follow() {
            if (!(this.level.getPlayerByUUID(this.owner) instanceof ServerPlayer player)) {
                this.end();
                return;
            }
            if (this.target.isAlive() && this.target.level() == this.level) {
                this.at = middle(this.target);
                Vec3 shown = this.at.add(this.side);
                this.tear.setPos(shown.x, shown.y, shown.z);
            }
            boolean held = ++this.age < ECHO_LONGEST_TICKS && insideHole(this.level, player, this.at);
            this.left = held ? 1 : this.left - 1;
            if (this.left > 0) {
                RoyalStrikes.later(this.level, 1, this::follow);
                return;
            }
            this.end();
            this.burst(player);
        }

        private void end() {
            ECHOES.remove(this.target.getUUID(), this);
            this.tear.shut();
        }

        private boolean reaches(LivingEntity near) {
            return near == this.target || near.getBoundingBox().distanceToSqr(this.at) <= ECHO_RADIUS * ECHO_RADIUS;
        }

        private void burst(ServerPlayer player) {
            RoyalStrikes.show(this.level, RoyalStrikes.Kind.ECHO, this.at);
            BossVfx.play(this.level, BossVfx.QUEEN_BURST, this.at, 0.6F);
            sound(this.level, AntarchySoundEvents.DIMENSIONAL_TEAR_CREATURE_LEAVES.get(), this.at, 1.2F, 0.7F);
            CameraShakeSync.sendNearby(this.level, this.at, 0.25F, 6, 12.0F);
            for (LivingEntity near : this.level.getEntitiesOfClass(LivingEntity.class, new AABB(this.at, this.at).inflate(ECHO_RADIUS),
                    near -> near.isAlive() && this.reaches(near))) {
                RoyalGuardianSwordAbilities.applySecondaryDamage(player, near, this.damage);
            }
        }
    }
}
