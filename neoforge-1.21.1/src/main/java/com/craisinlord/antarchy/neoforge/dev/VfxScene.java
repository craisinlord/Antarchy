package com.craisinlord.antarchy.neoforge.dev;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.boss.BossVfx;
import com.craisinlord.antarchy.content.entity.ToreterrorEntity;
import com.craisinlord.antarchy.content.entity.toreterror.ToreterrorAction;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

final class VfxScene {
    static final String NAME = "vfx";
    private static final int GAP = 90;
    private static final String[] SHOWCASE = {BossVfx.GROUND_IMPACT, BossVfx.DUST, BossVfx.WATER_EXPLOSION, BossVfx.WATER_EXPLOSION_AIR,
            BossVfx.CANNON_JET, BossVfx.CANNON_IMPACT, BossVfx.GEYSER, BossVfx.GEYSER_CHEAP, BossVfx.MEDIUM_WAVE, BossVfx.MASSIVE_WAVE,
            BossVfx.SHELL_SPIN, BossVfx.RICOCHET_TRAIL};
    private static final int BOSS_AT = 40 + SHOWCASE.length * GAP;
    private static final String[] ATTACKS = {"GeyserAttack", "SweepAttack", "CannonAttack", "MortarAttack", "SkyfallAttack",
            "RicochetAttack", "PivotSpinAttack", "JamAttack", "TripleSkyfallAttack"};
    private static final String PACKAGE = "com.craisinlord.antarchy.content.entity.toreterror.";
    private static final int ATTACK_GAP = 30;
    private static final int GIVE_UP = BOSS_AT + 20 * 60 * 5;

    static volatile String label = "setup";
    static final Map<String, int[]> PEAKS = new LinkedHashMap<>();
    private static Vec3 spot = Vec3.ZERO;
    private static int next;
    private static Object forced;
    private static long idleSince = -1;
    private static long finishedAt = -1;

    private VfxScene() {
    }

    static boolean on() {
        return NAME.equals(System.getProperty(BossHarness.PROPERTY)) || AntzillaScene.on() || QueenScene.on() || QueenHeadScene.on() || QueenAfterScene.on() || KrakenScene.on() || BugScene.on() || PackScene.on() || JerryScene.on() || RollyScene.on();
    }

    static void setUp(ServerLevel level, ServerPlayer player) {
        if (RollyScene.on()) {
            RollyScene.setUp(level, player);
            return;
        }
        if (JerryScene.on()) {
            JerryScene.setUp(level, player);
            return;
        }
        if (PackScene.on()) {
            PackScene.setUp(level, player);
            return;
        }
        if (BugScene.on()) {
            BugScene.setUp(level, player);
            return;
        }
        if (KrakenScene.on()) {
            KrakenScene.setUp(level, player);
            return;
        }
        if (QueenAfterScene.on()) {
            QueenAfterScene.setUp(player);
            return;
        }
        if (QueenHeadScene.on()) {
            QueenHeadScene.setUp(player);
            return;
        }
        if (QueenScene.on()) {
            QueenScene.setUp(player);
            return;
        }
        if (AntzillaScene.on()) {
            AntzillaScene.setUp(level, player);
            return;
        }
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
        spot = new Vec3(0.5D, ground, 16.5D);
        player.setGameMode(GameType.SURVIVAL);
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(level, 0.5D, ground + 9.0D, -6.5D, 0.0F, 25.0F);
        BossHarness.NOTES.add("VFX scene: showcase at " + spot + ", Toreterror from tick " + BOSS_AT);
    }

