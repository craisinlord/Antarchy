package com.craisinlord.antarchy.neoforge.dev;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.effect.KneelFlag;
import com.craisinlord.antarchy.content.effect.RoyalEffectHooks;
import com.craisinlord.antarchy.content.entity.brutalfly.BrutalflyEntity;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.io.Writer;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.Property;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BossHarness {
    public static final String PROPERTY = "antarchy.bossharness";
    static final Logger LOG = LoggerFactory.getLogger("AntarchyBossHarness");
    static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    static final double TICK_JUMP = 2.0D;

    static final int HIT_ONE = 60;
    static final int HIT_TWO = 100;
    static final int HIT_THREE = 140;
    static final int TO_AIR = 1000;
    static final int TO_MOLT = 2400;
    static final int KILL = 3700;
    static final int ANTZILLA = 3900;
    static final int END = 4500;

    static Path out;
    static final Map<String, Warning> WARNINGS = new ConcurrentHashMap<>();
    static final Map<Long, double[]> SERVER_POS = new ConcurrentHashMap<>();
    static final List<Map<String, Object>> SERVER_JUMPS = new ArrayList<>();
    static final List<Map<String, Object>> TIMELINE = new ArrayList<>();
    static final List<Map<String, Object>> RING = new ArrayList<>();
    static final List<String> NOTES = Collections.synchronizedList(new ArrayList<>());
    static final List<Map<String, Object>> FLOATING_MARKS = new ArrayList<>();
    static volatile int bossId = -1;
    static volatile int otherId = -1;
    private static BrutalflyEntity lastBoss;
    private static int treesPlanted;
    private static int wedgedFor;
    private static int longestWedged;
    private static long longestWedgedAt;
    private static int stallFor;
    private static int longestStall;
    private static long longestStallAt;
    private static double[] stallFrom;
    static volatile long startTime = -1;
    static volatile boolean done;

    private static Writer serverLog;
    private static double[] lastServer;
    private static String lastState = "";
    private static boolean lastRing;

    private BossHarness() {
    }

    public static void init() {
        if (!FMLEnvironment.dist.isClient()) {
            LOG.warn("The boss harness needs a client run");
            return;
        }
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        out = FMLPaths.GAMEDIR.get().resolve("harness").resolve(stamp);
        try {
            Files.createDirectories(out.resolve("shots"));
            serverLog = Files.newBufferedWriter(out.resolve("server.jsonl"), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Boss harness cannot write to " + out, e);
        }
        LOG.warn("Boss harness on, writing to {}", out);
        captureLogs();
        NeoForge.EVENT_BUS.addListener(BossHarness::onServerTick);
        BossHarnessClient.init();
    }

    static boolean enabled() {
        return System.getProperty(PROPERTY) != null;
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        if (done || event.getServer().getPlayerList().getPlayers().isEmpty()) {
            return;
        }
        ServerPlayer player = event.getServer().getPlayerList().getPlayers().get(0);
        ServerLevel level = player.serverLevel();
        if (startTime < 0) {
            if (VfxScene.on()) {
                setUp(level, player);
                Entity brutalfly = level.getEntity(bossId);
                if (brutalfly != null) {
                    brutalfly.discard();
                }
                bossId = -1;
                VfxScene.setUp(level, player);
            } else {
                setUp(level, player);
            }
            startTime = level.getGameTime();
            return;
        }
        long t = level.getGameTime() - startTime;
        if (VfxScene.on()) {
            keepPlayerSafe(player);
            if (VfxScene.server(level, player, t)) {
                finish();
            }
            return;
        }
        Entity found = level.getEntity(bossId);
        BrutalflyEntity boss = found instanceof BrutalflyEntity brutalfly ? brutalfly : null;
        keepPlayerSafe(player);
        if (boss != null) {
            script(level, player, boss, t);
            sample(level, boss, t);
        }
        if (t == ANTZILLA) {
            spawnAntzilla(level, player);
        }
        if (t > ANTZILLA && (t - ANTZILLA) % 100 == 50 && level.getEntity(otherId) instanceof LivingEntity other) {
            other.hurt(level.damageSources().playerAttack(player), 1.0F);
        }
        if (t >= END) {
            finish();
        }
    }

    private static void setUp(ServerLevel level, ServerPlayer player) {
        GameRules rules = level.getGameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, level.getServer());
        level.setDayTime(6000L);
        level.setWeatherParameters(1_000_000, 0, false, false);
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
        player.setGameMode(GameType.SURVIVAL);
        player.teleportTo(level, 0.5D, ground, 0.5D, 0.0F, 0.0F);
        keepPlayerSafe(player);
        BlockPos anchor = new BlockPos(0, ground + 9, 14);
        for (int y = ground; y <= anchor.getY(); y++) {
            level.setBlockAndUpdate(new BlockPos(3, y, 14), Blocks.OAK_LOG.defaultBlockState());
        }
        for (int x = 0; x < 3; x++) {
            level.setBlockAndUpdate(new BlockPos(x, anchor.getY(), 14),
                    Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        }
        plantForest(level, ground, anchor);
        BrutalflyEntity boss = AntarchyObjects.BRUTALFLY.get().create(level);
        if (boss == null) {
            NOTES.add("Could not create the Brutalfly");
            done = true;
            return;
        }
        boss.moveTo(anchor.getX() + 0.5D, anchor.getY() - 1.5D, anchor.getZ() + 0.5D, 180.0F, 0.0F);
        boss.setCocooned(true, anchor);
        boss.setHealth(boss.getMaxHealth());
        level.addFreshEntity(boss);
        bossId = boss.getId();
        NOTES.add("Cocooned Brutalfly hung from a log branch at " + anchor.toShortString() + ", player at 0," + ground + ",0");
    }

    private static void plantForest(ServerLevel level, int ground, BlockPos anchor) {
        var features = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        var kinds = List.of(TreeFeatures.FANCY_OAK,
                TreeFeatures.DARK_OAK, TreeFeatures.OAK);
        RandomSource random = RandomSource.create(77L);
        int index = 0;
        for (int x = -24; x <= 24; x += 6) {
            for (int z = -10; z <= 38; z += 6) {
                if (x * x + z * z < 36 || Math.abs(x - 2) < 4 && Math.abs(z - 14) < 4) {
                    continue;
                }
                BlockPos at = new BlockPos(x + random.nextInt(3) - 1, ground, z + random.nextInt(3) - 1);
                var kind = kinds.get(index++ % kinds.size());
                if (kind == TreeFeatures.DARK_OAK) {
                    for (int dx = 0; dx < 2; dx++) {
                        for (int dz = 0; dz < 2; dz++) {
                            level.setBlockAndUpdate(at.offset(dx, 0, dz).below(), Blocks.DIRT.defaultBlockState());
                        }
                    }
                }
                var holder = features.getHolder(kind);
                if (holder.isPresent() && holder.get().value().place(level, level.getChunkSource().getGenerator(), random, at)) {
                    treesPlanted++;
                }
            }
        }
        int leaves = 0;
        for (BlockPos pos : BlockPos.betweenClosed(anchor.offset(-6, -9, -6), anchor.offset(6, 6, 6))) {
            if (Math.abs(pos.getX() - anchor.getX()) + Math.abs(pos.getZ() - anchor.getZ()) > 4 && level.getBlockState(pos).isAir()
                    && pos.getY() > anchor.getY() - 2 && random.nextFloat() < 0.6F) {
                level.setBlockAndUpdate(pos, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
                leaves++;
            }
        }
        NOTES.add("Forest: " + treesPlanted + " trees, " + leaves + " canopy leaves around the cocoon branch");
    }

    private static void spawnAntzilla(ServerLevel level, ServerPlayer player) {
        Entity found = level.getEntity(bossId);
        if (found != null) {
            found.discard();
        }
        player.teleportTo(level, 0.5D, player.getY(), 0.5D, 0.0F, 0.0F);
        var antzilla = AntarchyObjects.ANTZILLA.get().create(level);
        if (antzilla == null) {
            NOTES.add("Could not create Antzilla");
            return;
        }
        antzilla.moveTo(0.5D, player.getY(), 40.5D, 180.0F, 0.0F);
        antzilla.finalizeSpawn(level, level.getCurrentDifficultyAt(antzilla.blockPosition()), MobSpawnType.COMMAND, null);
        level.addFreshEntity(antzilla);
        otherId = antzilla.getId();
        mark(ANTZILLA, "Antzilla spawned 40 blocks ahead for a look");
    }

    private static void keepPlayerSafe(ServerPlayer player) {
        if (player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) {
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(
                    BuiltInRegistries.ITEM.get(Antarchy.id("royal_guardian_chestplate"))));
        }
        if (!player.hasEffect(MobEffects.DAMAGE_RESISTANCE)) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, -1, 4, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, -1, 0, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.SATURATION, -1, 0, false, false));
        }
        if (player.getHealth() < player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    private static void script(ServerLevel level, ServerPlayer player, BrutalflyEntity boss, long t) {
        if (t == HIT_ONE || t == HIT_TWO || t == HIT_THREE) {
            boss.hurt(level.damageSources().playerAttack(player), 1.0F);
            mark(t, "player hits the cocoon");
        } else if (t > TO_AIR && t < TO_MOLT && t % 200 == 0) {
            boss.hurt(level.damageSources().playerAttack(player), 1.0F);
        } else if (t == TO_AIR) {
            boss.setHealth(boss.getMaxHealth() * 0.7F - 1.0F);
            mark(t, "health set to just under 70% (air phase)");
        } else if (t == TO_MOLT) {
            boss.setHealth(boss.getMaxHealth() * 0.35F - 1.0F);
            mark(t, "health set to just under 35% (molt, storm phase)");
        } else if (t == KILL) {
            boss.hurt(level.damageSources().playerAttack(player), Float.MAX_VALUE);
            mark(t, "boss killed");
        }
    }

    private static void mark(long t, String what) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("tick", t);
        row.put("event", what);
        synchronized (TIMELINE) {
            TIMELINE.add(row);
        }
    }

    private static void sample(ServerLevel level, BrutalflyEntity boss, long t) {
        double[] now = {boss.getX(), boss.getY(), boss.getZ()};
        lastBoss = boss;
        boolean pathing = read(boss, "path") != null;
        boolean wedged = boss.isAlive() && !boss.inCocoon() && !pathing && !level.noCollision(boss, boss.getBoundingBox().deflate(0.05D));
        wedgedFor = wedged ? wedgedFor + 1 : 0;
        if (wedgedFor > longestWedged) {
            longestWedged = wedgedFor;
            longestWedgedAt = t;
        }
        boolean walking = boss.isAlive() && !pathing && boss.getNavigation().isInProgress();
        if (walking && stallFrom != null && Math.sqrt(sq(now[0] - stallFrom[0]) + sq(now[2] - stallFrom[2])) < 0.5D) {
            stallFor++;
            if (stallFor > longestStall) {
                longestStall = stallFor;
                longestStallAt = t;
            }
        } else {
            stallFor = 0;
            stallFrom = now;
        }
        SERVER_POS.put(level.getGameTime(), now);
        Object attack = attackOf(boss);
        boolean onPath = read(boss, "path") != null;
        String state = boss.action().name() + " / " + (attack == null ? "-" : attack.getClass().getSimpleName())
                + " / stage " + boss.stage() + (boss.landed() ? " landed" : "") + (onPath ? " path" : "");
        if (!state.equals(lastState)) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("tick", t);
            row.put("server", state);
            synchronized (TIMELINE) {
                TIMELINE.add(row);
            }
            lastState = state;
        }
        if (lastServer != null) {
            double moved = Math.sqrt(sq(now[0] - lastServer[0]) + sq(now[1] - lastServer[1]) + sq(now[2] - lastServer[2]));
            if (moved > TICK_JUMP && SERVER_JUMPS.size() < 200) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("tick", t);
                row.put("moved", round(moved));
                row.put("from", rounded(lastServer));
                row.put("to", rounded(now));
                row.put("state", state);
                SERVER_JUMPS.add(row);
            }
        }
        lastServer = now;
        for (GroundMark mark : boss.groundMarks()) {
            int floor = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(mark.x()), Mth.floor(mark.z()));
            double above = mark.y() - floor;
            if (Math.abs(above) > 1.0D && FLOATING_MARKS.size() < 100) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("tick", t);
                row.put("shape", mark.shape().name());
                row.put("aboveFloor", round(above));
                row.put("at", rounded(new double[]{mark.x(), mark.y(), mark.z()}));
                row.put("state", state);
                FLOATING_MARKS.add(row);
            }
        }
        boolean kneeling = boss instanceof KneelFlag access && access.antarchy$isKneeling();
        boolean commanded = RoyalEffectHooks.commandedHolder() != null && boss.hasEffect(RoyalEffectHooks.commandedHolder());
        if ((kneeling || commanded) != lastRing) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("tick", t);
            row.put("side", "server");
            row.put("kneeling", kneeling);
            row.put("commanded", commanded);
            RING.add(row);
            lastRing = kneeling || commanded;
        }
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("t", t);
        row.put("pos", rounded(now));
        row.put("state", state);
        row.put("health", round(boss.getHealth()));
        write(serverLog, row);
    }

    static Object attackOf(BrutalflyEntity boss) {
        Object fight = read(boss, "fight");
        return fight == null ? null : read(fight, "attack");
    }

    static Object read(Object owner, String name) {
        try {
            Field field = owner.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(owner);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    static void write(Writer writer, Object row) {
        try {
            writer.write(new Gson().toJson(row));
            writer.write('\n');
        } catch (IOException ignored) {
        }
    }

    private static void finish() {
        if (lastBoss != null) {
            try {
                java.lang.reflect.Field field = BrutalflyEntity.class.getDeclaredField("clearing");
                field.setAccessible(true);
                Object clearing = field.get(lastBoss);
                java.lang.reflect.Method broken = clearing.getClass().getDeclaredMethod("broken");
                broken.setAccessible(true);
                NOTES.add("Blocks the Brutalfly cleared: " + broken.invoke(clearing));
            } catch (ReflectiveOperationException e) {
                NOTES.add("Could not read the cleared-block count: " + e);
            }
        }
        NOTES.add("Trees planted: " + treesPlanted + ", longest wedged in blocks off a path: " + longestWedged
                + " ticks (at " + longestWedgedAt + "), longest stalled walk: " + longestStall + " ticks (at " + longestStallAt + ")");
        done = true;
        try {
            serverLog.close();
        } catch (IOException ignored) {
        }
    }

    static double sq(double v) {
        return v * v;
    }

    static double round(double v) {
        return Math.round(v * 100.0D) / 100.0D;
    }

    static double[] rounded(double[] v) {
        return new double[]{round(v[0]), round(v[1]), round(v[2])};
    }

    static final class Warning {
        final String level;
        final String logger;
        final String message;
        final String cause;
        final AtomicInteger count = new AtomicInteger();

        Warning(String level, String logger, String message, String cause) {
            this.level = level;
            this.logger = logger;
            this.message = message;
            this.cause = cause;
        }
    }

    private static void captureLogs() {
        LoggerContext context = (LoggerContext) LogManager.getContext(false);
        Configuration config = context.getConfiguration();
        AbstractAppender appender = new AbstractAppender("AntarchyBossHarness", null, null, true, Property.EMPTY_ARRAY) {
            @Override
            public void append(LogEvent event) {
                if (!event.getLevel().isMoreSpecificThan(org.apache.logging.log4j.Level.WARN)) {
                    return;
                }
                String message = event.getMessage().getFormattedMessage();
                if (message == null) {
                    message = "";
                }
                if (message.length() > 400) {
                    message = message.substring(0, 400);
                }
                String cause = null;
                Throwable thrown = event.getThrown();
                if (thrown != null) {
                    StackTraceElement[] at = thrown.getStackTrace();
                    cause = thrown + (at.length > 0 ? " @ " + at[0] : "");
                }
                String key = event.getLoggerName() + " " + message.replaceAll("\\d+", "#");
                String finalMessage = message;
                String finalCause = cause;
                WARNINGS.computeIfAbsent(key, k -> new Warning(event.getLevel().name(), event.getLoggerName(), finalMessage, finalCause))
                        .count.incrementAndGet();
            }
        };
        appender.start();
        config.addAppender(appender);
        config.getRootLogger().addAppender(appender, org.apache.logging.log4j.Level.WARN, null);
        context.updateLoggers();
    }
}
