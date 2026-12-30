package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.anthology.boss.ground.GroundSurface;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class AntzillaFlyers {
    static final double HIGH = 4.0D;
    private static final double RANGE = 72.0D;
    private static final int PATIENCE = 40;
    private static final int AGAIN = 15;
    private static final int LANDS_BACK = 2;
    private static final int WARNING = 20;
    private static final int FLIGHT = 14;
    private static final int PACE_TICKS = 4;
    private static final double MOST_LEAD = 24.0D;
    private static final double WIDE = 3.5D;
    private static final double SAFE = 1.5D;
    private static final int GROUNDED_TICKS = 60;
    private static final int LONGEST_FALL = 200;
    private static final int CAUGHT_TICKS = 200;
    private static final double THROWN_DOWN = 1.4D;
    private static final double MOUTH_UP = 1.3D;

    private final AntzillaFight fight;
    private final Map<UUID, Flyer> flyers = new HashMap<>();
    private boolean leftNext;

    private static final class Flyer {
        private final Vec3[] trail = new Vec3[PACE_TICKS + 1];
        private int seen;
        private int aloft;
        private long fires;
        private long lands;
        @Nullable
        private Vec3 spot;
        private long hitAt = Long.MIN_VALUE;
        private boolean falling;

        private void see(Vec3 at) {
            this.trail[this.seen++ % this.trail.length] = at;
        }

        private Vec3 pace() {
            if (this.seen < this.trail.length) {
                return Vec3.ZERO;
            }
            Vec3 now = this.trail[(this.seen - 1) % this.trail.length];
            return now.subtract(this.trail[this.seen % this.trail.length]).scale(1.0D / PACE_TICKS);
        }

        private boolean idle() {
            return this.aloft == 0 && this.fires == 0L && this.lands == 0L && this.hitAt == Long.MIN_VALUE;
        }

        private void letGo() {
            this.hitAt = Long.MIN_VALUE;
            this.falling = false;
        }

        private void forget() {
            this.aloft = 0;
            this.fires = 0L;
            this.lands = 0L;
            this.spot = null;
        }
    }

    AntzillaFlyers(AntzillaFight fight) {
        this.fight = fight;
    }

    void callOff() {
        this.flyers.values().forEach(Flyer::forget);
        if (!this.fight.boss().isAlive()) {
            this.catchFalling();
        }
    }

    private void catchFalling() {
        for (Player player : this.fight.level().players()) {
            Flyer flyer = this.flyers.get(player.getUUID());
            if (flyer != null && flyer.falling) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, CAUGHT_TICKS));
            }
        }
    }

    void tick(long now) {
        boolean shoots = this.shoots();
        if (!this.flyers.isEmpty()) {
            this.flyers.keySet().removeIf(id -> this.fight.level().getPlayerByUUID(id) == null);
        }
        for (Player player : this.fight.level().players()) {
            Flyer flyer = this.flyers.get(player.getUUID());
            if (flyer == null) {
                if (!shoots || !flies(player) || !this.inRange(player) || !this.aloft(player)) {
                    continue;
                }
                flyer = new Flyer();
                this.flyers.put(player.getUUID(), flyer);
            }
            this.follow(player, flyer, now, shoots);
            if (flyer.idle()) {
                this.flyers.remove(player.getUUID());
            }
        }
    }

    private void follow(Player player, Flyer flyer, long now, boolean shoots) {
        if (!this.fight.boss().canTargetEntity(player)) {
            flyer.letGo();
        }
        flyer.see(player.position());
        this.holdDown(player, flyer, now);
        if (flyer.lands > 0L) {
            this.land(player, flyer, now);
        } else if (!shoots || !this.inRange(player)) {
            flyer.forget();
        } else if (flyer.fires > 0L) {
            this.aim(player, flyer, now);
        } else {
            this.watch(player, flyer, now);
        }
    }

    private boolean inRange(Player player) {
        return this.fight.boss().canTargetEntity(player) && player.distanceToSqr(this.fight.boss()) < RANGE * RANGE;
    }

    private boolean shoots() {
        return this.fight.boss().awake() && switch (this.fight.boss().action()) {
            case SCREAM_BREAK, MISFIRE, PULSE -> false;
            default -> true;
        };
    }

    private double height(Player player) {
        double under = GroundSurface.height(this.fight.level(), Mth.floor(player.getX()), Mth.floor(player.getZ()), player.getY());
        return player.getY() - (Double.isNaN(under) ? this.fight.onFloor(player.position()).y : under);
    }

    private static boolean flies(Player player) {
        return player.isFallFlying() || player.getAbilities().flying || player.isPassenger();
    }

    private boolean above(Player player, double height) {
        return !player.getRootVehicle().onGround() && this.fight.boss().heldId() != player.getId() && this.height(player) > height;
    }

    private boolean aloft(Player player) {
        return flies(player) && this.above(player, HIGH);
    }

    private void watch(Player player, Flyer flyer, long now) {
        flyer.aloft = this.aloft(player) ? flyer.aloft + 1 : Math.max(0, flyer.aloft - LANDS_BACK);
        if (flyer.aloft < PATIENCE) {
            return;
        }
        flyer.fires = now + WARNING;
        this.fight.boss().sound(AntzillaSounds.INHALE.get(), 5.0F, 1.6F);
        this.fight.effects().star(this.muzzle(), 2.5D);
    }

    private void aim(Player player, Flyer flyer, long now) {
        if (!this.above(player, HIGH)) {
            flyer.forget();
            return;
        }
        if (now < flyer.fires) {
            return;
        }
        Vec3 lead = flyer.pace().scale(FLIGHT);
        if (lead.length() > MOST_LEAD) {
            lead = lead.normalize().scale(MOST_LEAD);
        }
        flyer.spot = player.position().add(lead);
        flyer.lands = now + FLIGHT;
        Vec3 from = this.muzzle();
        this.leftNext = !this.leftNext;
        this.fight.boss().sound(AntzillaSounds.POP.get(), 5.0F, 1.5F);
        this.fight.effects().star(from, 3.0D);
        this.fight.addProp(AntzillaMissileEntity.shot(this.fight.level(), AntzillaMissileEntity.Kind.BIG_SHOT, from, flyer.spot, FLIGHT));
    }

    private Vec3 muzzle() {
        AntzillaPart first = this.leftNext ? AntzillaPart.LEFT_CLAW : AntzillaPart.RIGHT_CLAW;
        AntzillaPart second = this.leftNext ? AntzillaPart.RIGHT_CLAW : AntzillaPart.LEFT_CLAW;
        AntzillaEntity boss = this.fight.boss();
        AntzillaPart from = boss.hasClaw(first) ? first : boss.hasClaw(second) ? second : AntzillaPart.HEAD;
        return boss.partPosition(from).add(0.0D, MOUTH_UP, 0.0D);
    }

    private void land(Player player, Flyer flyer, long now) {
        if (now < flyer.lands || flyer.spot == null) {
            return;
        }
        Vec3 spot = flyer.spot;
        flyer.forget();
        flyer.aloft = PATIENCE - AGAIN;
        this.fight.effects().broken(spot);
        this.fight.effects().send(AntzillaEffects.acid(), spot, 24, WIDE * 0.4D, WIDE * 0.4D, 0.05D);
        if (this.fight.boss().canTargetEntity(player) && player.position().distanceToSqr(spot) < WIDE * WIDE && this.above(player, SAFE)) {
            this.bringDown(player, flyer, now);
        }
    }

    private void bringDown(Player player, Flyer flyer, long now) {
        flyer.aloft = 0;
        flyer.hitAt = now;
        flyer.falling = true;
        player.stopRiding();
        player.setOnGround(false);
        stopFlying(player);
        this.fight.hit(player, AntzillaStrike.Kind.FLAK, player.position());
        if (player.isAlive()) {
            this.fight.throwDown(player, THROWN_DOWN);
        }
        this.fight.boss().sound(AntzillaSounds.CRACK.get(), 4.0F, 0.8F);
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
            if (player.isPassenger() && this.aloft(player)) {
                player.stopRiding();
            }
        } else {
            flyer.letGo();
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
