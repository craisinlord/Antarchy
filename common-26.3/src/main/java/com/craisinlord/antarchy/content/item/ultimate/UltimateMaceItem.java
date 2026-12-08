package com.craisinlord.antarchy.content.item.ultimate;

import com.craisinlord.antarchy.config.AntarchySettings;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.Weapon;
import com.craisinlord.antarchy.content.item.AntarchyItemProperties;
import java.util.function.Consumer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class UltimateMaceItem extends MaceItem {
    private static final double VANILLA_MACE_DAMAGE = 5.0D;

    private static final double LEAP_VELOCITY = 1.25D;
    private static final int LEAP_COOLDOWN_TICKS = 50;

    private static final float AFTERSHOCK_DAMAGE_FRACTION = 0.5F;
    private static final double AFTERSHOCK_MIN_RADIUS = 3.0D;
    private static final double AFTERSHOCK_MAX_RADIUS = 8.0D;
    private static final double AFTERSHOCK_RADIUS_PER_BLOCK = 0.35D;

    private static final DustParticleOptions TEAL_DUST = new DustParticleOptions(ARGB.colorFromFloat(1.0F, 0.38F, 0.60F, 0.68F), 1.6F);
    private static final DustParticleOptions GOLD_DUST = new DustParticleOptions(ARGB.colorFromFloat(1.0F, 0.82F, 0.72F, 0.22F), 1.3F);

    public UltimateMaceItem(Item.Properties properties) {
        super(AntarchyItemProperties.configEnchantable(
                AntarchyItemProperties.configAttributes(
                        properties.component(DataComponents.WEAPON, new Weapon(1)),
                        UltimateMaceItem::createUltimateAttributes
                ),
                AntarchySettings::ultimateMaceEnchantability
        ));
    }

    private static ItemAttributeModifiers createUltimateAttributes() {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(BASE_ATTACK_DAMAGE_ID,
                                VANILLA_MACE_DAMAGE * AntarchySettings.ultimateMaceDamageMultiplier(),
                                AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(BASE_ATTACK_SPEED_ID,
                                AntarchySettings.ultimateMaceAttackSpeed(),
                                AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }

    @Override
    public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
        return (float) (super.getAttackDamageBonus(target, damage, source) * AntarchySettings.ultimateMaceDamageMultiplier());
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isFallFlying() || player.isPassenger()) {
            return InteractionResult.PASS;
        }

        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x, Math.max(motion.y, 0.0D) + LEAP_VELOCITY, motion.z);
        // reset so the smash only counts the fall, not the way up
        player.resetFallDistance();

        if (level instanceof ServerLevel serverLevel) {
            player.setIgnoreFallDamageFromCurrentImpulse(true, player.position());

            serverLevel.sendParticles(ParticleTypes.GUST_EMITTER_SMALL,
                    player.getX(), player.getY(), player.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            spawnRing(serverLevel, player.getX(), player.getY() + 0.1D, player.getZ(), 1.2D, 16, TEAL_DUST);
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 1.0F, 0.8F);
        }

        player.getCooldowns().addCooldown(stack, LEAP_COOLDOWN_TICKS);
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResult.SUCCESS;
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean smash = canSmashAttack(attacker);
        float fallDistance = (float) attacker.fallDistance;
        float aftershockDamage = 0.0F;
        if (smash && attacker.level() instanceof ServerLevel) {
            DamageSource source = attackSource(attacker);
            aftershockDamage = getAttackDamageBonus(target, 0.0F, source) * AFTERSHOCK_DAMAGE_FRACTION;
        }

        super.hurtEnemy(stack, target, attacker);

        if (smash && attacker.level() instanceof ServerLevel serverLevel) {
            releaseAftershock(serverLevel, target, attacker, fallDistance, aftershockDamage);
        }
    }

    private static void releaseAftershock(ServerLevel level, LivingEntity target, LivingEntity attacker,
                                          float fallDistance, float damage) {
        double radius = Mth.clamp(AFTERSHOCK_MIN_RADIUS + fallDistance * AFTERSHOCK_RADIUS_PER_BLOCK,
                AFTERSHOCK_MIN_RADIUS, AFTERSHOCK_MAX_RADIUS);
        Vec3 center = target.position();

        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class,
                target.getBoundingBox().inflate(radius, 2.0D, radius),
                entity -> isAftershockTarget(entity, target, attacker)
                        && entity.distanceToSqr(center) <= radius * radius);

        DamageSource source = attackSource(attacker);
        for (LivingEntity victim : victims) {
            double distance = Math.sqrt(victim.distanceToSqr(center));
            double falloff = 1.0D - 0.5D * (distance / radius);
            if (damage > 0.0F) {
                victim.hurtServer(level, source, (float) (damage * falloff));
            }

            Vec3 push = victim.position().subtract(center).multiply(1.0D, 0.0D, 1.0D);
            push = push.lengthSqr() > 1.0E-4D ? push.normalize().scale(0.5D * falloff) : Vec3.ZERO;
            victim.setDeltaMovement(victim.getDeltaMovement().add(push.x, 0.45D + 0.35D * falloff, push.z));
            victim.needsSync = true;
        }

        BlockPos groundPos = BlockPos.containing(center.x, center.y - 0.2D, center.z);
        BlockState ground = level.getBlockState(groundPos);
        int points = (int) (radius * 10);
        for (double ring = 1.0D; ring <= radius; ring += 1.5D) {
            spawnRing(level, center.x, center.y + 0.1D, center.z, ring, points, TEAL_DUST);
            if (!ground.isAir()) {
                spawnRing(level, center.x, center.y + 0.1D, center.z, ring,
                        points / 2, new BlockParticleOption(ParticleTypes.BLOCK, ground));
            }
        }
        spawnRing(level, center.x, center.y + 0.3D, center.z, radius, points, GOLD_DUST);
        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.5D, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.7F, 1.4F);
    }

    private static boolean isAftershockTarget(LivingEntity entity, LivingEntity target, LivingEntity attacker) {
        if (entity == target || entity == attacker || !entity.isAlive() || entity.isSpectator()
                || entity instanceof Player || attacker.isAlliedTo(entity)) {
            return false;
        }
        return entity instanceof Enemy || (entity instanceof Mob mob && mob.getTarget() == attacker);
    }

    private static DamageSource attackSource(LivingEntity attacker) {
        return attacker instanceof Player player
                ? attacker.damageSources().playerAttack(player)
                : attacker.damageSources().mobAttack(attacker);
    }

    private static void spawnRing(ServerLevel level, double x, double y, double z, double radius, int points,
                                  ParticleOptions particle) {
        for (ServerPlayer player : level.players()) {
            BlockPos playerPos = player.blockPosition();
            List<Packet<? super ClientGamePacketListener>> packets = new ArrayList<>(points);
            for (int i = 0; i < points; i++) {
                double angle = (Math.PI * 2.0D) * i / points;
                double px = x + Math.cos(angle) * radius;
                double pz = z + Math.sin(angle) * radius;
                if (playerPos.closerToCenterThan(new Vec3(px, y, pz), 32.0D)) {
                    packets.add(new ClientboundLevelParticlesPacket(particle, false, false, px, y, pz, 0.0F, 0.05F, 0.0F, 0.0F, 1));
                }
            }
            if (!packets.isEmpty()) {
                player.connection.send(new ClientboundBundlePacket(packets));
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, display, tooltipComponents, tooltipFlag);
        tooltipComponents.accept(Component.translatable("item.antarchy.ultimate_mace.leap").withStyle(ChatFormatting.GRAY));
        tooltipComponents.accept(Component.translatable("item.antarchy.ultimate_mace.aftershock").withStyle(ChatFormatting.GRAY));
    }
}
