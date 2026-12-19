package com.craisinlord.antarchy.neoforge.dev;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.effect.InkedMobEffect;
import com.craisinlord.antarchy.content.entity.kraken.KrakenBomb;
import com.craisinlord.antarchy.content.entity.kraken.KrakenConduit;
import com.craisinlord.antarchy.content.entity.kraken.KrakenEntity;
import com.craisinlord.antarchy.content.entity.kraken.KrakenMissile;
import com.craisinlord.antarchy.content.entity.kraken.KrakenStage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

final class KrakenScene {
    static final String NAME = "kraken";
    private static final String PACKAGE = "com.craisinlord.antarchy.content.entity.kraken.";
    private static final int SEA_RADIUS = 56;
    private static final int SEA_DEPTH = 26;
    private static final int SPAWN = 60;
    private static final int GIVE_UP = 20 * 150;

    private static volatile Vec3 sea = Vec3.ZERO;
    private static volatile Vec3 stand = Vec3.ZERO;
    private static volatile Vec3 from = Vec3.ZERO;
    private static volatile Vec3 at = Vec3.ZERO;
    private static volatile boolean firstPerson;
    private static ArmorStand camera;
    private static int step;
    private static long stepAt;
    private static String lastLine = "";
    private static float healedFrom;
    private static boolean inkedSeen;
    private static boolean batted;

    private KrakenScene() {
    }

    static boolean on() {
        return NAME.equals(System.getProperty(BossHarness.PROPERTY));
    }

