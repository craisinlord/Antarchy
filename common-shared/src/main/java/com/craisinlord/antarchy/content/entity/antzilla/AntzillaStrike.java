package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.antarchy.content.damage.AntarchyDamageTypes;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

final class AntzillaStrike {
    private static final double REACH_UP = 4.0D;
    private static final double REACH_DOWN = 4.0D;
    private static final double JUMP_CLEARANCE = 0.5D;
    private static final int POOL_REPEAT_TICKS = 10;

    final GroundMark mark;
    final Kind kind;
    @Nullable
    private final Runnable onLand;
    @Nullable
    private Consumer<LivingEntity> onHit;
    private final Map<UUID, Long> struck = new HashMap<>();
    private boolean landed;
    private boolean unmarked;
    private boolean hitSomeone;

    AntzillaStrike(GroundMark mark, Kind kind, @Nullable Runnable onLand) {
        this.mark = mark;
        this.kind = kind;
        this.onLand = onLand;
    }

    AntzillaStrike unmarked() {
        this.unmarked = true;
        return this;
    }

    AntzillaStrike onHit(Consumer<LivingEntity> onHit) {
        this.onHit = onHit;
        return this;
    }

    boolean shown() {
        return !this.unmarked;
    }

    boolean hitSomeone() {
        return this.hitSomeone;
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
                this.mark.x() + reach, this.mark.y() + (this.kind.dome ? reach : REACH_UP), this.mark.z() + reach);
    }

    boolean touches(LivingEntity victim, AntzillaGround ground, long now) {
        Long last = this.struck.get(victim.getUUID());
        if (last != null && (this.kind != Kind.ACID || now - last < POOL_REPEAT_TICKS)) {
            return false;
        }
        double height = victim.getY() - this.mark.y();
        if (this.kind.dome) {
            double reach = this.mark.reach() + (victim instanceof Player ? GroundMark.PLAYER_PADDING : victim.getBbWidth() * 0.5D);
            double x = victim.getX() - this.mark.x();
            double z = victim.getZ() - this.mark.z();
            double up = Math.max(0.0D, height);
            return height >= -REACH_DOWN && x * x + up * up + z * z <= reach * reach;
        }
        if (height > REACH_UP || height < -REACH_DOWN) {
            return false;
        }
        if (this.mark.shape() == GroundMark.Shape.RING) {
            return victim.onGround() && this.mark.ringTouches(victim.getX(), victim.getZ(), now) && grounded(victim, ground);
        }
        double padding = victim instanceof Player ? GroundMark.PLAYER_PADDING : victim.getBbWidth() * 0.5D;
        return this.mark.containsAt(victim.getX(), victim.getZ(), this.kind == Kind.ACID ? 0.0D : padding, now)
                && (this.kind != Kind.ACID || grounded(victim, ground));
    }

    private static boolean grounded(LivingEntity victim, AntzillaGround ground) {
        return victim.getY() - ground.height(victim.getX(), victim.getZ(), victim.getY()) < JUMP_CLEARANCE;
    }

    void struck(LivingEntity victim, long now) {
        this.struck.put(victim.getUUID(), now);
        this.hitSomeone = true;
        if (this.onHit != null) {
            this.onHit.accept(victim);
        }
    }

    enum Kind {
        SWEEP(0.45F, 0.9D, 0.35D, AntarchyDamageTypes.ANTZILLA_SWEEP, 0, 0),
        SLAM(0.65F, 1.2D, 0.45D, AntarchyDamageTypes.ANTZILLA_SLAM, 0, 0),
        SHOT(0.3F, 0.5D, 0.3D, AntarchyDamageTypes.ANTZILLA_SHOT, 60, 0),
        BIG_SHOT(0.6F, 1.5D, 0.6D, AntarchyDamageTypes.ANTZILLA_BIG_SHOT, 120, 1),
        CHARGE(0.65F, 2.0D, 0.6D, AntarchyDamageTypes.ANTZILLA_CHARGE, 0, 0),
        GRAB(0.0F, 0.0D, 0.0D, AntarchyDamageTypes.ANTZILLA_GRAB_SLAM, 0, 0),
        GRAB_SLAM(1.3F, 0.6D, 0.3D, AntarchyDamageTypes.ANTZILLA_GRAB_SLAM, 0, 0),
        SWAT(0.55F, 1.8D, 0.5D, AntarchyDamageTypes.ANTZILLA_SWAT, 0, 0),
        METEOR(0.5F, 0.8D, 0.4D, AntarchyDamageTypes.ANTZILLA_METEOR, 60, 0),
        ACID(0.05F, 0.0D, 0.0D, AntarchyDamageTypes.ANTZILLA_ACID, 40, 0),
        STOMP(0.35F, 0.9D, 0.4D, AntarchyDamageTypes.ANTZILLA_STOMP, 0, 0),
        RING(0.25F, 2.4D, 0.7D, AntarchyDamageTypes.ANTZILLA_RING, 60, 0),
        BELLY(0.65F, 2.6D, 0.8D, AntarchyDamageTypes.ANTZILLA_BELLY, 0, 0),
        EMERGE(0.4F, 1.4D, 0.6D, AntarchyDamageTypes.ANTZILLA_EMERGE, 0, 0),
        LASER(0.4F, 0.2D, 0.1D, AntarchyDamageTypes.ANTZILLA_LASER, 100, 1),
        FLAK(0.35F, 0.0D, 0.0D, AntarchyDamageTypes.ANTZILLA_SHOT, 60, 0),
        PULSE(1.0F, 1.4D, 0.4D, AntarchyDamageTypes.ANTZILLA_PULSE, 160, 1, true),
        MELTDOWN(3.0F, 3.0D, 1.0D, AntarchyDamageTypes.ANTZILLA_MELTDOWN, 200, 2, true);

        final float damage;
        final double knockback;
        final double lift;
        final ResourceKey<DamageType> type;
        final int irradiates;
        final int irradiateLevel;
        final boolean dome;

        Kind(float damage, double knockback, double lift, ResourceKey<DamageType> type, int irradiates, int irradiateLevel) {
            this(damage, knockback, lift, type, irradiates, irradiateLevel, false);
        }

        Kind(float damage, double knockback, double lift, ResourceKey<DamageType> type, int irradiates, int irradiateLevel, boolean dome) {
            this.type = type;
            this.irradiates = irradiates;
            this.irradiateLevel = irradiateLevel;
            this.damage = damage;
            this.knockback = knockback;
            this.lift = lift;
            this.dome = dome;
        }
    }
}
