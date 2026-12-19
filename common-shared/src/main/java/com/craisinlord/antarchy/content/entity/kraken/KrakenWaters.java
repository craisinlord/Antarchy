package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.anthology.boss.BossClock;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import com.craisinlord.antarchy.mixins.LivingEntityJumpingAccessor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class KrakenWaters {
    private static final Owner[] NONE = new Owner[0];
    private static final double HOLD = 0.045D;
    // has to stay under swim speed (0.02)
    private static final double GENTLEST = 0.012D;
    private static final double SWIM_HELP = 0.01D;
    private static final double SPOUT_LIFT = 0.11D;
    private static final double SPOUT_TOP_SPEED = 0.55D;
    private static final double WHIRL_PUSH = 0.0008D;
    private static final double SPOUT_PULL = 0.009D;
    private static final double JUMP_RISE = 0.28D;
    private static final double SWIM_RISE = 0.42D;
    private static final double PADDLE_RISE = 0.24D;
    private static final double RISE_PULL = 0.09D;
    private static final double ROOM_ABOVE = 1.5D;
    private static final double POOL_LIFT = 0.03D;
    private static final double SPOUT_IN_POOL = 0.2D;
    private static final double SINKING = 0.006D;
    private static final double TO_STREAM = 0.05D;
    private static final double TO_STREAM_SPEED = 0.15D;
    private static final double STREAM_SLACK = 0.5D;
    private static final double EDGE = 0.3D;
    private static final double EDGE_PUSH = 0.06D;
    private static final double NEAR_EDGE = 0.9D;
    private static final double EDGE_SPEED = 0.08D;
    private static final double STEER_DOWN = 0.085D;
    private static final double DIVING = -0.5D;
    private static final int UNDER_SURFACE = 3;
    private static final double NEAR_TOP = 1.2D;
    private static final double FEET_ABOVE = 0.4D;
    private static final double MARGIN = 2.0D;
    private static volatile Owner[] owners = NONE;

    private KrakenWaters() {
    }

    static void add(KrakenEntity kraken) {
        replace(kraken, new Owner(new WeakReference<>(kraken), kraken.water().bounds().inflate(MARGIN)));
    }

    static void remove(KrakenEntity kraken) {
        replace(kraken, null);
    }

    private static synchronized void replace(KrakenEntity kraken, @Nullable Owner owner) {
        List<Owner> kept = new ArrayList<>(owners.length + 1);
        for (Owner old : owners) {
            KrakenEntity other = old.kraken().get();
            if (other != null && other != kraken && !other.isRemoved()) {
                kept.add(old);
            }
        }
        if (owner != null) {
            kept.add(owner);
        }
        owners = kept.isEmpty() ? NONE : kept.toArray(NONE);
    }

    @Nullable
    public static Immersion immerse(Entity entity) {
        Owner[] all = owners;
        if (all.length == 0 || entity instanceof KrakenEntity || entity.isSpectator() || entity instanceof Player player && player.getAbilities().flying) {
            return null;
        }
        AABB body = entity.getBoundingBox();
        Immersion immersion = null;
        for (Owner owner : all) {
            KrakenEntity kraken = owner.kraken().get();
            if (kraken == null || kraken.isRemoved() || kraken.level() != entity.level() || !owner.bounds().intersects(body)) {
                continue;
            }
            long now = BossClock.now(entity.level());
            KrakenWater water = kraken.water();
            KrakenWater.Whirl whirl = water.whirl();
            if (whirl != null && entity.isInWater()) {
                Vec3 push = whirl.current(entity.getX(), entity.getZ(), now).scale(WHIRL_PUSH);
                if (entity instanceof Player) {
                    push = push.add(water.towardSpout(entity.position(), now).scale(SPOUT_PULL));
                }
                if (push.length() > GENTLEST) {
                    push = push.normalize().scale(GENTLEST);
                }
                entity.setDeltaMovement(entity.getDeltaMovement().add(push));
            }
            double feetY = entity.getY() + FEET_ABOVE;
            if (!water.swimmable(entity.getX(), feetY, entity.getZ(), now)) {
                if (entity instanceof Player player && !diving(player) && !jumping(player) && overPool(player, water, feetY, now)) {
                    player.setDeltaMovement(keptIn(player, water, feetY, player.getDeltaMovement(), now));
                }
                continue;
            }
            double depth = water.depthBelowSurface(entity.getX(), feetY, entity.getZ(), now);
            boolean eye = water.swimmable(entity.getX(), entity.getEyeY(), entity.getZ(), now);
            immersion = immersion == null ? new Immersion(depth, eye) : new Immersion(Math.max(immersion.depth(), depth), immersion.eye() || eye);
            Vec3 flow = water.flow(entity.position(), now);
            if (flow.lengthSqr() > 1.0E-6D) {
                Vec3 motion = entity.getDeltaMovement();
                boolean resisting = entity instanceof Player player && diving(player);
                double lift = flow.y > 0.0D && motion.y < SPOUT_TOP_SPEED && !resisting ? SPOUT_LIFT : 0.0D;
                entity.setDeltaMovement(motion.add(flow.x * HOLD, lift, flow.z * HOLD));
            }
            if (entity instanceof Player player) {
                helpSwim(player, water, feetY, now);
            }
        }
        return immersion;
    }

    // vanilla swimming needs real water blocks
    private static void helpSwim(Player player, KrakenWater water, double feetY, long now) {
        Vec3 ahead = player.getLookAngle();
        double look = ahead.y;
        double rising = player.getDeltaMovement().y;
        boolean diving = diving(player);
        double wanted = diving ? 0.0D : rise(player, look) * roomAbove(player, water, feetY, now);
        double lift = wanted > rising ? Math.min(RISE_PULL, wanted - rising) : 0.0D;
        if (!diving && rising < SPOUT_IN_POOL && water.depthInPool(player.getX(), feetY, player.getZ(), now) > NEAR_TOP
                && water.overSpout(player.getX(), player.getZ(), now)) {
            lift = Math.max(lift, POOL_LIFT);
        }
        if (!diving && rising + lift <= 0.0D && !water.swimmable(player.getX(), feetY - 1.0D, player.getZ(), now)) {
            lift += SINKING - rising;
            if (player.isSwimming() && look < 0.0D) {
                lift -= look * STEER_DOWN;
            }
        }
        double deep = water.depthOffSpout(player.getX(), feetY, player.getZ(), now);
        double help = player.isSwimming() && deep > 0.0D ? SWIM_HELP : 0.0D;
        Vec3 motion = player.getDeltaMovement().add(ahead.x * help, lift, ahead.z * help);
        if (!diving && deep > 0.0D) {
            Vec3 inside = keptIn(player, water, feetY, motion, now);
            boolean stopped = inside.x != motion.x || inside.z != motion.z;
            boolean below = !water.pools().isEmpty() && feetY < water.pools().get(0).center.y - STREAM_SLACK;
            motion = stopped && below && motion.y < TO_STREAM_SPEED ? inside.add(0.0D, TO_STREAM, 0.0D) : inside;
        }
        player.setDeltaMovement(motion);
    }

    private static double rise(Player player, double look) {
        double up = jumping(player) ? JUMP_RISE : 0.0D;
        return look > 0.0D && player.zza > 0.0F ? Math.max(up, look * (player.isSwimming() ? SWIM_RISE : PADDLE_RISE)) : up;
    }

    private static double roomAbove(Player player, KrakenWater water, double feetY, long now) {
        int steps = 0;
        while (steps < 3 && water.swimmable(player.getX(), feetY + (steps + 1) * ROOM_ABOVE / 3.0D, player.getZ(), now)) {
            steps++;
        }
        return steps / 3.0D;
    }

    private static boolean jumping(Player player) {
        return ((LivingEntityJumpingAccessor) player).antarchy$isJumping();
    }

    private static boolean overPool(Player player, KrakenWater water, double feetY, long now) {
        for (int down = 1; down <= UNDER_SURFACE; down++) {
            if (water.depthOffSpout(player.getX(), feetY - down, player.getZ(), now) > 0.0D) {
                return true;
            }
        }
        return false;
    }

    private static Vec3 keptIn(Player player, KrakenWater water, double feetY, Vec3 motion, long now) {
        return new Vec3(held(player, water, feetY, motion.x, true, now), motion.y, held(player, water, feetY, motion.z, false, now));
    }

    private static double held(Player player, KrakenWater water, double feetY, double speed, boolean alongX, long now) {
        if (Math.abs(speed) < 1.0E-4D) {
            return speed;
        }
        double way = Math.signum(speed);
        if (leaves(player, water, feetY, way * EDGE + speed, alongX, now)) {
            return -way * EDGE_PUSH;
        }
        return leaves(player, water, feetY, way * NEAR_EDGE + speed, alongX, now) ? Math.min(Math.abs(speed), EDGE_SPEED) * way : speed;
    }

    private static boolean leaves(Player player, KrakenWater water, double feetY, double step, boolean alongX, long now) {
        double x = player.getX() + (alongX ? step : 0.0D);
        double z = player.getZ() + (alongX ? 0.0D : step);
        int below = roomAbove(player, water, feetY, now) < 1.0D ? UNDER_SURFACE : 0;
        for (int down = 0; down <= below; down++) {
            if (water.swimmable(x, feetY - down, z, now)) {
                return false;
            }
        }
        return true;
    }

    private static boolean diving(Player player) {
        return player.isShiftKeyDown() || player.isSwimming() && player.getLookAngle().y < DIVING;
    }

    // for sprint swimming
    public static boolean coversEyes(Player player) {
        Owner[] all = owners;
        if (all.length == 0 || player.isSpectator() || player.getAbilities().flying) {
            return false;
        }
        for (Owner owner : all) {
            KrakenEntity kraken = owner.kraken().get();
            if (kraken != null && !kraken.isRemoved() && kraken.level() == player.level()
                    && kraken.water().swimmable(player.getX(), player.getEyeY(), player.getZ(), BossClock.now(player.level()))) {
                return true;
            }
        }
        return false;
    }

    public static boolean holds(Entity entity) {
        Owner[] all = owners;
        if (all.length == 0) {
            return false;
        }
        AABB around = entity.getBoundingBox().inflate(1.0D);
        for (Owner owner : all) {
            KrakenEntity kraken = owner.kraken().get();
            if (kraken == null || kraken.isRemoved() || kraken.level() != entity.level() || !owner.bounds().intersects(around)) {
                continue;
            }
            long now = BossClock.now(entity.level());
            KrakenWater water = kraken.water();
            if (water.swimmable(entity.getX(), entity.getY() + FEET_ABOVE, entity.getZ(), now)
                    || water.swimmable(entity.getX(), entity.getY() - 1.0D, entity.getZ(), now)) {
                return true;
            }
        }
        return false;
    }

    public record Immersion(double depth, boolean eye) {
    }

    private record Owner(WeakReference<KrakenEntity> kraken, AABB bounds) {
    }
}
