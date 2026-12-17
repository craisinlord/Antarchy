package com.craisinlord.antarchy.neoforge.dev;

import com.craisinlord.antarchy.content.entity.antzilla.AntzillaEntity;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaMissileEntity;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

final class AntzillaScene {
    static final String NAME = "antzilla";
    private static final String PACKAGE = "com.craisinlord.antarchy.content.entity.antzilla.";
    private static final String[] STEPS = {"ScissorSweepAttack", "SwatAttack", "ChargeAttack", "GrabAttack", "VolleyAttack", "StompWaltzAttack",
            "LaserAttack", "LaserAttack$MisfireAttack", "breakPart", "MeteorShowerAttack", "death"};
    private static final int SUMMON_AT = 190;
    private static final int GAP = 16;
    private static final int DEATH_TICKS = 20 * 32;
    private static final int GIVE_UP = 20 * 60 * 6;

    private static Vec3 spot = Vec3.ZERO;
    private static volatile Vec3 stand = Vec3.ZERO;
    private static ArmorStand camera;
    private static int next;
    private static Object forced;
    private static long waitUntil;
    private static long dudSeen = -1;
    private static volatile long dyingSince = -1;
    private static boolean emerged;

    private AntzillaScene() {
    }

    static boolean on() {
        return NAME.equals(System.getProperty(BossHarness.PROPERTY));
    }

    static int shotEvery() {
        return VfxScene.label.startsWith("Scissor") || VfxScene.label.startsWith("Swat") ? 1 : 6;
    }

