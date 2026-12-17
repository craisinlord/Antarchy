package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.boss.BossGeometry;
import com.craisinlord.antarchy.content.client.vfx.VfxOptions;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class BrutalflyVfx {
    static final String CHARGE = "poison_charge";
    static final String TRAIL = "poison_trail";
    static final String[] LAND = {"poison_impact_cloud", "poison_impact_ring", "poison_impact_drops", "poison_film", "poison_haze", "poison_spores"};
    static final String[] STICKY_LAND = {"poison_impact_cloud", "poison_impact_ring", "poison_film", "poison_haze", "poison_spores",
            "sticky_film", "sticky_glob", "sticky_lobe"};
    static final String[] PUDDLE = {"poison_film", "poison_haze"};
    static final String SHOCKWAVE = "brutalfly_screech_shockwave";
    static final String SCREECH_WIND = "brutalfly_screech_wind";
    static final String DUST = "dust";
    static final String POLLEN = "pollen";
    static final String SILK_LAUNCH = "silk_launch";
    static final String SILK_TRAIL = "silk_trail";
    static final String SILK_IMPACT = "silk_impact";
    public static final String SILK_FIBERS = "silk_fibers";
    static final String SILK_LINE = "silk_line";
    static final String[] TORNADO = {"tornado_ground_wind", "tornado_base", "tornado_core", "tornado_wind", "tornado_cloud",
            "tornado_outer_wind", "tornado_outer_cloud", "tornado_crown", "tornado_peak"};
    static final double[] TORNADO_DELAYS = {0.0D, 0.05D, 0.2D, 0.25D, 0.35D, 0.5D, 0.55D, 0.8D, 1.0D};
    private static final double VIEW_DISTANCE = 96.0D;
    private static final AtomicInteger KEYS = new AtomicInteger();

    private BrutalflyVfx() {
    }

    public static void play(ServerLevel level, String effect, Vec3 at, double angle) {
        play(level, effect, at, angle, false);
    }

    static void play(ServerLevel level, String effect, Vec3 at, double angle, boolean sticky) {
        send(level, new VfxOptions(AntarchyObjects.VFX.get(), effect, (float) angle, 0.0F, 1.0F, sticky, 0, VfxOptions.SPAWN), at);
    }

    static void aim(ServerLevel level, String effect, Vec3 from, Vec3 to) {
        point(level, effect, from, to, 0.0F);
    }

    static void line(ServerLevel level, String effect, Vec3 from, Vec3 to) {
        point(level, effect, from, to, (float) from.distanceTo(to));
    }

    private static void point(ServerLevel level, String effect, Vec3 from, Vec3 to, float reach) {
        Vec3 path = to.subtract(from);
        double pitch = Math.atan2(path.y, path.horizontalDistance());
        send(level, new VfxOptions(AntarchyObjects.VFX.get(), effect, (float) BossGeometry.angleTo(from, to), (float) pitch, 1.0F, false, 0,
                VfxOptions.SPAWN, reach), from);
    }

    static int key() {
        return KEYS.incrementAndGet();
    }

    static void keyed(ServerLevel level, String effect, Vec3 at, double angle, int key) {
        send(level, new VfxOptions(AntarchyObjects.VFX.get(), effect, (float) angle, 0.0F, 1.0F, false, key, VfxOptions.SPAWN), at);
    }

    static void move(ServerLevel level, int key, Vec3 at) {
        send(level, new VfxOptions(AntarchyObjects.VFX.get(), "", 0.0F, 0.0F, 1.0F, false, key, VfxOptions.MOVE), at);
    }

    static void stop(ServerLevel level, int key, Vec3 at) {
        VfxOptions stop = new VfxOptions(AntarchyObjects.VFX.get(), "", 0.0F, 0.0F, 1.0F, false, key, VfxOptions.STOP);
        for (ServerPlayer player : level.players()) {
            level.sendParticles(player, stop, true, false, at.x, at.y, at.z, 0, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private static void send(ServerLevel level, VfxOptions options, Vec3 at) {
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(at) < VIEW_DISTANCE * VIEW_DISTANCE) {
                level.sendParticles(player, options, true, false, at.x, at.y, at.z, 0, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
    }
}
