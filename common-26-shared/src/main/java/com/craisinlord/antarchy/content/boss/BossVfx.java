package com.craisinlord.antarchy.content.boss;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.client.vfx.VfxOptions;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class BossVfx {
    public static final String GROUND_IMPACT = "ground_impact";
    public static final String DUST = "dust_only";
    public static final String DUST_SMALL = "dust_small";
    public static final String WATER_EXPLOSION = "water_explosion";
    public static final String WATER_EXPLOSION_AIR = "water_explosion_air";
    public static final String WATER_EXPLOSION_LIGHT = "water_explosion_light";
    public static final String WATER_EXPLOSION_LIGHT_AIR = "water_explosion_light_air";
    public static final String LASH_TRAIL = "lash_trail";
    public static final String RAIN = "rain";
    public static final String GEYSER_FOAM = "geyser_foam";
    public static final String CANNON_JET = "cannon_jet";
    public static final String CANNON_IMPACT = "cannon_impact";
    public static final String CANNON_SPLASH = "cannon_splash";
    public static final String GEYSER = "geyser";
    public static final String GEYSER_CHEAP = "geyser_cheap";
    public static final String MEDIUM_WAVE = "medium_wave";
    public static final String MASSIVE_WAVE = "massive_wave";
    public static final String SHELL_SPIN = "shell_spin";
    public static final String RICOCHET_TRAIL = "ricochet_trail";
    public static final String STUN = "stun_loop";

    public static final String QUEEN_STOMP_DUST = "queen_stomp_dust";
    public static final String QUEEN_DUST = "queen_dust";
    public static final String QUEEN_STEP = "queen_step";
    public static final String QUEEN_BURST = "queen_burst";
    public static final String QUEEN_ROAR = "queen_roar";
    public static final String QUEEN_CHARGE_GRAVITY = "queen_charge_gravity";
    public static final String QUEEN_CHARGE_SPACE = "queen_charge_space";
    public static final String QUEEN_CHARGE_TIME = "queen_charge_time";

    public static final String EMPEROR_VENOM_SPLASH = "emperor_venom_splash";
    public static final String EMPEROR_VENOM_SPATTER = "emperor_venom_spatter";
    public static final String EMPEROR_SHELL_SHATTER = "emperor_shell_shatter";
    public static final String EMPEROR_SHELL_SHARD = "emperor_shell_shard";
    public static final String EMPEROR_DIG = "emperor_dig";
    public static final String KING_BOLT = "king_bolt";
    public static final String KING_BOLT_ALT = "king_bolt_alt";
    public static final String KING_CRACKLE = "king_crackle";
    public static final String KING_JUDGMENT = "king_judgment";
    public static final String KING_ROAR = "king_roar";
    public static final String KING_GUST = "king_gust";
    public static final String KING_CLOUDBURST = "king_cloudburst";
    public static final String KING_LAST_LIGHT = "king_last_light";
    public static final String KING_CHARGE = "king_charge_";
    public static final String KING_BURST = "king_burst_";
    public static final String GUARDIAN_KNEEL = "guardian_kneel";

    private static final String EMPEROR_VENOM_POOL = "emperor/venom_pool";
    private static final String GLIMMER = "_glimmer";
    private static final String QUEEN_EMBER = "queen_ember";

    private static final double VIEW_DISTANCE_SQR = 128.0D * 128.0D;
    private static final float STUN_FADE = 0.25F;
    private static final Set<Entity> STARRED = Collections.newSetFromMap(new WeakHashMap<>());

    private BossVfx() {
    }

    public static void play(Entity boss, String timeline, Vec3 at, float scale) {
        play(boss.level(), timeline, at, boss.getYRot() * (float) (Math.PI / 180.0D), 0.0F, scale);
    }

    public static void play(Level level, String timeline, Vec3 at, float scale) {
        play(level, timeline, at, 0.0F, 0.0F, scale);
    }

    public static void play(Level level, String timeline, Vec3 at, float scale, boolean upsideDown) {
        play(level, timeline, at, 0.0F, upsideDown ? (float) Math.PI : 0.0F, scale);
    }

    public static void face(Level level, String timeline, Vec3 at, double yaw, float scale) {
        play(level, timeline, at, (float) yaw, 0.0F, scale);
    }

    public static void face(Level level, String timeline, Vec3 at, Vec3 way, float scale) {
        play(level, timeline, at, (float) Math.atan2(way.x, way.z), (float) Math.asin(Math.max(-1.0D, Math.min(1.0D, way.y))), scale);
    }

    public static String look(Entity boss, String effect) {
        return GlimmerEchoes.isGlimmerEcho(boss) ? effect + GLIMMER : effect;
    }

    public static void venomPool(Entity boss, Vec3 at, double radius, double seconds, int key) {
        boss.level().addParticle(new VfxOptions(AntarchyObjects.VFX.get(), look(boss, EMPEROR_VENOM_POOL), 0.0F, 0.0F, (float) radius, false, key,
                VfxOptions.SPAWN, (float) seconds), true, false, at.x, at.y, at.z, 0.0D, 0.0D, 0.0D);
    }

    public static void fade(Level level, Vec3 at, int key, double seconds) {
        level.addParticle(new VfxOptions(AntarchyObjects.VFX.get(), "", 0.0F, 0.0F, 1.0F, false, key, VfxOptions.FADE, (float) seconds),
                true, false, at.x, at.y, at.z, 0.0D, 0.0D, 0.0D);
    }

    public static void queenEmber(Level level, Vec3 at, float scale) {
        level.addParticle(new VfxOptions(AntarchyObjects.VFX.get(), QUEEN_EMBER, 0.0F, 0.0F, scale, false, 0, VfxOptions.SPAWN),
                true, false, at.x, at.y, at.z, 0.0D, 0.0D, 0.0D);
    }

    public static void aim(Entity boss, String timeline, Vec3 at, Vec3 direction, float scale) {
        Vec3 d = direction.normalize();
        double pitch = Math.acos(Math.max(-1.0D, Math.min(1.0D, -d.y)));
        double yaw = Math.atan2(-d.x, -d.z) - Math.PI;
        play(boss.level(), timeline, at, (float) yaw, (float) pitch, scale);
    }

    private static void play(Level world, String timeline, Vec3 at, float yaw, float pitch, float scale) {
        if (world instanceof ServerLevel level) {
            VfxOptions options = new VfxOptions(AntarchyObjects.VFX.get(), "#" + timeline, yaw, pitch, scale, false, 0, VfxOptions.SPAWN);
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(at) < VIEW_DISTANCE_SQR) {
                    level.sendParticles(player, options, true, false, at.x, at.y, at.z, 0, 0.0D, 0.0D, 0.0D, 0.0D);
                }
            }
        }
    }

    public static void stunStars(Entity boss, boolean stunned) {
        stunStars(boss, stunned, new Vec3(boss.getX(), boss.getBoundingBox().maxY + 0.5D, boss.getZ()));
    }

    public static void stunStars(Entity boss, boolean stunned, Vec3 head) {
        Level level = boss.level();
        if (!level.isClientSide()) {
            return;
        }
        int key = -1 - boss.getId();
        if (stunned && boss.isAlive()) {
            if (STARRED.add(boss)) {
                float scale = (float) Math.max(0.8D, Math.min(2.5D, boss.getBbWidth() * 0.35D));
                level.addParticle(new VfxOptions(AntarchyObjects.VFX.get(), "#" + STUN, 0.0F, 0.0F, scale, false, key, VfxOptions.SPAWN),
                        true, false, head.x, head.y, head.z, 0.0D, 0.0D, 0.0D);
            }
            level.addParticle(new VfxOptions(AntarchyObjects.VFX.get(), "", 0.0F, 0.0F, 1.0F, false, key, VfxOptions.MOVE),
                    true, false, head.x, head.y, head.z, 0.0D, 0.0D, 0.0D);
        } else if (STARRED.remove(boss)) {
            level.addParticle(new VfxOptions(AntarchyObjects.VFX.get(), "", 0.0F, 0.0F, 1.0F, false, key, VfxOptions.FADE, STUN_FADE),
                    true, false, head.x, head.y, head.z, 0.0D, 0.0D, 0.0D);
        }
    }
}
