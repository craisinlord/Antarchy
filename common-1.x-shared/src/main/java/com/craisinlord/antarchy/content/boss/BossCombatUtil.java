package com.craisinlord.antarchy.content.boss;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyTags;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

public final class BossCombatUtil {
    private BossCombatUtil() {}

    private static final long FORGET_TICKS = 24000L;
    private static WeakReference<MinecraftServer> server = new WeakReference<>(null);
    private static final Map<UUID, MagicWindowState> MAGIC_WINDOWS = new HashMap<>();
    private static final Map<UUID, Long> MAGIC_WARD_EXPIRY_TICK = new HashMap<>();
    private static final Map<UUID, Integer> MAGIC_WARD_BREACH_COUNTS = new HashMap<>();

    private static final class MagicWindowState {
        long windowStartTick;
        float accumulated;
    }

    public static boolean isOutOfDamageRange(Mob boss, double range) {
        if (range <= 0.0D) {
            return false;
        }
        return boss.level().getNearestPlayer(boss, range) == null;
    }

    public static float damageRangeMultiplier(LivingEntity boss, DamageSource source, double fullRange, double zeroRange) {
        Entity attacker = source.getEntity();
        if (fullRange <= 0.0D || attacker == null || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return 1.0F;
        }
        double distance = attacker.distanceTo(boss);
        if (distance <= fullRange) {
            return 1.0F;
        }
        if (distance >= zeroRange) {
            return 0.0F;
        }
        return (float) ((zeroRange - distance) / (zeroRange - fullRange));
    }

    public static void clampHalfHealthCrossing(LivingEntity boss, float preHitHealth, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        float halfHealth = boss.getMaxHealth() * 0.5F;
        if (preHitHealth > halfHealth && boss.getHealth() < halfHealth) {
            boss.setHealth(halfHealth);
        }
    }

    public static boolean isMagicBurstSource(DamageSource source) {
        if (source.is(AntarchyTags.DamageType.ANTARCHY_MAGIC_BURST)) {
            return true;
        }
        ResourceLocation typeId = source.typeHolder().unwrapKey().map(ResourceKey::location).orElse(null);
        if (typeId == null) {
            return false;
        }
        for (String namespace : AntarchySettings.magicBurstDamageNamespaces()) {
            if (typeId.getNamespace().equals(namespace)) {
                return true;
            }
        }
        return false;
    }

    public static float trackMagicBurstWindow(LivingEntity boss, float amount, int windowTicks) {
        long now = boss.level().getGameTime();
        forgetOld(boss, now);
        MagicWindowState state = MAGIC_WINDOWS.computeIfAbsent(boss.getUUID(), id -> new MagicWindowState());
        if (now - state.windowStartTick >= windowTicks) {
            state.windowStartTick = now;
            state.accumulated = 0.0F;
        }
        state.accumulated += amount;
        return state.accumulated;
    }

    private static void forgetOld(LivingEntity boss, long now) {
        MinecraftServer current = boss.level().getServer();
        if (current == null) {
            return;
        }
        if (server.get() != current) {
            server = new WeakReference<>(current);
            MAGIC_WINDOWS.clear();
            MAGIC_WARD_EXPIRY_TICK.clear();
            MAGIC_WARD_BREACH_COUNTS.clear();
            return;
        }
        MAGIC_WINDOWS.entrySet().removeIf(entry -> !entry.getKey().equals(boss.getUUID()) && now - entry.getValue().windowStartTick >= FORGET_TICKS);
        MAGIC_WARD_EXPIRY_TICK.values().removeIf(expiry -> expiry <= now);
        MAGIC_WARD_BREACH_COUNTS.keySet().removeIf(id -> !id.equals(boss.getUUID()) && !MAGIC_WINDOWS.containsKey(id));
    }

    public static float cappedMagicBurst(LivingEntity boss, DamageSource source, float amount) {
        if (!boss.getType().is(AntarchyTags.Entities.SPELL_RESISTANT_BOSS) || !isMagicBurstSource(source)) {
            return amount;
        }
        float maxHealth = boss.getMaxHealth();
        float perHitCap = maxHealth * (float) AntarchySettings.bossMagicPerHitCapFraction();
        float budget = remainingWindowBudget(boss, maxHealth * (float) AntarchySettings.bossMagicWindowCapFraction());
        return Math.min(amount, Math.min(perHitCap, budget));
    }

    public static float remainingWindowBudget(LivingEntity boss, float windowCap) {
        MagicWindowState state = MAGIC_WINDOWS.get(boss.getUUID());
        if (state == null) {
            return windowCap;
        }
        long now = boss.level().getGameTime();
        if (now - state.windowStartTick >= AntarchySettings.bossMagicWindowTicks()) {
            return windowCap;
        }
        return Math.max(0.0F, windowCap - state.accumulated);
    }

    public static boolean isMagicWarded(LivingEntity boss) {
        Long expiryTick = MAGIC_WARD_EXPIRY_TICK.get(boss.getUUID());
        return expiryTick != null && boss.level().getGameTime() < expiryTick;
    }

    public static void triggerMagicWard(LivingEntity boss, int durationTicks) {
        MAGIC_WARD_EXPIRY_TICK.put(boss.getUUID(), boss.level().getGameTime() + durationTicks);
        MAGIC_WARD_BREACH_COUNTS.remove(boss.getUUID());
    }

    public static int recordMagicWindowBreach(LivingEntity boss) {
        return MAGIC_WARD_BREACH_COUNTS.merge(boss.getUUID(), 1, Integer::sum);
    }
}
