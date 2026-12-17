package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.anthology.boss.BossClock;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class KrakenWaters {
    private static final Owner[] NONE = new Owner[0];
    private static final double STREAM_PUSH = 0.045D;
    private static final double SPOUT_LIFT = 0.09D;
    private static final double SPOUT_TOP_SPEED = 0.55D;
    private static final double WHIRL_PUSH = 0.01D;
    private static final double SPOUT_PULL = 0.12D;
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
                entity.setDeltaMovement(entity.getDeltaMovement().add(push));
            }
            double feetY = entity.getY() + FEET_ABOVE;
            if (!water.swimmable(entity.getX(), feetY, entity.getZ(), now)) {
                continue;
            }
            double depth = water.depthBelowSurface(entity.getX(), feetY, entity.getZ(), now);
            boolean eye = water.swimmable(entity.getX(), entity.getEyeY(), entity.getZ(), now);
            immersion = immersion == null ? new Immersion(depth, eye) : new Immersion(Math.max(immersion.depth(), depth), immersion.eye() || eye);
            Vec3 flow = water.flow(entity.position(), entity.getDeltaMovement(), now);
            if (flow.lengthSqr() > 1.0E-6D) {
                Vec3 motion = entity.getDeltaMovement();
                double lift = flow.y > 0.0D && motion.y < SPOUT_TOP_SPEED ? SPOUT_LIFT : 0.0D;
                entity.setDeltaMovement(motion.add(flow.x * STREAM_PUSH, lift, flow.z * STREAM_PUSH));
            }
        }
        return immersion;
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