    static boolean server(ServerLevel level, ServerPlayer player, long t) {
        if (RollyScene.on()) {
            return RollyScene.server(level, player, t);
        }
        if (JerryScene.on()) {
            return JerryScene.server(level, player, t);
        }
        if (PackScene.on()) {
            return PackScene.server(level, player, t);
        }
        if (BugScene.on()) {
            return BugScene.server(level, player, t);
        }
        if (KrakenScene.on()) {
            return KrakenScene.server(level, player, t);
        }
        if (QueenAfterScene.on()) {
            return QueenAfterScene.server(level, player, t);
        }
        if (QueenHeadScene.on()) {
            return QueenHeadScene.server(level, player, t);
        }
        if (QueenScene.on()) {
            return QueenScene.server(level, player, t);
        }
        if (AntzillaScene.on()) {
            return AntzillaScene.server(level, player, t);
        }
        player.teleportTo(level, 0.5D, spot.y + 9.0D, -6.5D, player.getYRot(), player.getXRot());
        if (t >= 40 && t < BOSS_AT && (t - 40) % GAP == 0) {
            String name = SHOWCASE[(int) ((t - 40) / GAP)];
            label = "showcase " + name;
            mark(t, label);
            if (name.equals(BossVfx.CANNON_JET)) {
                BossVfx.aim(player, name, spot.add(0.0D, 8.0D, 0.0D), new Vec3(0.0D, -1.0D, 0.0D), 1.0F);
                BossVfx.aim(player, name, spot.add(-6.0D, 2.0D, 0.0D), new Vec3(1.0D, -0.05D, 0.0D), 1.2F);
            } else if (name.equals(BossVfx.GEYSER_CHEAP)) {
                for (int i = -1; i <= 1; i++) {
                    BossVfx.play(level, name, spot.add(i * 4.5D, 0.0D, 0.0D), 1.0F);
                }
            } else {
                BossVfx.play(level, name, spot, 1.0F);
            }
        }
        if (t == BOSS_AT) {
            ToreterrorEntity boss = AntarchyObjects.TORETERROR.get().create(level);
            if (boss == null) {
                BossHarness.NOTES.add("Could not create the Toreterror");
                return true;
            }
            boss.moveTo(spot.x, spot.y, spot.z, 180.0F, 0.0F);
            boss.finalizeSpawn(level, level.getCurrentDifficultyAt(boss.blockPosition()), MobSpawnType.COMMAND, null);
            level.addFreshEntity(boss);
            BossHarness.otherId = boss.getId();
            boss.hurt(level.damageSources().playerAttack(player), 1.0F);
            label = "toreterror waking";
            mark(t, label);
        }
        if (t > BOSS_AT && level.getEntity(BossHarness.otherId) instanceof ToreterrorEntity boss) {
            boss.setHealth(Math.max(boss.getHealth(), boss.getMaxHealth() * 0.5F));
            if (drive(level, player, boss, t)) {
                return true;
            }
        }
        return t > GIVE_UP;
    }

    private static boolean drive(ServerLevel level, ServerPlayer player, ToreterrorEntity boss, long t) {
        Object fight = BossHarness.read(boss, "fight");
        if (fight == null || boss.isAsleep()) {
            return false;
        }
        Object running = BossHarness.read(fight, "attack");
        boolean idle = running == null || running != forced && forced != null;
        if (forced != null && running == forced) {
            idleSince = -1;
            return false;
        }
        if (next >= ATTACKS.length) {
            if (finishedAt < 0) {
                finishedAt = t;
                label = "done";
            }
            return t - finishedAt > 100;
        }
        if (boss.action() != ToreterrorAction.NONE && running == null) {
            return false;
        }
        if (idle && idleSince < 0) {
            idleSince = t;
        }
        if (idleSince >= 0 && t - idleSince >= ATTACK_GAP) {
            String name = ATTACKS[next++];
            try {
                Class<?> fightClass = fight.getClass();
                if (running != null) {
                    Method finish = fightClass.getDeclaredMethod("finish");
                    finish.setAccessible(true);
                    finish.invoke(fight);
                }
                Class<?> type = Class.forName(PACKAGE + name);
                Object attack;
                if (name.equals("PivotSpinAttack")) {
                    Constructor<?> make = type.getDeclaredConstructor(fightClass, LivingEntity.class);
                    make.setAccessible(true);
                    attack = make.newInstance(fight, player);
                } else {
                    Constructor<?> make = type.getDeclaredConstructor(fightClass);
                    make.setAccessible(true);
                    attack = make.newInstance(fight);
                }
                Method start = fightClass.getDeclaredMethod("start", Class.forName(PACKAGE + "ToreterrorAttack"));
                start.setAccessible(true);
                start.invoke(fight, attack);
                forced = attack;
                idleSince = -1;
                label = "toreterror " + name;
                mark(t, label);
            } catch (ReflectiveOperationException e) {
                BossHarness.NOTES.add("Could not start " + name + ": " + e);
            }
        }
        return false;
    }

