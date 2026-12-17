package com.craisinlord.antarchy.content.effect;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.BossVfx;
import com.craisinlord.antarchy.content.item.RoyalGuardianArmorItem;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class RoyalKneelManager {
    private static final int WAVE_TICKS = 8;
    private static final float RING_RADIUS = 9.0F;
    private static final double SHOT_FALL_SPEED = 0.6D;
    private static final DustParticleOptions GOLD = new DustParticleOptions(ARGB.colorFromFloat(1.0F, 1.0F, 0.78F, 0.23F), 1.3F);
    private static final Map<ServerPlayer, Kneel> ACTIVE = new WeakHashMap<>();

    private RoyalKneelManager() {
    }

    public static boolean activate(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level) || !player.isAlive() || player.isSpectator() || !wearsChestplate(player)) {
            return false;
        }
        ItemStack chestplate = player.getItemBySlot(EquipmentSlot.CHEST);
        if (player.getCooldowns().isOnCooldown(chestplate)) {
            player.sendOverlayMessage(Component.translatable("message.antarchy.royal_kneel.recharging"));
            return false;
        }
        player.getCooldowns().addCooldown(chestplate, AntarchySettings.royalGuardianKneelCooldownTicks());
        double radius = AntarchySettings.royalGuardianKneelRadius();
        ACTIVE.put(player, new Kneel(level, player.position(), radius, AntarchySettings.royalGuardianKneelDurationTicks()));
        boolean inverted = GravityApi.getGravityDirection(player) == GravityDirection.UP;
        BossVfx.play(level, BossVfx.GUARDIAN_KNEEL, player.position(), (float) radius / RING_RADIUS, inverted);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), AntarchySoundEvents.KING_STOMP.get(), SoundSource.PLAYERS, 1.0F, 1.15F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), AntarchySoundEvents.KING_DECREE.get(), SoundSource.PLAYERS, 0.7F, 1.2F);
        return true;
    }

    public static void tick(ServerPlayer player) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        Kneel kneel = ACTIVE.get(player);
        if (kneel == null) {
            return;
        }
        kneel.age++;
        if (!player.isAlive() || player.level() != kneel.level || kneel.age > Math.max(WAVE_TICKS, kneel.duration)) {
            ACTIVE.remove(player);
            return;
        }
        if (kneel.age <= WAVE_TICKS) {
            spread(player, kneel);
        }
        if (kneel.age <= kneel.duration) {
            dropShots(player, kneel);
        }
    }

    private static void spread(ServerPlayer player, Kneel kneel) {
        double reach = kneel.radius * kneel.age / WAVE_TICKS;
        for (Mob mob : kneel.level.getEntitiesOfClass(Mob.class, new AABB(kneel.origin, kneel.origin).inflate(reach),
                mob -> mob.isAlive() && mob.distanceToSqr(kneel.origin) <= reach * reach)) {
            if (((KneelFlag) mob).antarchy$isKneeling() || isAlly(player, mob) || !RoyalEffectEligibility.canApplyCommanded(mob)) {
                continue;
            }
            if (mob instanceof Creeper creeper) {
                creeper.setSwellDir(-1);
            }
            mob.getNavigation().stop();
            mob.stopUsingItem();
            ((KneelAccess) mob).antarchy$kneel(kneel.duration);
            kneel.level.sendParticles(GOLD, mob.getX(), mob.getY() + 0.1D, mob.getZ(), 8,
                    mob.getBbWidth() * 0.5D, 0.05D, mob.getBbWidth() * 0.5D, 0.0D);
        }
    }

    private static void dropShots(ServerPlayer player, Kneel kneel) {
        Vec3 center = player.getBoundingBox().getCenter();
        for (Projectile shot : kneel.level.getEntitiesOfClass(Projectile.class, new AABB(center, center).inflate(kneel.radius),
                shot -> shot.isAlive() && shot.distanceToSqr(center) <= kneel.radius * kneel.radius && isHostile(player, shot))) {
            if (!(shot instanceof AbstractArrow)) {
                burst(kneel.level, shot);
                shot.discard();
                continue;
            }
            if (shot.getDeltaMovement().horizontalDistanceSqr() < 1.0E-4D) {
                continue;
            }
            burst(kneel.level, shot);
            shot.setDeltaMovement(0.0D, -SHOT_FALL_SPEED, 0.0D);
            shot.needsSync = true;
        }
    }

    private static boolean isHostile(ServerPlayer player, Projectile projectile) {
        Entity shooter = projectile.getOwner();
        if (shooter == null) {
            return projectile instanceof AbstractArrow;
        }
        return !(shooter instanceof Player) && !isAlly(player, shooter);
    }

    private static void burst(ServerLevel level, Entity shot) {
        level.sendParticles(GOLD, shot.getX(), shot.getY(), shot.getZ(), 6, 0.15D, 0.15D, 0.15D, 0.0D);
        level.playSound(null, shot.getX(), shot.getY(), shot.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.6F, 1.6F);
    }

    private static boolean isAlly(ServerPlayer player, Entity entity) {
        if (entity.isAlliedTo(player) || player.isAlliedTo(entity) || entity == player.getRootVehicle()) {
            return true;
        }
        if (entity instanceof OwnableEntity ownable && ownable.getOwnerReference() != null
                && player.getUUID().equals(ownable.getOwnerReference().getUUID())) {
            return true;
        }
        return entity instanceof CommandedEntityAccess access && player.getUUID().equals(access.antarchy$getCommanderUuid());
    }

    private static boolean wearsChestplate(ServerPlayer player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof RoyalGuardianArmorItem armor
                && armor.getArmorType() == ArmorType.CHESTPLATE;
    }

    private static final class Kneel {
        private final ServerLevel level;
        private final Vec3 origin;
        private final double radius;
        private final int duration;
        private int age;

        private Kneel(ServerLevel level, Vec3 origin, double radius, int duration) {
            this.level = level;
            this.origin = origin;
            this.radius = radius;
            this.duration = duration;
        }
    }
}
