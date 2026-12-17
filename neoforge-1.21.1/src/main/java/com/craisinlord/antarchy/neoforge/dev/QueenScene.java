package com.craisinlord.antarchy.neoforge.dev;

import com.craisinlord.antarchy.content.entity.queen.QueenTrack;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageBuilder;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageLayout;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCagePlates;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCages;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

final class QueenScene {
    static final String NAME = "queen";
    private static final int BUILD = 60;
    private static final int SPAWN = 100;
    private static final int FIRST = 180;
    private static final int GAP = 25;
    private static final int LONGEST = 260;
    private static final int FREE_TICKS = 1200;
    private static final String[] BONES = {"neck3", "L_neck2", "R_neck2", "neck", "L_neck", "R_neck"};
    private static final String PACKAGE = "com.craisinlord.antarchy.content.entity.queen.";
    private static final Case[] CASES = {
            new Case("VOLLEY", 2, true, false, true), new Case("RAIN", 2, true, false, true), new Case("VOLLEY", 2, false, true, true),
            new Case("VOLLEY", 2, true, false), new Case("RAIN", 2, true, false), new Case("VOLLEY", 1, true, true, true),
            new Case("HEAVY", 1, true, true), new Case("SLOW", 3, true, true), new Case("STOP", 3, true, true),
            new Case("DOORS", 2, true, true), new Case("FOLD", 1, true, true, true), new Case("FLIGHT", 1, true, true, true),
            new Case("DROP", 1, true, true, true), new Case("VOLLEY", 3, true, false, true), new Case("PATTERN", 1, true, true),
            new Case("CROSS", 2, true, true), new Case("FREE", 1, true, true, true), new Case("FREE", 2, true, true),
            new Case("FREE", 3, true, false, true)};

    static volatile String label = "setup";
    private static volatile boolean viewUnder = true;
    private static volatile boolean close;
    private static volatile boolean playing;
    private static boolean inCage = true;
    private static QueenCageLayout cage;
    private static int next;
    private static Object forced;
    private static int heldStage = 1;
    private static long startedAt = -1L;
    private static long endedAt;
    private static String lastRunning = "";
    private static final Map<String, double[]> TURNS = new LinkedHashMap<>();
    private static final float[][] LAST = new float[BONES.length][];
    private static final List<String> JUMPS = new ArrayList<>();
    private static final List<String> TURNING = new ArrayList<>();
    private static ArmorStand eye;

    private record Case(String move, int stage, boolean queenUnder, boolean playerUnder, boolean close) {
        private Case(String move, int stage, boolean queenUnder, boolean playerUnder) {
            this(move, stage, queenUnder, playerUnder, false);
        }

        private String title() {
            return this.move + " stage " + this.stage + ", she is " + (this.queenUnder ? "under" : "on top") + ", player "
                    + (this.playerUnder ? "under" : "on top") + (this.close ? ", close" : "");
        }
    }

    private QueenScene() {
    }

    static boolean on() {
        return NAME.equals(System.getProperty(BossHarness.PROPERTY));
    }

    static void setUp(ServerPlayer player) {
        ServerLevel thoraxis = player.server.getLevel(ResourceKey.create(Registries.DIMENSION, Antarchy.id("thoraxis")));
        if (thoraxis == null) {
            BossHarness.NOTES.add("No Thoraxis");
            return;
        }
        cage = QueenCageLayout.custom(0, 0);
        player.setGameMode(GameType.SURVIVAL);
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(thoraxis, 8.5D, -6.0D, 8.5D, 0.0F, 0.0F);
    }

