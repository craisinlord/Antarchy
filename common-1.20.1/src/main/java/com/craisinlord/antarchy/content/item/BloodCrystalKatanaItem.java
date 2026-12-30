package com.craisinlord.antarchy.content.item;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.compat.entity.EntityReach;
import com.craisinlord.antarchy.compat.item.WeaponAttributes;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.client.BloodCrystalKatanaTrailClientState;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.BloodCrystalKatanaTrailPayload;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class BloodCrystalKatanaItem extends SwordItem {
    private static final ResourceLocation ATTACK_RANGE_MODIFIER_ID =
            Antarchy.id("blood_crystal_katana_attack_range");
    private static final float FULL_SWING_THRESHOLD = 0.9F;
    private static final Map<UUID, Long> LAST_DASH_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> DASH_UNTIL_TICK = new ConcurrentHashMap<>();

    private final Tier tier;
    private final int attackDamage;
    private final float attackSpeed;

    public BloodCrystalKatanaItem(Tier tier, Item.Properties properties, int attackDamage, float attackSpeed) {
        super(tier, attackDamage, attackSpeed, properties);
        this.tier = tier;
        this.attackDamage = attackDamage;
        this.attackSpeed = attackSpeed;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) {
            return super.getDefaultAttributeModifiers(slot);
        }
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder =
                WeaponAttributes.base(this.tier, this.attackDamage, this.attackSpeed);
        EntityReach.addModifier(builder, ATTACK_RANGE_MODIFIER_ID, AntarchySettings.bloodCrystalKatanaReachBonus());
        return builder.build();
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean result = super.hurtEnemy(stack, target, attacker);
        if (attacker instanceof ServerPlayer player) {
            performDash(player, player.getAttackStrengthScale(0.0F) >= FULL_SWING_THRESHOLD);
        }
        return result;
    }

    public static void performDash(ServerPlayer player, boolean fullSwing) {
        long now = player.level().getGameTime();
        Long last = LAST_DASH_TICK.get(player.getUUID());
        if (last != null && now >= last && now - last < AntarchySettings.bloodCrystalKatanaDashCooldownTicks()) {
            return;
        }
        LAST_DASH_TICK.put(player.getUUID(), now);
        DASH_UNTIL_TICK.put(player.getUUID(), now + AntarchySettings.bloodCrystalKatanaTrailDurationTicks());

        Vec3 look = player.getLookAngle();
        Vec3 horizontal = new Vec3(look.x, 0.0D, look.z);
        if (horizontal.lengthSqr() < 1.0E-6D) {
            horizontal = Vec3.directionFromRotation(0.0F, player.getYRot());
        }

        Vec3 launch = horizontal.normalize().scale(AntarchySettings.bloodCrystalKatanaLaunchStrength())
                .add(0.0D, 0.12D, 0.0D);
        player.setDeltaMovement(player.getDeltaMovement().add(launch));
        player.hasImpulse = true;
        player.hurtMarked = true;

        AntarchyNetwork.sendToTrackingAndSelf(player, new BloodCrystalKatanaTrailPayload(player.getId(), AntarchySettings.bloodCrystalKatanaTrailDurationTicks()));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                AntarchySoundEvents.BLOOD_CRYSTAL_KATANA_DASH.get(), SoundSource.PLAYERS, 1.0F, 1.0F);

        int invulnTicks = AntarchySettings.bloodCrystalKatanaInvulnTicks();
        if (fullSwing && invulnTicks > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, invulnTicks, 4, false, false, false));
        }
    }

    public static boolean isDashing(Entity entity) {
        if (!(entity instanceof Player)) {
            return false;
        }
        if (entity.level().isClientSide()) {
            return BloodCrystalKatanaTrailClientState.getRemainingTicks(entity.getId()) > 0;
        }
        Long until = DASH_UNTIL_TICK.get(entity.getUUID());
        if (until == null) {
            return false;
        }
        long remaining = until - entity.level().getGameTime();
        if (remaining <= 0L || remaining > AntarchySettings.bloodCrystalKatanaTrailDurationTicks()) {
            DASH_UNTIL_TICK.remove(entity.getUUID());
            return false;
        }
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable("tooltip.antarchy.blood_crystal_katana.launch").withStyle(ChatFormatting.RED));
        tooltipComponents.add(Component.translatable("tooltip.antarchy.blood_crystal_katana.dash").withStyle(ChatFormatting.RED));
        tooltipComponents.add(Component.translatable("tooltip.antarchy.blood_crystal_katana.trail").withStyle(ChatFormatting.DARK_RED));
        super.appendHoverText(stack, level, tooltipComponents, tooltipFlag);
    }
}
