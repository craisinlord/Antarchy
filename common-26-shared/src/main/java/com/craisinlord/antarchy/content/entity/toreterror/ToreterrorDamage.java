package com.craisinlord.antarchy.content.entity.toreterror;

import com.craisinlord.antarchy.config.AntarchySettings;
import java.util.function.DoubleSupplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

enum ToreterrorDamage {
    SWEEP(AntarchySettings::toreterrorSpinDamageRatio, 42.0D),
    PIVOT(AntarchySettings::toreterrorSpinDamageRatio, 39.0D),
    RICOCHET(AntarchySettings::toreterrorSpinDamageRatio, 36.0D),
    SPRAY(AntarchySettings::waterBombDamage, 4.5D),
    SMALL_BOMB(AntarchySettings::waterBombDamage, 4.75D),
    BIG_BOMB(AntarchySettings::waterBombDamage, 8.0D),
    CANNON(AntarchySettings::waterBombDamage, 6.0D),
    GEYSER(AntarchySettings::waterBombDamage, 6.0D),
    LAUNCH(AntarchySettings::toreterrorJumpAttackDamage, 2.2D),
    SMALL_SLAM(AntarchySettings::toreterrorJumpAttackDamage, 2.7D),
    SLAM(AntarchySettings::toreterrorJumpAttackDamage, 3.6D),
    BIG_SLAM(AntarchySettings::toreterrorJumpAttackDamage, 4.1D),
    WAVE(AntarchySettings::toreterrorJumpAttackDamage, 1.8D);

    private static final float LEAST_SHARE = 0.13F;
    private static final float LEFT_ALIVE = 1.0F;
    private static final float GUARD_BREAK_SECONDS = 5.0F;

    private final DoubleSupplier setting;
    private final double scale;

    ToreterrorDamage(DoubleSupplier setting, double scale) {
        this.setting = setting;
        this.scale = scale;
    }

    float amount() {
        return (float) (this.setting.getAsDouble() * this.scale);
    }

    static boolean deal(ServerLevel level, LivingEntity victim, DamageSource source, float amount, boolean breaksGuard) {
        float share = shareThroughArmor(level, victim, source, amount);
        float before = victim.getHealth() + victim.getAbsorptionAmount();
        boolean guarding = victim.isBlocking();
        if (!victim.hurtServer(level, source, amount)) {
            if (guarding && breaksGuard && victim instanceof Player player) {
                breakGuard(level, player);
            }
            return false;
        }
        float lost = before - victim.getHealth() - victim.getAbsorptionAmount();
        if (victim instanceof Player && victim.isAlive() && lost > 0.0F && share < LEAST_SHARE) {
            pierce(victim, lost * (LEAST_SHARE / share - 1.0F));
        }
        return true;
    }

    private static void breakGuard(ServerLevel level, Player player) {
        ItemStack shield = player.getItemBlockingWith();
        BlocksAttacks guard = shield == null ? null : shield.get(DataComponents.BLOCKS_ATTACKS);
        if (guard != null) {
            guard.disable(level, player, GUARD_BREAK_SECONDS, shield);
        }
    }

    private static float shareThroughArmor(ServerLevel level, LivingEntity victim, DamageSource source, float amount) {
        if (amount <= 0.0F) {
            return 1.0F;
        }
        float afterArmor = CombatRules.getDamageAfterAbsorb(victim, amount, source, victim.getArmorValue(), (float) victim.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
        float afterMagic = CombatRules.getDamageAfterMagicAbsorb(afterArmor, EnchantmentHelper.getDamageProtection(level, victim, source));
        return Math.max(0.005F, afterMagic / amount);
    }

    private static void pierce(LivingEntity victim, float amount) {
        float absorbed = Math.min(victim.getAbsorptionAmount(), amount);
        victim.setAbsorptionAmount(victim.getAbsorptionAmount() - absorbed);
        float health = victim.getHealth();
        victim.setHealth(Math.max(Math.min(health, LEFT_ALIVE), health - (amount - absorbed)));
    }
}