    static boolean server(ServerLevel level, ServerPlayer player, long t) {
        if (cage == null) {
            return true;
        }
        if (t < BUILD) {
            player.teleportTo(level, 8.5D, -6.0D, 8.5D, 0.0F, 0.0F);
            return false;
        }
        if (t == BUILD) {
            BossHarness.NOTES.add("Cage built: " + QueenCageBuilder.build(level, cage));
            QueenCages.get(level).remember(cage);
            player.getAbilities().flying = false;
            player.getAbilities().mayfly = false;
            player.onUpdateAbilities();
            place(player, true, new Vec3(13.5D, 0.0D, 13.5D));
            return false;
        }
        if (t == SPAWN) {
            QueenEntity queen = QueenEntity.spawnInCage(level, cage.spawnPos(), cage.homePos(), cage.id(), 0.0F);
            if (queen == null) {
                BossHarness.NOTES.add("The Queen did not spawn");
                return true;
            }
            BossHarness.otherId = queen.getId();
            queen.hurt(level.damageSources().playerAttack(player), 1.0F);
        }
        if (t <= SPAWN || !(level.getEntity(BossHarness.otherId) instanceof QueenEntity queen)) {
            return t > SPAWN + 5;
        }
        queen.setHealth(queen.getMaxHealth());
        if (t < FIRST) {
            hold(queen, 1);
            return false;
        }
        try {
            return drive(level, player, queen, t);
        } catch (ReflectiveOperationException e) {
            BossHarness.NOTES.add("Queen scene broke on " + label + ": " + e + " / " + e.getCause());
            return true;
        }
    }

    private static boolean drive(ServerLevel level, ServerPlayer player, QueenEntity queen, long t) throws ReflectiveOperationException {
        Object fight = BossHarness.read(queen, "fight");
        Collection<?> running = (Collection<?>) BossHarness.read(fight, "running");
        note(queen, player, running, t);
        boolean caged = QueenCageLayout.flownIn(level, queen.getX(), queen.getY(), queen.getZ()) != null;
        if (caged != inCage || t % 20 == 0 && label.startsWith("FREE")) {
            inCage = caged;
            VfxScene.mark(t, (caged ? "" : "CAGE LOST ") + "she is at " + at(queen) + ", player at " + at(player) + ", target "
                    + (queen.getTarget() == null ? "none" : queen.getTarget().getType().toShortString() + " at " + at(queen.getTarget())));
        }
        Case now = next == 0 ? null : CASES[next - 1];
        if (startedAt >= 0L) {
            boolean free = now.move().equals("FREE");
            if (!free) {
                hold(queen, now.stage());
            }
            boolean over = free ? t - startedAt > FREE_TICKS : !running.contains(forced) || t - startedAt > LONGEST;
            if (!over) {
                return false;
            }
            VfxScene.mark(t, "end " + label + ", she is at " + at(queen) + (queen.upsideDown() ? " under" : " on top") + ", player at " + at(player)
                    + (GravityApi.isGravityInverted(player) ? " under" : " on top"));
            startedAt = -1L;
            endedAt = t;
            return false;
        }
        hold(queen, heldStage);
        if (t - endedAt < GAP) {
            return false;
        }
        if (next >= CASES.length) {
            return true;
        }
        Case start = CASES[next];
        QueenCagePlates plates = QueenCagePlates.of(level, cage);
        if (t - endedAt == GAP || queen.upsideDown() != start.queenUnder()) {
            playing = false;
            call(fight, "cancel");
            stage(queen, start.stage());
            heldStage = start.stage();
            hold(queen, start.stage());
            if (queen.upsideDown() != start.queenUnder()) {
                queen.stopPath();
                queen.landAcross(new Vec3(0.5D, start.queenUnder() ? -1.0D : 1.0D, 0.5D), start.queenUnder(), new Vec3(0.0D, 0.0D, 1.0D));
            }
            return false;
        }
        if (plates.moving() && t - endedAt < GAP + 200) {
            return false;
        }
        next++;
        label = start.title();
        viewUnder = start.playerUnder();
        close = start.close();
        Vec3 beside = queen.position().add(queen.facing().scale(17.0D));
        place(player, start.playerUnder(), new Vec3(clamp(beside.x), 0.0D, clamp(beside.z)));
        forced = null;
        if (!start.move().equals("FREE")) {
            forced = make(fight, player, queen, start.move());
            Method fits = method(forced.getClass(), "fits");
            boolean ok = (boolean) fits.invoke(forced);
            if (!ok) {
                VfxScene.mark(t, "did not fit: " + label);
                endedAt = t;
                return false;
            }
            Method begin = fight.getClass().getDeclaredMethod("start", Class.forName(PACKAGE + "QueenAttack"));
            begin.setAccessible(true);
            begin.invoke(fight, forced);
        } else {
            Object chooser = BossHarness.read(fight, "chooser");
            set(chooser, "lesson", 0);
            set(chooser, "calmUntil", 0L);
        }
        playing = true;
        startedAt = t;
        VfxScene.mark(t, "start " + label);
        return false;
    }

