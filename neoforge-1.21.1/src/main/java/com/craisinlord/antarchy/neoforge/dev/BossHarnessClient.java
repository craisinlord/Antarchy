package com.craisinlord.antarchy.neoforge.dev;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.effect.KneelFlag;
import com.craisinlord.antarchy.content.effect.RoyalEffectHooks;
import com.craisinlord.antarchy.content.entity.brutalfly.BrutalflyEntity;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.Writer;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import software.bernie.geckolib.animation.AnimationController;

final class BossHarnessClient {
    private static final int SHOT_EVERY = 30;
    private static final double FRAME_JUMP = 1.5D;
    private static final int GIVE_UP_TICKS = 20 * 60 * 8;

    private static final List<Map<String, Object>> CLIENT_JUMPS = new ArrayList<>();
    private static final List<Map<String, Object>> FRAME_JUMPS = new ArrayList<>();
    private static final List<Map<String, Object>> ANIMATIONS = new ArrayList<>();
    private static final List<Map<String, Object>> RING = new ArrayList<>();
    private static final Map<Long, double[]> CLIENT_POS = new TreeMap<>();
    private static Writer clientLog;
    private static boolean creating;
    private static boolean shoot;
    private static boolean reported;
    private static int shots;
    private static long ticks;
    private static double[] lastTick;
    private static Vec3 lastFrame;
    private static String lastAnimation = "";
    private static boolean lastRing;
    private static int frames;
    private static int waited;

    private BossHarnessClient() {
    }

