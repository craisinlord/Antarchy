package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class KingFlyers {
    private static final double HIGH = 4.0D;
    private static final double SAFE = 1.5D;
    private static final int PATIENCE = 40;
    private static final int AGAIN = 20;
    private static final int LANDS_BACK = 2;
    private static final int CHARGES = 24;
    private static final int LOCKS = 7;
    private static final double MOST_LEAD = 14.0D;
    private static final double WIDE = 3.2D;
    private static final int SPARKS_EVERY = 3;
    private static final int GROUNDED_TICKS = 60;
    private static final int LONGEST_FALL = 200;
    private static final double THROWN_DOWN = 1.4D;

    private final KingFight fight;
    private final Map<UUID, Flyer> flyers = new HashMap<>();

    private static final class Flyer {
        private int aloft;
        private long strikes;
        @Nullable
        private Vec3 spot;
        private double lastY;
        private long hitAt = Long.MIN_VALUE;
        private boolean falling;
    }

    KingFlyers(KingFight fight) {
        this.fight = fight;
    }

    void clear() {
        this.flyers.clear();
    }

    void tick(long now) {
        boolean strikes = this.fight.place().active() && !this.fight.flow().arriving() && !this.fight.boss().isDeadOrDying() && this.fight.boss().openingAt(now) == KingOpening.NONE;
        this.flyers.keySet().removeIf(id -> this.fight.level().getPlayerByUUID(id) == null);
        for (Player player : this.fight.players()) {
            Flyer flyer = this.flyers.computeIfAbsent(player.getUUID(), id -> new Flyer());
            this.holdDown(player, flyer, now);
            if (!strikes) {
                flyer.aloft = 0;
                flyer.strikes = 0L;
                flyer.spot = null;
            } else if (flyer.strikes > 0L) {
                this.charge(player, flyer, now);
            } else {
                this.watch(player, flyer, now);
            }
            flyer.lastY = player.getY();
        }
    }

    private double height(Player player) {
        KingPlace place = this.fight.place();
        return player.getY() - (place.onTree() ? place.middle().y : place.ground(player.position()).y);
    }

    private boolean aloft(Player player) {
        return (player.isFallFlying() || player.getAbilities().flying || player.isPassenger()) && this.height(player) > HIGH;
    }

    private void watch(Player player, Flyer flyer, long now) {
        flyer.aloft = this.aloft(player) ? flyer.aloft + 1 : Math.max(0, flyer.aloft - LANDS_BACK);
        if (flyer.aloft < PATIENCE) {
            return;
        }
        flyer.strikes = now + CHARGES;
        this.fight.effects().charge(KingHead.CROWN);
        this.fight.effects().sound(AntarchySoundEvents.KING_DECREE_CAST.get(), this.fight.mouth(KingHead.CROWN), 4.0F, 1.5F);
        this.fight.effects().sound(SoundEvents.TRIDENT_THUNDER.value(), player.position(), 0.8F, 1.6F);
    }

    private void charge(Player player, Flyer flyer, long now) {
        long left = flyer.strikes - now;
        if (left > LOCKS) {
            if (!this.aloft(player)) {
                flyer.strikes = 0L;
                flyer.aloft = 0;
                return;
            }
            if (now % SPARKS_EVERY == 0L) {
                this.fight.effects().gather(player.position(), 1.0D - (double) left / CHARGES);
            }
            return;
        }
        if (flyer.spot == null) {
            Vec3 ahead = this.fight.read().lead(player, LOCKS, MOST_LEAD);
            flyer.spot = ahead.add(0.0D, (player.getY() - flyer.lastY) * LOCKS, 0.0D);
            this.fight.effects().sound(SoundEvents.TRIDENT_THUNDER.value(), flyer.spot, 1.2F, 2.0F);
        }
        if (left > 0L) {
            this.fight.effects().puff(ParticleTypes.ELECTRIC_SPARK, flyer.spot, 12, WIDE * 0.4D, 0.1D);
            return;
        }
        Vec3 spot = flyer.spot;
        flyer.spot = null;
        flyer.strikes = 0L;
        flyer.aloft = AGAIN;
        this.fight.effects().bolt(spot, true);
        if (player.position().distanceToSqr(spot) < WIDE * WIDE && this.height(player) > SAFE) {
            this.bringDown(player, flyer, now);
        }
    }

    private void bringDown(Player player, Flyer flyer, long now) {
        flyer.aloft = 0;
        flyer.hitAt = now;
        flyer.falling = true;
        player.stopRiding();
        stopFlying(player);
        EntityMotionSync.invulnerableTime(player, 0);
        this.fight.hurt(player, KingHit.BOLT, Vec3.ZERO);
        player.setDeltaMovement(0.0D, -THROWN_DOWN, 0.0D);
        EntityMotionSync.mark(player);
        player.resetFallDistance();
    }

    private void holdDown(Player player, Flyer flyer, long now) {
        if (flyer.hitAt == Long.MIN_VALUE) {
            return;
        }
        long since = now - flyer.hitAt;
        if (flyer.falling) {
            player.resetFallDistance();
            flyer.falling = !player.onGround() && !player.isInWater() && since < LONGEST_FALL;
        }
        if (flyer.falling || since < GROUNDED_TICKS) {
            stopFlying(player);
        } else {
            flyer.hitAt = Long.MIN_VALUE;
        }
    }

    private static void stopFlying(Player player) {
        if (player.isFallFlying()) {
            player.stopFallFlying();
        }
        if (player.getAbilities().flying) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
    }
}