    static void setUp(ServerLevel level, ServerPlayer player) {
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, 100, 100);
        BlockState water = Blocks.WATER.defaultBlockState();
        BlockState wall = Blocks.STONE.defaultBlockState();
        for (int pass = 0; pass < 2; pass++) {
            for (int x = -SEA_RADIUS; x <= SEA_RADIUS; x++) {
                for (int z = -SEA_RADIUS; z <= SEA_RADIUS; z++) {
                    boolean edge = Math.abs(x) == SEA_RADIUS || Math.abs(z) == SEA_RADIUS;
                    if (edge != (pass == 0)) {
                        continue;
                    }
                    for (int y = 0; y < SEA_DEPTH; y++) {
                        level.setBlock(new BlockPos(x, ground + y, z), edge ? wall : water, 18);
                    }
                }
            }
        }
        sea = new Vec3(0.5D, ground + SEA_DEPTH - 0.1D, 0.5D);
        stand = sea.add(0.0D, 0.0D, -20.0D);
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        look(sea.add(46.0D, 26.0D, -40.0D), sea.add(0.0D, 14.0D, -4.0D));
        BossHarness.NOTES.add("Kraken scene: sea at " + sea);
    }

    private static void look(Vec3 eye, Vec3 target) {
        from = eye;
        at = target;
    }

    private static void next(long t, String what) {
        step++;
        stepAt = t;
        VfxScene.label = what;
        VfxScene.mark(t, what);
    }

    static boolean server(ServerLevel level, ServerPlayer player, long t) {
        player.teleportTo(level, stand.x, stand.y, stand.z, player.getYRot(), player.getXRot());
        player.setDeltaMovement(Vec3.ZERO);
        player.setHealth(player.getMaxHealth());
        player.clearFire();
        try {
            if (t == SPAWN) {
                KrakenEntity kraken = AntarchyObjects.KRAKEN.get().create(level);
                kraken.moveTo(sea.x, sea.y - 14.0D, sea.z, 180.0F, 0.0F);
                kraken.finalizeSpawn(level, level.getCurrentDifficultyAt(kraken.blockPosition()), MobSpawnType.COMMAND, null);
                level.addFreshEntity(kraken);
                BossHarness.otherId = kraken.getId();
                next(t, "arrival");
            } else if (t > SPAWN && level.getEntity(BossHarness.otherId) instanceof KrakenEntity kraken) {
                kraken.setTarget(player);
                log(level, kraken, player, t);
                return drive(level, player, kraken, t);
            }
        } catch (ReflectiveOperationException e) {
            BossHarness.NOTES.add("Step failed at " + t + " (" + VfxScene.label + "): " + e + " / " + e.getCause());
            return true;
        }
        return t > GIVE_UP;
    }

    private static void log(ServerLevel level, KrakenEntity kraken, ServerPlayer player, long t) {
        Object fight = BossHarness.read(kraken, "fight");
        Object attack = fight == null ? null : BossHarness.read(fight, "attack");
        Object side = fight == null ? null : BossHarness.read(fight, "side");
        List<KrakenConduit> conduits = level.getEntitiesOfClass(KrakenConduit.class, kraken.getBoundingBox().inflate(90.0D));
        String line = kraken.stage() + " attack " + name(attack) + " side " + name(side) + " conduits " + conduits.size()
                + " hits " + conduits.stream().map(KrakenConduit::struck).toList() + (player.hasEffect(InkedMobEffect.holder()) ? " INKED" : "");
        if (!line.equals(lastLine)) {
            lastLine = line;
            VfxScene.mark(t, line + " | health " + Math.round(kraken.getHealth()) + "/" + Math.round(kraken.getMaxHealth()) + " feet "
                    + Math.round(kraken.getY() - sea.y) + " bombs " + level.getEntitiesOfClass(KrakenBomb.class, kraken.getBoundingBox().inflate(90.0D)).size()
                    + " squids " + level.getEntitiesOfClass(KrakenMissile.class, kraken.getBoundingBox().inflate(90.0D)).size());
        }
        inkedSeen |= player.hasEffect(InkedMobEffect.holder());
    }

    private static String name(Object attack) {
        return attack == null ? "-" : attack.getClass().getSimpleName();
    }

    private static boolean drive(ServerLevel level, ServerPlayer player, KrakenEntity kraken, long t) throws ReflectiveOperationException {
        Object fight = BossHarness.read(kraken, "fight");
        if (fight == null) {
            return false;
        }
        quiet(fight, t);
        boolean busy = BossHarness.read(fight, "attack") != null;
        long since = t - stepAt;
        switch (step) {
            case 1 -> {
                if (!busy && since > 20) {
                    start(fight, "full", player);
                    next(t, "artillery at sea");
                }
            }
            case 2 -> {
                firstPerson = since > 85 && since < 200;
                if (since == 250) {
                    BossHarness.NOTES.add("Inked by artillery: " + inkedSeen);
                    InkedMobEffect.splatter(player);
                    firstPerson = true;
                }
                if (since == 300) {
                    firstPerson = false;
                    kraken.setHealth(kraken.getMaxHealth() * 0.59F);
                    stand = sea.add(0.0D, 1.0D, -24.0D);
                    look(sea.add(60.0D, 34.0D, -52.0D), sea.add(0.0D, 24.0D, 0.0D));
                    next(t, "rise");
                }
            }
            case 3 -> {
                if (kraken.stage() == KrakenStage.SKY && !busy) {
                    BossHarness.NOTES.add("Rise took " + since + " ticks");
                    stand = pool(kraken, 0).add(0.0D, 3.0D, 0.0D);
                    start(fight, "full", player);
                    next(t, "artillery in the sky");
                }
            }
            case 4 -> {
                if (since > 60) {
                    look(stand.add(16.0D, 12.0D, -16.0D), stand);
                }
                if (!busy && since > 175) {
                    kraken.setHealth(kraken.getMaxHealth() * 0.25F);
                    look(sea.add(58.0D, 52.0D, -50.0D), sea.add(0.0D, 46.0D, 0.0D));
                    next(t, "conduits");
                }
            }
            case 5 -> conduits(level, player, kraken, t, since);
            case 6 -> {
                if (kraken.stage() == KrakenStage.LAST_SEA && !busy) {
                    look(sea.add(40.0D, 24.0D, -36.0D), sea.add(0.0D, 10.0D, -4.0D));
                    Object chooser = BossHarness.read(fight, "chooser");
                    stand = kraken.position().add(0.0D, sea.y - kraken.getY(), -20.0D);
                    look(stand.add(34.0D, 20.0D, -16.0D), stand.add(0.0D, 8.0D, 12.0D));
                    Class<?> lesson = Class.forName(PACKAGE + "KrakenChooser$Lesson");
                    Object grip = lesson.getEnumConstants()[1];
                    Method make = method(chooser.getClass(), "make", lesson, LivingEntity.class);
                    Object attack = make.invoke(chooser, grip, player);
                    Method chosen = method(chooser.getClass(), "chosen", lesson, Class.forName(PACKAGE + "KrakenAttack"));
                    method(fight.getClass(), "start", Class.forName(PACKAGE + "KrakenAttack")).invoke(fight, chosen.invoke(chooser, grip, attack));
                    next(t, "grip with artillery");
                }
            }
            case 7 -> {
                if (!busy && since > 60) {
                    loud(fight);
                    next(t, "free fight");
                }
            }
            case 8 -> {
                return since > 100;
            }
            default -> {
            }
        }
        return t > GIVE_UP;
    }

    private static void conduits(ServerLevel level, ServerPlayer player, KrakenEntity kraken, long t, long since) throws ReflectiveOperationException {
        List<KrakenConduit> standing = level.getEntitiesOfClass(KrakenConduit.class, kraken.getBoundingBox().inflate(90.0D)).stream()
                .sorted((a, b) -> Integer.compare(a.getId(), b.getId())).toList();
        if (since == 60) {
            float before = kraken.getHealth();
            boolean hurt = kraken.hurt(level.damageSources().playerAttack(player), 40.0F);
            BossHarness.NOTES.add("Hurt while the conduits stand: " + hurt + ", health " + before + " -> " + kraken.getHealth());
        }
        if (since == 135) {
            healedFrom = kraken.getHealth();
            if (!standing.isEmpty()) {
                Vec3 c = standing.get(0).center();
                stand = c.add(3.0D, -1.8D, -2.0D);
                look(c.add(13.0D, 5.0D, -13.0D), c.add(0.0D, 0.5D, 0.0D));
            }
        }
        if (since == 175) {
            BossHarness.NOTES.add("Healed in 2 s with " + standing.size() + " conduits: " + (kraken.getHealth() - healedFrom) + " of " + kraken.getMaxHealth());
        }
        if (since >= 190 && since <= 260 && since % 12 == 0 && !standing.isEmpty()) {
            standing.get(0).hurt(level.damageSources().playerAttack(player), 10.0F);
        }
        if (since == 280 && !standing.isEmpty()) {
            CompoundTag saved = new CompoundTag();
            kraken.addAdditionalSaveData(saved);
            BossHarness.NOTES.add("Saved conduits: " + saved.getCompound("Conduits") + " stage " + saved.getInt("Stage"));
            method(BossHarness.read(kraken, "fight").getClass(), "cancel").invoke(BossHarness.read(kraken, "fight"));
            VfxScene.mark(t, "fight cancelled, as after a skipped chunk");
            Vec3 c = standing.get(0).center();
            stand = c.add(3.0D, -1.8D, -2.0D);
            look(c.add(13.0D, 5.0D, -13.0D), c.add(0.0D, 0.5D, 0.0D));
        }
        if (since > 360 && !batted) {
            for (KrakenBomb bomb : level.getEntitiesOfClass(KrakenBomb.class, kraken.getBoundingBox().inflate(90.0D))) {
                if (bomb.position().distanceTo(stand) < 8.0D && bomb.hurt(level.damageSources().playerAttack(player), 5.0F) && bomb.batted()) {
                    batted = true;
                    VfxScene.mark(t, "knocked a guard bomb at a conduit");
                    break;
                }
            }
        }
        if (since == 460) {
            look(sea.add(58.0D, 52.0D, -50.0D), sea.add(0.0D, 46.0D, 0.0D));
        }
        if (since > 470 && since % 12 == 0) {
            standing.forEach(conduit -> conduit.hurt(level.damageSources().playerAttack(player), 10.0F));
        }
        if (kraken.stage() == KrakenStage.FALLING) {
            stand = sea.add(0.0D, 0.0D, -30.0D);
            look(sea.add(50.0D, 34.0D, -46.0D), sea.add(0.0D, 12.0D, -8.0D));
            BossHarness.NOTES.add("Health when it falls: " + kraken.getHealth());
            next(t, "fall");
        }
    }

    private static Vec3 pool(KrakenEntity kraken, int index) {
        return kraken.water().pools().get(index).center;
    }

    private static void quiet(Object fight, long t) throws ReflectiveOperationException {
        if (step < 8) {
            Object chooser = BossHarness.read(fight, "chooser");
            set(chooser, "restUntil", Long.MAX_VALUE / 2L);
            set(chooser, "lightningAt", Long.MAX_VALUE / 2L);
            set(chooser, "squidAt", Long.MAX_VALUE / 2L);
        }
    }

    private static void loud(Object fight) throws ReflectiveOperationException {
        Object chooser = BossHarness.read(fight, "chooser");
        set(chooser, "restUntil", 0L);
        set(chooser, "lightningAt", 0L);
    }

    private static void set(Object on, String name, long value) throws ReflectiveOperationException {
        Field field = on.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.setLong(on, value);
    }

    private static void start(Object fight, String maker, LivingEntity victim) throws ReflectiveOperationException {
        Method make = method(Class.forName(PACKAGE + "ArtilleryAttack"), maker, fight.getClass(), LivingEntity.class);
        method(fight.getClass(), "start", Class.forName(PACKAGE + "KrakenAttack")).invoke(fight, make.invoke(null, fight, victim));
    }

    private static Method method(Class<?> owner, String name, Class<?>... types) throws ReflectiveOperationException {
        Method method = owner.getDeclaredMethod(name, types);
        method.setAccessible(true);
        return method;
    }

    static void client(Minecraft mc, long t) {
        if (mc.player == null) {
            return;
        }
        if (firstPerson) {
            mc.setCameraEntity(mc.player);
            BossHarnessClient.lookAt(mc.player, sea.add(0.0D, 12.0D, 0.0D));
        } else {
            if (camera == null || camera.level() != mc.level) {
                camera = new ArmorStand(mc.level, from.x, from.y, from.z);
            }
            Vec3 d = at.subtract(from);
            float yaw = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90.0F;
            float pitch = (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()));
            camera.moveTo(from.x, from.y - camera.getEyeHeight(), from.z, yaw, pitch);
            camera.setYHeadRot(yaw);
            camera.yHeadRotO = yaw;
            camera.setOldPosAndRot();
            mc.setCameraEntity(camera);
        }
        VfxScene.tally(mc, VfxScene.label);
        if (t % 5 == 0) {
            BossHarnessClient.shootNow();
        }
    }
}