    static void init() {
        try {
            clientLog = Files.newBufferedWriter(BossHarness.out.resolve("client.jsonl"), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        NeoForge.EVENT_BUS.addListener(BossHarnessClient::onTick);
        NeoForge.EVENT_BUS.addListener(BossHarnessClient::onFrame);
    }

    private static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        mc.options.pauseOnLostFocus = false;
        mc.options.onboardAccessibility = false;
        if (++waited > GIVE_UP_TICKS && !BossHarness.done) {
            BossHarness.NOTES.add("Gave up: the run did not finish within " + GIVE_UP_TICKS / 20 + " seconds (stuck on " + mc.screen + ")");
            BossHarness.done = true;
        }
        if (BossHarness.done && mc.level == null) {
            report(mc);
            return;
        }
        if (mc.level == null) {
            if (!creating && mc.getOverlay() == null && mc.screen != null) {
                creating = true;
                createWorld(mc);
            }
            return;
        }
        if (BossHarness.done) {
            report(mc);
            return;
        }
        if (VfxScene.on()) {
            if (BossHarness.startTime >= 0 && mc.player != null) {
                ticks++;
                if (ticks == 1) {
                    checkSprites(mc);
                }
                VfxScene.client(mc, mc.level.getGameTime() - BossHarness.startTime, ticks == 1);
            }
            return;
        }
        if (BossHarness.otherId >= 0 && mc.player != null
                && mc.level.getEntity(BossHarness.otherId) instanceof LivingEntity other) {
            ticks++;
            lookAt(mc.player, other);
            ring(other, mc.level.getGameTime() - BossHarness.startTime);
            if (ticks % SHOT_EVERY == 0) {
                shoot = true;
            }
            return;
        }
        Entity found = mc.level.getEntity(BossHarness.bossId);
        if (!(found instanceof BrutalflyEntity boss) || mc.player == null || BossHarness.startTime < 0) {
            return;
        }
        if (ticks == 0) {
            checkSprites(mc);
        }
        ticks++;
        long t = mc.level.getGameTime() - BossHarness.startTime;
        lookAt(mc.player, boss);
        double[] now = {boss.getX(), boss.getY(), boss.getZ()};
        CLIENT_POS.put(mc.level.getGameTime(), now);
        if (lastTick != null) {
            double moved = Math.sqrt(BossHarness.sq(now[0] - lastTick[0]) + BossHarness.sq(now[1] - lastTick[1]) + BossHarness.sq(now[2] - lastTick[2]));
            if (moved > BossHarness.TICK_JUMP && CLIENT_JUMPS.size() < 200) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("tick", t);
                row.put("moved", BossHarness.round(moved));
                row.put("from", BossHarness.rounded(lastTick));
                row.put("to", BossHarness.rounded(now));
                row.put("action", boss.action().name());
                row.put("path", BossHarness.read(boss, "path") != null);
                CLIENT_JUMPS.add(row);
            }
        }
        lastTick = now;
        String animation = animations(boss);
        if (!animation.equals(lastAnimation)) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("tick", t);
            row.put("action", boss.action().name());
            row.put("overlay", boss.overlay().name());
            row.put("playing", animation);
            ANIMATIONS.add(row);
            lastAnimation = animation;
        }
        ring(boss, t);
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("t", t);
        row.put("pos", BossHarness.rounded(now));
        row.put("action", boss.action().name());
        row.put("playing", animation);
        BossHarness.write(clientLog, row);
        if (ticks % SHOT_EVERY == 0) {
            shoot = true;
        }
    }

    private static void onFrame(RenderFrameEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || BossHarness.done) {
            return;
        }
        Entity found = mc.level.getEntity(BossHarness.bossId);
        if (found instanceof BrutalflyEntity boss) {
            frames++;
            Vec3 at = boss.getPosition(event.getPartialTick().getGameTimeDeltaPartialTick(true));
            if (lastFrame != null && at.distanceTo(lastFrame) > FRAME_JUMP && FRAME_JUMPS.size() < 200) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("tick", mc.level.getGameTime() - BossHarness.startTime);
                row.put("moved", BossHarness.round(at.distanceTo(lastFrame)));
                row.put("action", boss.action().name());
                row.put("path", BossHarness.read(boss, "path") != null);
                FRAME_JUMPS.add(row);
            }
            lastFrame = at;
        }
        if (shoot) {
            shoot = false;
            long t = mc.level.getGameTime() - BossHarness.startTime;
            NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());
            Path file = BossHarness.out.resolve("shots").resolve(String.format("t%05d.png", t));
            shots++;
            Util.ioPool().execute(() -> {
                try (image) {
                    image.writeToFile(file);
                } catch (IOException e) {
                    BossHarness.LOG.warn("Screenshot failed", e);
                }
            });
        }
    }

    private static void ring(LivingEntity entity, long t) {
        boolean kneeling = entity instanceof KneelFlag access && access.antarchy$isKneeling();
        boolean commanded = RoyalEffectHooks.commandedHolder() != null && entity.hasEffect(RoyalEffectHooks.commandedHolder());
        if ((kneeling || commanded) != lastRing) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("tick", t);
            row.put("side", "client");
            row.put("entity", entity.getType().toShortString());
            row.put("kneeling", kneeling);
            row.put("commanded", commanded);
            RING.add(row);
            lastRing = kneeling || commanded;
        }
    }

    static void checkSprites(Minecraft mc) {
        TextureAtlas atlas = (TextureAtlas)
                mc.getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES);
        ResourceLocation missing = MissingTextureAtlasSprite.getLocation();
        try (var reader = mc.getResourceManager().openAsReader(Antarchy.id("particles/vfx.json"))) {
            var list = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("textures");
            for (var element : list) {
                var id = ResourceLocation.parse(element.getAsString());
                var sprite = atlas.getSprite(id);
                boolean file = mc.getResourceManager().getResource(id.withPath(p -> "textures/particle/" + p + ".png")).isPresent();
                if (sprite.contents().name().equals(missing)) {
                    BossHarness.NOTES.add("Sprite not in the particle atlas: " + id + (file ? " (the png is in the resources)" : " (no png found)"));
                }
            }
        } catch (Exception e) {
            BossHarness.NOTES.add("Sprite check failed: " + e);
        }
        try {
            Field byName = TextureAtlas.class.getDeclaredField("texturesByName");
            byName.setAccessible(true);
            Map<?, ?> sprites = (Map<?, ?>) byName.get(atlas);
            BossHarness.NOTES.add("Particle atlas brutalfly sprites: " + sprites.keySet().stream().map(Object::toString)
                    .filter(name -> name.contains("brutalfly/")).sorted().toList());
        } catch (ReflectiveOperationException e) {
            BossHarness.NOTES.add("Could not read the atlas sprite list: " + e);
        }
        var png = Antarchy.id("textures/particle/brutalfly/screech_shockwave.png");
        try (var in = mc.getResourceManager().open(png); NativeImage image = NativeImage.read(in)) {
            BossHarness.NOTES.add("screech_shockwave.png decodes as " + image.getWidth() + "x" + image.getHeight());
        } catch (Exception e) {
            BossHarness.NOTES.add("screech_shockwave.png does not decode: " + e);
        }
        BossHarness.NOTES.add("Max texture size " + RenderSystem.maxSupportedTextureSize());
    }

    private static String animations(BrutalflyEntity boss) {
        List<String> names = new ArrayList<>();
        var manager = boss.getAnimatableInstanceCache().getManagerForId(boss.getId());
        for (AnimationController<?> controller : manager.getAnimationControllers().values()) {
            var current = controller.getCurrentAnimation();
            String state = controller.getAnimationState().name().toLowerCase(Locale.ROOT);
            names.add(controller.getName() + "=" + (current == null ? "none" : current.animation().name()) + " (" + state + ")");
        }
        return String.join(", ", names);
    }

    static void shootNow() {
        shoot = true;
    }

    private static void lookAt(LocalPlayer player, LivingEntity boss) {
        lookAt(player, boss.getBoundingBox().getCenter());
    }

    static void lookAt(LocalPlayer player, Vec3 target) {
        Vec3 eye = player.getEyePosition();
        Vec3 to = target.subtract(eye);
        float yaw = (float) (Math.toDegrees(Math.atan2(to.z, to.x)) - 90.0D);
        float pitch = (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance()));
        player.setYRot(yaw);
        player.setXRot(pitch);
        player.setYHeadRot(yaw);
        player.yRotO = yaw;
        player.xRotO = pitch;
    }

    private static void createWorld(Minecraft mc) {
        GameRules rules = new GameRules();
        LevelSettings settings = new LevelSettings("Boss Harness " + System.currentTimeMillis(), GameType.SURVIVAL, false,
                Difficulty.NORMAL, true, rules, WorldDataConfiguration.DEFAULT);
        WorldOptions options = new WorldOptions(1234L, false, false);
        BossHarness.LOG.warn("Boss harness creating a flat test world");
        mc.createWorldOpenFlows().createFreshLevel(settings.levelName(), settings, options,
                access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                mc.screen);
    }

    private static void report(Minecraft mc) {
        if (reported) {
            return;
        }
        reported = true;
        try {
            clientLog.close();
        } catch (IOException ignored) {
        }
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("notes", BossHarness.NOTES);
        report.put("clientTicks", ticks);
        report.put("framesWithBoss", frames);
        report.put("screenshots", shots);
        List<Map<String, Object>> drift = new ArrayList<>();
        double worst = 0.0D;
        for (Map.Entry<Long, double[]> entry : CLIENT_POS.entrySet()) {
            double[] server = BossHarness.SERVER_POS.get(entry.getKey());
            if (server == null) {
                continue;
            }
            double[] client = entry.getValue();
            double apart = Math.sqrt(BossHarness.sq(server[0] - client[0]) + BossHarness.sq(server[1] - client[1]) + BossHarness.sq(server[2] - client[2]));
            worst = Math.max(worst, apart);
            if (apart > 2.0D && drift.size() < 100) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("tick", entry.getKey() - BossHarness.startTime);
                row.put("apart", BossHarness.round(apart));
                row.put("server", BossHarness.rounded(server));
                row.put("client", BossHarness.rounded(client));
                drift.add(row);
            }
        }
        report.put("worstClientServerGap", BossHarness.round(worst));
        report.put("serverTickJumps", BossHarness.SERVER_JUMPS);
        report.put("clientTickJumps", CLIENT_JUMPS);
        report.put("frameJumps", FRAME_JUMPS);
        report.put("clientServerGaps", drift);
        List<Map<String, Object>> ring = new ArrayList<>(BossHarness.RING);
        ring.addAll(RING);
        report.put("royalRing", ring);
        report.put("floatingMarks", BossHarness.FLOATING_MARKS);
        List<Map<String, Object>> warnings = new ArrayList<>();
        BossHarness.WARNINGS.values().stream().sorted(Comparator.comparingInt(w -> -w.count.get())).forEach(w -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("count", w.count.get());
            row.put("level", w.level);
            row.put("logger", w.logger);
            row.put("message", w.message);
            if (w.cause != null) {
                row.put("cause", w.cause);
            }
            warnings.add(row);
        });
        report.put("warnings", warnings);
        synchronized (BossHarness.TIMELINE) {
            report.put("timeline", BossHarness.TIMELINE);
        }
        report.put("animations", ANIMATIONS);
        if (VfxScene.on()) {
            report.put("vfx", VfxScene.report());
        }
        try {
            Files.writeString(BossHarness.out.resolve("report.json"), BossHarness.GSON.toJson(report), StandardCharsets.UTF_8);
        } catch (IOException e) {
            BossHarness.LOG.warn("Could not write the harness report", e);
        }
        BossHarness.LOG.warn("Boss harness finished: {}", BossHarness.out.resolve("report.json"));
        mc.stop();
    }
}