    static void film(Minecraft mc) {
        boolean small = !(mc.level.getEntity(BossHarness.otherId) instanceof AntzillaEntity) && dyingSince < 0;
        Vec3 boss = mc.level.getEntity(BossHarness.otherId) instanceof AntzillaEntity antzilla && dyingSince < 0 ? antzilla.position() : spot;
        if (camera == null || camera.level() != mc.level) {
            camera = new ArmorStand(mc.level, spot.x, spot.y, spot.z);
        }
        boolean storm = VfxScene.label.contains("Meteor");
        Vec3 from = small ? boss.add(6.0D, 2.5D, -6.0D) : dyingSince >= 0 ? stand.add(58.0D, 12.0D, 22.0D)
                : storm ? boss.add(34.0D, 6.0D, -22.0D) : boss.add(22.0D, 7.0D, -14.0D);
        Vec3 to = boss.add(0.0D, small ? 1.0D : dyingSince >= 0 ? 16.0D : storm ? 16.0D : 5.0D, small ? 0.0D : -6.0D);
        Vec3 eye = from.add(0.0D, camera.getEyeHeight(), 0.0D);
        Vec3 d = to.subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90.0F;
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()));
        camera.moveTo(from.x, from.y, from.z, yaw, pitch);
        camera.setYHeadRot(yaw);
        camera.yHeadRotO = yaw;
        camera.setOldPosAndRot();
        mc.options.hideGui = true;
        mc.setCameraEntity(camera);
    }

    static void setUp(ServerLevel level, ServerPlayer player) {
        spot = new Vec3(0.5D, level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0), 90.5D);
        stand = spot.add(0.0D, 1.0D, -22.0D);
        player.setGameMode(GameType.SURVIVAL);
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
    }

    static boolean server(ServerLevel level, ServerPlayer player, long t) {
        player.teleportTo(level, stand.x, stand.y, stand.z, player.getYRot(), player.getXRot());
        try {
            if (t == 100) {
                step(t, "feeding");
                effect(level, "fed", new Class<?>[]{Vec3.class, double.class}, spot, 1.0D);
            } else if (t == 130) {
                step(t, "heart taken");
                effect(level, "heartTaken", new Class<?>[]{Vec3.class}, spot);
            } else if (t == SUMMON_AT) {
                step(t, "summon");
                effect(level, "groundOpens", new Class<?>[]{Vec3.class}, spot);
                BossHarness.otherId = AntzillaEntity.summon(level, BlockPos.containing(spot), AntzillaEntity.Arrival.SUMMONED).getId();
            } else if (t > SUMMON_AT && level.getEntity(BossHarness.otherId) instanceof AntzillaEntity boss) {
                drive(level, player, boss, t);
            }
        } catch (ReflectiveOperationException e) {
            BossHarness.NOTES.add("Step failed at " + t + " (" + VfxScene.label + "): " + e + " / " + e.getCause());
            waitUntil = t + GAP;
        }
        return dyingSince >= 0 && t - dyingSince > DEATH_TICKS || t > GIVE_UP;
    }

    private static void drive(ServerLevel level, ServerPlayer player, AntzillaEntity boss, long t) throws ReflectiveOperationException {
        if (dyingSince >= 0) {
            return;
        }
        Object fight = BossHarness.read(boss, "fight");
        if (fight == null || !Boolean.TRUE.equals(BossHarness.read(boss, "emerged"))) {
            return;
        }
        boss.setTarget(player);
        Object running = BossHarness.read(fight, "attack");
        if (!emerged) {
            if (running != null) {
                return;
            }
            emerged = true;
        }
        if (dudSeen < 0 || t - dudSeen < 60) {
            for (AntzillaMissileEntity missile : level.getEntitiesOfClass(AntzillaMissileEntity.class, boss.getBoundingBox().inflate(60.0D))) {
                if (missile.waiting()) {
                    dudSeen = dudSeen < 0 ? t : dudSeen;
                    if (t - dudSeen == 50) {
                        missile.hurt(level.damageSources().playerAttack(player), 5.0F);
                    }
                }
            }
        }
        if (running == forced && forced != null || t < waitUntil || next >= STEPS.length) {
            return;
        }
        String name = STEPS[next++];
        waitUntil = t + GAP;
        stand = new Vec3(boss.getX(), spot.y + 1.0D, boss.getZ() - 22.0D);
        if (name.equals("death")) {
            step(t, "death");
            dyingSince = t;
            call(boss, "showerOver", new Class<?>[0]);
            boss.setHealth(1.0F);
            return;
        }
        if (name.equals("breakPart")) {
            step(t, name);
            Class<?> part = Class.forName(PACKAGE + "AntzillaPart");
            Method breaks = AntzillaEntity.class.getDeclaredMethod("breakPart", part);
            breaks.setAccessible(true);
            breaks.invoke(boss, part.getEnumConstants()[1]);
            waitUntil = t + 40;
            forced = null;
            return;
        }
        step(t, name);
        Object attack = make(fight, name);
        if (running != null) {
            call(fight, "finish", new Class<?>[0]);
        }
        call(fight, "start", new Class<?>[]{Class.forName(PACKAGE + "AntzillaAttack")}, attack);
        forced = attack;
    }

    private static Object make(Object fight, String name) throws ReflectiveOperationException {
        Constructor<?> maker = Class.forName(PACKAGE + name).getDeclaredConstructors()[0];
        maker.setAccessible(true);
        Object[] values = new Object[maker.getParameterCount()];
        for (int i = 0; i < values.length; i++) {
            Class<?> type = maker.getParameterTypes()[i];
            values[i] = type.isInstance(fight) ? fight : type == boolean.class ? false : type == double.class ? (Object) 0.0D : type.getEnumConstants()[0];
        }
        return maker.newInstance(values);
    }

    private static void effect(ServerLevel level, String name, Class<?>[] types, Object... values) throws ReflectiveOperationException {
        Constructor<?> maker = Class.forName(PACKAGE + "AntzillaEffects").getDeclaredConstructor(ServerLevel.class);
        maker.setAccessible(true);
        call(maker.newInstance(level), name, types, values);
    }

    private static void call(Object on, String name, Class<?>[] types, Object... values) throws ReflectiveOperationException {
        Method method = on.getClass().getDeclaredMethod(name, types);
        method.setAccessible(true);
        method.invoke(on, values);
    }

    private static void step(long t, String what) {
        VfxScene.label = what;
        VfxScene.mark(t, what);
    }
}