    private static double clamp(double at) {
        return Math.max(-30.0D, Math.min(30.0D, at));
    }

    private static Object make(Object fight, LivingEntity target, QueenEntity queen, String move) throws ReflectiveOperationException {
        Class<?> kinds = Class.forName(PACKAGE + "QueenAttacks");
        for (Object kind : kinds.getEnumConstants()) {
            if (!((Enum<?>) kind).name().equals(move)) {
                continue;
            }
            Object law = BossHarness.read(kind, "law");
            Class<?> heads = Class.forName(PACKAGE + "QueenHead");
            Object head = law == null ? heads.getEnumConstants()[heads.getEnumConstants().length - 1]
                    : heads.getMethod("of", law.getClass()).invoke(null, law);
            for (Method make : kinds.getDeclaredMethods()) {
                if (make.getName().equals("make")) {
                    make.setAccessible(true);
                    return make.invoke(kind, fight, target, head);
                }
            }
        }
        throw new NoSuchMethodException(move);
    }

    private static void note(QueenEntity queen, ServerPlayer player, Collection<?> running, long t) {
        List<String> names = new ArrayList<>();
        running.forEach(attack -> names.add(attack.getClass().getSimpleName()));
        String now = names + " runes " + QueenCagePlates.of((ServerLevel) queen.level(), cage).liveRunes()
                + (queen.upsideDown() ? " queen under" : " queen on top") + (GravityApi.isGravityInverted(player) ? " player under" : " player on top");
        if (!now.equals(lastRunning)) {
            lastRunning = now;
            VfxScene.mark(t, now);
        }
    }

    private static void hold(QueenEntity queen, int stage) {
        Object chooser = BossHarness.read(BossHarness.read(queen, "fight"), "chooser");
        try {
            set(chooser, "calmUntil", Long.MAX_VALUE);
            set(chooser, "openedStage", stage);
        } catch (ReflectiveOperationException e) {
            BossHarness.NOTES.add("Could not hold the Queen: " + e);
        }
    }

    @SuppressWarnings("unchecked")
    private static void stage(QueenEntity queen, int stage) throws ReflectiveOperationException {
        Field field = QueenEntity.class.getDeclaredField("STAGE");
        field.setAccessible(true);
        queen.getEntityData().set((EntityDataAccessor<Integer>) field.get(null), stage);
    }

    private static void set(Object of, String name, Object value) throws ReflectiveOperationException {
        Field field = of.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(of, value);
    }

    private static void call(Object of, String name) throws ReflectiveOperationException {
        method(of.getClass(), name).invoke(of);
    }

    private static Method method(Class<?> type, String name) throws NoSuchMethodException {
        for (Class<?> at = type; at != null; at = at.getSuperclass()) {
            for (Method method : at.getDeclaredMethods()) {
                if (method.getName().equals(name) && method.getParameterCount() == 0) {
                    method.setAccessible(true);
                    return method;
                }
            }
        }
        throw new NoSuchMethodException(name);
    }

    private static void place(ServerPlayer player, boolean under, Vec3 at) {
        QueenCagePlates.putOnSide(player, under);
        player.teleportTo(player.serverLevel(), at.x, under ? -1.0D : 1.0D, at.z, 0.0F, 0.0F);
        player.setDeltaMovement(Vec3.ZERO);
    }

    private static String at(LivingEntity entity) {
        return String.format(Locale.ROOT, "%.1f %.1f %.1f", entity.getX(), entity.getY(), entity.getZ());
    }

    static void client(Minecraft mc, long t, boolean first) {
        if (first) {
            mc.options.hideGui = true;
            mc.options.gamma().set(1.0D);
        }
        if (mc.level == null || !(mc.level.getEntity(BossHarness.otherId) instanceof QueenEntity queen)) {
            return;
        }
        film(mc, queen);
        if (label.startsWith("CROSS")) {
            double time = BossClock.renderTime(1.0F);
            TURNING.add(t + " at " + at(queen) + (queen.upsideDown() ? " under" : " on top") + " lean "
                    + (queen.lean() == null ? "none" : Math.round(Math.toDegrees(queen.lean().pitch(time)))) + " front "
                    + String.format(Locale.ROOT, "%.2f", queen.front(1.0F).z) + " yaw " + Math.round(queen.yBodyRot));
        }
        measure(mc, queen);
        VfxScene.tally(mc, label);
        if (t % (label.startsWith("FREE") ? close ? 12 : 40 : close ? 4 : label.startsWith("CROSS") ? 3 : 12) == 0) {
            BossHarnessClient.shootNow();
        }
    }