    static void mark(long t, String what) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("tick", t);
        row.put("event", what);
        synchronized (BossHarness.TIMELINE) {
            BossHarness.TIMELINE.add(row);
        }
    }

    static void client(Minecraft mc, long t, boolean first) {
        if (first) {
            atlasSize(mc);
        }
        if (RollyScene.on()) {
            RollyScene.client(mc, t, first);
            return;
        }
        if (JerryScene.on()) {
            JerryScene.client(mc, t, first);
            return;
        }
        if (PackScene.on()) {
            PackScene.client(mc, t, first);
            return;
        }
        if (BugScene.on()) {
            BugScene.client(mc, t, first);
            return;
        }
        if (KrakenScene.on()) {
            KrakenScene.client(mc, t);
            return;
        }
        if (QueenAfterScene.on()) {
            QueenAfterScene.client(mc, t, first);
            return;
        }
        if (QueenHeadScene.on()) {
            QueenHeadScene.client(mc, t, first);
            return;
        }
        if (QueenScene.on()) {
            QueenScene.client(mc, t, first);
            return;
        }
        if (mc.player != null) {
            Vec3 target = mc.level.getEntity(BossHarness.otherId) instanceof LivingEntity boss ? boss.position() : spot;
            BossHarnessClient.lookAt(mc.player, target.add(0.0D, 1.0D, 0.0D));
            if (AntzillaScene.on()) {
                AntzillaScene.film(mc);
            }
        }
        tally(mc, label);
        if (t % (AntzillaScene.on() ? AntzillaScene.shotEvery() : 15) == 0) {
            BossHarnessClient.shootNow();
        }
    }

    static void tally(Minecraft mc, String label) {
        int[] counts = count(mc.particleEngine);
        int[] peak = PEAKS.computeIfAbsent(label, k -> new int[]{0, 0, Integer.MAX_VALUE});
        peak[2] = Math.min(peak[2], mc.getFps());
        peak[0] = Math.max(peak[0], counts[0]);
        peak[1] = Math.max(peak[1], counts[1]);
    }

    private static int[] count(ParticleEngine engine) {
        int emitters = 0;
        int bits = 0;
        try {
            Field particles = ParticleEngine.class.getDeclaredField("particles");
            particles.setAccessible(true);
            for (Object queue : ((Map<?, ?>) particles.get(engine)).values()) {
                for (Object particle : (Collection<?>) queue) {
                    if (particle.getClass().getSimpleName().equals("VfxEmitter")) {
                        emitters++;
                        Object list = BossHarness.read(particle, "bits");
                        bits += list instanceof List<?> l ? l.size() : 0;
                    }
                }
            }
        } catch (ReflectiveOperationException e) {
            return new int[]{-1, -1};
        }
        return new int[]{emitters, bits};
    }

    private static void atlasSize(Minecraft mc) {
        TextureAtlas atlas = (TextureAtlas) mc.getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES);
        Object width = BossHarness.read(atlas, "width");
        Object height = BossHarness.read(atlas, "height");
        BossHarness.NOTES.add("Particle atlas " + width + "x" + height);
        Object sprites = BossHarness.read(atlas, "texturesByName");
        if (sprites instanceof Map<?, ?> map) {
            BossHarness.NOTES.add("VFX pack sprites in the atlas: " + map.keySet().stream().filter(k -> k.toString().contains(":vfx/")).count());
        }
    }

    static Map<String, Object> report() {
        Map<String, Object> out = new LinkedHashMap<>();
        PEAKS.forEach((what, peak) -> out.put(what, peak[0] + " emitters, " + peak[1] + " particles at most, " + peak[2] + " fps at least"));
        if (QueenScene.on()) {
            out.put("heads", QueenScene.report());
        }
        return out;
    }
}
