package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.damage.AntarchyDamageTypes;
import com.craisinlord.anthology.boss.ground.GroundMark;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

final class BrutalflyStrike {
    private static final double REACH_UP = 4.0D;
    private static final double REACH_DOWN = 3.0D;
    private static final double JUMP_CLEARANCE = 0.6D;

    final GroundMark mark;
    final Kind kind;
    @Nullable
    private final Runnable onLand;
    private final Map<UUID, Long> struck = new HashMap<>();
    private boolean landed;

    BrutalflyStrike(GroundMark mark, Kind kind, @Nullable Runnable onLand) {
        this.mark = mark;
        this.kind = kind;
        this.onLand = onLand;
    }

    void land(long now) {
        if (!this.landed && now >= this.mark.strike()) {
            this.landed = true;
            if (this.onLand != null) {
                this.onLand.run();
            }
        }
    }

    AABB area() {
        double reach = this.mark.reach() + 1.0D;
        return new AABB(this.mark.x() - reach, this.mark.y() - REACH_DOWN, this.mark.z() - reach,
                this.mark.x() + reach, this.mark.y() + REACH_UP, this.mark.z() + reach);
    }

    boolean touches(LivingEntity victim, double floor, long now) {
        Long last = this.struck.get(victim.getUUID());
        if (last != null && (this.kind.repeatTicks <= 0 || now - last < this.kind.repeatTicks)) {
            return false;
        }
        double height = victim.getY() - this.mark.y();
        if (height > REACH_UP || height < -REACH_DOWN) {
            return false;
        }
        if (this.kind.groundOnly && victim.getY() - floor > JUMP_CLEARANCE) {
            return false;
        }
        double padding = this.kind.groundOnly ? 0.0D : victim instanceof Player ? GroundMark.PLAYER_PADDING : victim.getBbWidth() * 0.5D;
        return this.mark.containsAt(victim.getX(), victim.getZ(), padding, now);
    }

    void struck(LivingEntity victim, long now) {
        this.struck.put(victim.getUUID(), now);
    }

    enum Kind {
        SLAM(1.0F, 1.4D, 0.5D, AntarchyDamageTypes.BRUTALFLY_SLAM, 0, false, null, 0, 0),
        POISON(0.08F, 0.0D, 0.0D, AntarchyDamageTypes.BRUTALFLY_POISON, 10, true, MobEffects.POISON, 60, 0),
        POLLEN(0.2F, 0.0D, 0.0D, AntarchyDamageTypes.BRUTALFLY_POLLEN, 15, false, MobEffects.WEAKNESS, 100, 0),
        SPLASH(0.5F, 0.6D, 0.3D, AntarchyDamageTypes.BRUTALFLY_POISON, 0, false, null, 0, 0),
        BITE(1.3F, 1.4D, 0.4D, AntarchyDamageTypes.BRUTALFLY_GRAB, 0, false, null, 0, 0),
        RAM(1.2F, 2.2D, 0.6D, AntarchyDamageTypes.BRUTALFLY_SLAM, 0, false, null, 0, 0),
        WING(1.2F, 1.8D, 0.5D, AntarchyDamageTypes.BRUTALFLY_SLAM, 0, false, null, 0, 0),
        DEBRIS(0.2F, 0.0D, 0.0D, AntarchyDamageTypes.BRUTALFLY_SLAM, 0, false, null, 0, 0),
        SHOVE(0.0F, 2.6D, 0.55D, null, 0, false, null, 0, 0),
        GUST(0.0F, 1.0D, 0.25D, null, 0, false, null, 0, 0),
        SCREECH(0.5F, 3.0D, 0.6D, AntarchyDamageTypes.BRUTALFLY_SLAM, 0, false, null, 0, 0),
        STICKY(0.0F, 0.0D, 0.0D, null, 10, true, MobEffects.MOVEMENT_SLOWDOWN, 30, 3),
        BLADE(1.2F, 1.2D, 0.4D, AntarchyDamageTypes.BRUTALFLY_RAZOR, 0, false, null, 0, 0),
        GRAB(1.1F, 1.6D, 0.5D, AntarchyDamageTypes.BRUTALFLY_GRAB, 0, false, null, 0, 0);

        final float damage;
        final double knockback;
        final double lift;
        @Nullable
        final ResourceKey<DamageType> type;
        final int repeatTicks;
        final boolean groundOnly;
        @Nullable
        private final Holder<MobEffect> effect;
        private final int effectTicks;
        private final int effectLevel;

        Kind(float damage, double knockback, double lift, @Nullable ResourceKey<DamageType> type, int repeatTicks, boolean groundOnly,
             @Nullable Holder<MobEffect> effect, int effectTicks, int effectLevel) {
            this.damage = damage;
            this.knockback = knockback;
            this.lift = lift;
            this.type = type;
            this.repeatTicks = repeatTicks;
            this.groundOnly = groundOnly;
            this.effect = effect;
            this.effectTicks = effectTicks;
            this.effectLevel = effectLevel;
        }

        @Nullable
        MobEffectInstance effect() {
            return this.effect == null ? null : new MobEffectInstance(this.effect, this.effectTicks, this.effectLevel);
        }
    }
}