    private static void film(Minecraft mc, QueenEntity queen) {
        if (eye == null || eye.level() != mc.level) {
            eye = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
        }
        double side = viewUnder ? -1.0D : 1.0D;
        Vec3 from = new Vec3(26.0D, side * 18.0D, queen.getZ() > 0.0D ? -24.0D : 26.0D);
        Vec3 to = new Vec3(queen.getX() * 0.7D, side * 2.0D, queen.getZ() * 0.7D).subtract(from);
        if (close) {
            double hers = queen.upsideDown() ? -1.0D : 1.0D;
            Vec3 forward = queen.front(1.0F);
            Vec3 middle = queen.position().add(forward.scale(5.0D)).add(0.0D, 7.0D * hers, 0.0D);
            from = middle.add(new Vec3(-forward.z, 0.0D, forward.x).scale(30.0D)).add(forward.scale(16.0D)).add(0.0D, 4.0D * hers, 0.0D);
            from = new Vec3(Math.max(-38.0D, Math.min(38.0D, from.x)), from.y, Math.max(-38.0D, Math.min(38.0D, from.z)));
            to = middle.subtract(from);
        }
        float yaw = (float) (Math.toDegrees(Math.atan2(to.z, to.x)) - 90.0D);
        float pitch = (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance()));
        eye.setPos(from.x, from.y, from.z);
        eye.setOldPosAndRot();
        eye.setYRot(yaw);
        eye.setXRot(pitch);
        eye.setYHeadRot(yaw);
        eye.yRotO = yaw;
        eye.xRotO = pitch;
        eye.yHeadRotO = yaw;
        mc.setCameraEntity(eye);
    }

    private static void measure(Minecraft mc, QueenEntity queen) {
        if (!(mc.getEntityRenderDispatcher().getRenderer(queen) instanceof GeoEntityRenderer<?> renderer)) {
            return;
        }
        double[] worst = TURNS.computeIfAbsent(label, ignored -> new double[2]);
        for (int i = 0; i < BONES.length; i++) {
            GeoBone bone = renderer.getGeoModel().getBone(BONES[i]).orElse(null);
            if (bone == null) {
                continue;
            }
            float[] now = {bone.getRotX(), bone.getRotY(), bone.getRotZ()};
            if (LAST[i] != null && playing) {
                for (int axis = 0; axis < 3; axis++) {
                    double jump = Math.toDegrees(Math.abs(now[axis] - LAST[i][axis]));
                    if (jump > 25.0D && JUMPS.size() < 150) {
                        JUMPS.add((mc.level.getGameTime() - BossHarness.startTime) + " " + BONES[i] + " " + "xyz".charAt(axis) + " "
                                + Math.round(Math.toDegrees(LAST[i][axis])) + " to " + Math.round(Math.toDegrees(now[axis])) + " "
                                + queen.move(QueenTrack.BODY) + " "
                                + queen.move(QueenTrack.CENTER) + " "
                                + queen.move(QueenTrack.LEFT) + " "
                                + queen.move(QueenTrack.RIGHT));
                    }
                    worst[0] = Math.max(worst[0], Math.toDegrees(Math.abs(now[axis] - LAST[i][axis])));
                    worst[1] = Math.max(worst[1], Math.toDegrees(Math.abs(now[axis])));
                }
            }
            LAST[i] = now;
        }
    }

    static Map<String, Object> report() {
        Map<String, Object> out = new LinkedHashMap<>();
        TURNS.forEach((what, worst) -> out.put(what, String.format(Locale.ROOT,
                "heads turned %.0f degrees in a tick at most, %.0f degrees from rest at most", worst[0], worst[1])));
        out.put("jumps", JUMPS);
        out.put("turning", TURNING);
        return out;
    }
}
