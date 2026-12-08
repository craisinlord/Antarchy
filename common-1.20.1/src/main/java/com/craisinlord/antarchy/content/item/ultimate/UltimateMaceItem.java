package com.craisinlord.antarchy.content.item.ultimate;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public class UltimateMaceItem extends Item {
    private static final double VANILLA_MACE_DAMAGE = 5.0D;
    public static final float SMASH_ATTACK_FALL_THRESHOLD = 1.5F;
    private static final float SMASH_ATTACK_HEAVY_THRESHOLD = 5.0F;
    private static final double SMASH_ATTACK_KNOCKBACK_RADIUS = 3.5D;
    private static final float SMASH_ATTACK_KNOCKBACK_POWER = 0.7F;

    private static final double LEAP_VELOCITY = 1.25D;
    private static final int LEAP_COOLDOWN_TICKS = 50;

    private static final float AFTERSHOCK_DAMAGE_FRACTION = 0.5F;
    private static final double AFTERSHOCK_MIN_RADIUS = 3.0D;
    private static final double AFTERSHOCK_MAX_RADIUS = 8.0D;
    private static final double AFTERSHOCK_RADIUS_PER_BLOCK = 0.35D;

    private static final DustParticleOptions TEAL_DUST = new DustParticleOptions(new Vector3f(0.38F, 0.60F, 0.68F), 1.6F);
    private static final DustParticleOptions GOLD_DUST = new DustParticleOptions(new Vector3f(0.82F, 0.72F, 0.22F), 1.3F);

    private static final Map<UUID, Double> IMPULSE_IMPACT_Y = new WeakHashMap<>();
    private static final ThreadLocal<Boolean> APPLYING_AFTERSHOCK = ThreadLocal.withInitial(() -> false);

    public UltimateMaceItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) {
            return super.getDefaultAttributeModifiers(slot);
        }
        return ImmutableMultimap.<Attribute, AttributeModifier>builder()
                .put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier",
                        VANILLA_MACE_DAMAGE * AntarchySettings.ultimateMaceDamageMultiplier(), AttributeModifier.Operation.ADDITION))
                .put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier",
                        AntarchySettings.ultimateMaceAttackSpeed(), AttributeModifier.Operation.ADDITION))
                .build();
    }

    public static boolean canSmashAttack(LivingEntity entity) {
        return entity.fallDistance > SMASH_ATTACK_FALL_THRESHOLD && !entity.isFallFlying();
    }

    private static float vanillaSmashBonus(LivingEntity attacker) {
        if (!canSmashAttack(attacker)) {
            return 0.0F;
        }
        float fall = attacker.fallDistance;
        if (fall <= 3.0F) {
            return 4.0F * fall;
        }
        if (fall <= 8.0F) {
            return 12.0F + 2.0F * (fall - 3.0F);
        }
        return 22.0F + fall - 8.0F;
    }

    public static float getAttackDamageBonus(LivingEntity attacker) {
        return (float) (vanillaSmashBonus(attacker) * AntarchySettings.ultimateMaceDamageMultiplier());
    }

    public static float modifyIncomingDamage(DamageSource source, float amount) {
        if (APPLYING_AFTERSHOCK.get()) {
            return amount;
        }
        if (!(source.getDirectEntity() instanceof LivingEntity attacker) || source.getDirectEntity() != source.getEntity()) {
            return amount;
        }
        if (!source.is(DamageTypes.PLAYER_ATTACK) && !source.is(DamageTypes.MOB_ATTACK)) {
            return amount;
        }
        if (!(attacker.getMainHandItem().getItem() instanceof UltimateMaceItem)) {
            return amount;
        }
        return amount + getAttackDamageBonus(attacker);
    }

    public static float modifyFallDistance(LivingEntity entity, float distance) {
        Double impactY = IMPULSE_IMPACT_Y.remove(entity.getUUID());
        if (impactY == null) {
            return distance;
        }
        if (impactY < entity.getY()) {
            return 0.0F;
        }
        return Math.min(distance, (float) (impactY - entity.getY()));
    }

    private static void startImpulse(Player player) {
        IMPULSE_IMPACT_Y.put(player.getUUID(), player.getY());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isFallFlying() || player.isPassenger()) {
            return InteractionResultHolder.pass(stack);
        }
        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x, Math.max(motion.y, 0.0D) + LEAP_VELOCITY, motion.z);
        // reset so the smash only counts the fall, not the way up
        player.resetFallDistance();
        if (level instanceof ServerLevel serverLevel) {
            startImpulse(player);
            serverLevel.sendParticles(ParticleTypes.POOF, player.getX(), player.getY(), player.getZ(), 12, 0.4D, 0.1D, 0.4D, 0.05D);
            spawnRing(serverLevel, player.getX(), player.getY() + 0.1D, player.getZ(), 1.2D, 16, TEAL_DUST);
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(), sound("item.ultimate_mace.leap"), SoundSource.PLAYERS, 1.0F, 0.8F);
        }
        player.getCooldowns().addCooldown(this, LEAP_COOLDOWN_TICKS);
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean smash = canSmashAttack(attacker);
        float fallDistance = attacker.fallDistance;
        float aftershockDamage = smash && attacker.level() instanceof ServerLevel ? getAttackDamageBonus(attacker) * AFTERSHOCK_DAMAGE_FRACTION : 0.0F;
        if (attacker instanceof ServerPlayer player && smash) {
            ServerLevel level = player.serverLevel();
            Double impactY = IMPULSE_IMPACT_Y.get(player.getUUID());
            if (impactY == null || impactY > player.getY()) {
                startImpulse(player);
            }
            player.setDeltaMovement(player.getDeltaMovement().with(Direction.Axis.Y, 0.01F));
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
            if (target.onGround()) {
                SoundEvent smashSound = player.fallDistance > SMASH_ATTACK_HEAVY_THRESHOLD ? sound("item.ultimate_mace.smash_ground_heavy") : sound("item.ultimate_mace.smash_ground");
                level.playSound(null, player.getX(), player.getY(), player.getZ(), smashSound, player.getSoundSource(), 1.0F, 1.0F);
            } else {
                level.playSound(null, player.getX(), player.getY(), player.getZ(), sound("item.ultimate_mace.smash_air"), player.getSoundSource(), 1.0F, 1.0F);
            }
            knockback(level, player, target);
        }
        stack.hurtAndBreak(1, attacker, entity -> entity.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        if (smash) {
            attacker.resetFallDistance();
            if (attacker.level() instanceof ServerLevel serverLevel) {
                releaseAftershock(serverLevel, target, attacker, fallDistance, aftershockDamage);
            }
        }
        return true;
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        if (!level.isClientSide && state.getDestroySpeed(level, pos) != 0.0F) {
            stack.hurtAndBreak(2, miner, entity -> entity.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        }
        return true;
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return !player.isCreative();
    }

    private static void knockback(ServerLevel level, Player player, Entity target) {
        spawnSmashParticles(level, target.getOnPos());
        level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(SMASH_ATTACK_KNOCKBACK_RADIUS),
                entity -> isKnockbackTarget(player, target, entity)).forEach(entity -> {
            Vec3 offset = entity.position().subtract(target.position());
            double power = (SMASH_ATTACK_KNOCKBACK_RADIUS - offset.length()) * SMASH_ATTACK_KNOCKBACK_POWER
                    * (player.fallDistance > SMASH_ATTACK_HEAVY_THRESHOLD ? 2 : 1)
                    * (1.0D - entity.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            Vec3 push = offset.normalize().scale(power);
            if (power > 0.0D) {
                entity.push(push.x, SMASH_ATTACK_KNOCKBACK_POWER, push.z);
                if (entity instanceof ServerPlayer serverPlayer) {
                    serverPlayer.connection.send(new ClientboundSetEntityMotionPacket(serverPlayer));
                }
            }
        });
    }

    private static boolean isKnockbackTarget(Player player, Entity target, LivingEntity entity) {
        boolean ownedPet = entity instanceof TamableAnimal tamable && tamable.isTame() && player.getUUID().equals(tamable.getOwnerUUID());
        boolean marker = entity instanceof ArmorStand stand && stand.isMarker();
        return !entity.isSpectator()
                && entity != player && entity != target
                && !player.isAlliedTo(entity)
                && !ownedPet
                && !marker
                && target.distanceToSqr(entity) <= Math.pow(SMASH_ATTACK_KNOCKBACK_RADIUS, 2.0D);
    }

    private static void spawnSmashParticles(ServerLevel level, BlockPos pos) {
        BlockState ground = level.getBlockState(pos);
        if (ground.isAir()) {
            return;
        }
        BlockParticleOption particle = new BlockParticleOption(ParticleTypes.BLOCK, ground);
        Vec3 center = Vec3.atBottomCenterOf(pos).add(0.0D, 1.0D, 0.0D);
        for (int i = 0; i < 125; i++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0D;
            double radius = level.random.nextDouble() * 3.5D;
            level.sendParticles(particle, center.x + Math.cos(angle) * radius, center.y, center.z + Math.sin(angle) * radius,
                    1, 0.0D, 0.0D, 0.0D, 0.25D);
        }
    }

    private static void releaseAftershock(ServerLevel level, LivingEntity target, LivingEntity attacker, float fallDistance, float damage) {
        double radius = Mth.clamp(AFTERSHOCK_MIN_RADIUS + fallDistance * AFTERSHOCK_RADIUS_PER_BLOCK, AFTERSHOCK_MIN_RADIUS, AFTERSHOCK_MAX_RADIUS);
        Vec3 center = target.position();
        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(radius, 2.0D, radius),
                entity -> isAftershockTarget(entity, target, attacker) && entity.distanceToSqr(center) <= radius * radius);
        DamageSource source = attackSource(attacker);
        APPLYING_AFTERSHOCK.set(true);
        try {
            for (LivingEntity victim : victims) {
                double distance = Math.sqrt(victim.distanceToSqr(center));
                double falloff = 1.0D - 0.5D * (distance / radius);
                if (damage > 0.0F) {
                    victim.hurt(source, (float) (damage * falloff));
                }
                Vec3 push = victim.position().subtract(center).multiply(1.0D, 0.0D, 1.0D);
                push = push.lengthSqr() > 1.0E-4D ? push.normalize().scale(0.5D * falloff) : Vec3.ZERO;
                victim.setDeltaMovement(victim.getDeltaMovement().add(push.x, 0.45D + 0.35D * falloff, push.z));
                victim.hurtMarked = true;
            }
        } finally {
            APPLYING_AFTERSHOCK.set(false);
        }
        BlockPos groundPos = BlockPos.containing(center.x, center.y - 0.2D, center.z);
        BlockState ground = level.getBlockState(groundPos);
        int points = (int) (radius * 10);
        for (double ring = 1.0D; ring <= radius; ring += 1.5D) {
            spawnRing(level, center.x, center.y + 0.1D, center.z, ring, points, TEAL_DUST);
            if (!ground.isAir()) {
                spawnRing(level, center.x, center.y + 0.1D, center.z, ring, points / 2, new BlockParticleOption(ParticleTypes.BLOCK, ground));
            }
        }
        spawnRing(level, center.x, center.y + 0.3D, center.z, radius, points, GOLD_DUST);
        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.5D, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.7F, 1.4F);
    }

    private static boolean isAftershockTarget(LivingEntity entity, LivingEntity target, LivingEntity attacker) {
        if (entity == target || entity == attacker || !entity.isAlive() || entity.isSpectator()
                || entity instanceof Player || attacker.isAlliedTo(entity)) {
            return false;
        }
        return entity instanceof Enemy || (entity instanceof Mob mob && mob.getTarget() == attacker);
    }

    private static DamageSource attackSource(LivingEntity attacker) {
        return attacker instanceof Player player ? attacker.damageSources().playerAttack(player) : attacker.damageSources().mobAttack(attacker);
    }

    private static void spawnRing(ServerLevel level, double x, double y, double z, double radius, int points, ParticleOptions particle) {
        for (ServerPlayer player : level.players()) {
            BlockPos playerPos = player.blockPosition();
            List<Packet<ClientGamePacketListener>> packets = new ArrayList<>(points);
            for (int i = 0; i < points; i++) {
                double angle = (Math.PI * 2.0D) * i / points;
                double px = x + Math.cos(angle) * radius;
                double pz = z + Math.sin(angle) * radius;
                if (playerPos.closerToCenterThan(new Vec3(px, y, pz), 32.0D)) {
                    packets.add(new ClientboundLevelParticlesPacket(particle, false, px, y, pz, 0.0F, 0.05F, 0.0F, 0.0F, 1));
                }
            }
            if (!packets.isEmpty()) {
                player.connection.send(new ClientboundBundlePacket(packets));
            }
        }
    }

    private static SoundEvent sound(String path) {
        return BuiltInRegistries.SOUND_EVENT.get(Antarchy.id(path));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("item.antarchy.ultimate_mace.leap").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.antarchy.ultimate_mace.aftershock").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public int getEnchantmentValue() {
        return AntarchySettings.ultimateMaceEnchantability();
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment == Enchantments.SMITE
                || enchantment == Enchantments.BANE_OF_ARTHROPODS
                || enchantment == Enchantments.FIRE_ASPECT
                || super.canApplyAtEnchantingTable(stack, enchantment);
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {
        return false;
    }
}
