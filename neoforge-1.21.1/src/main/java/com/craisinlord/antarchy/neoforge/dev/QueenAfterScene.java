package com.craisinlord.antarchy.neoforge.dev;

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
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;

final class QueenAfterScene {
    private static final String MODE = String.valueOf(System.getProperty(BossHarness.PROPERTY));
    private static final boolean DODGE = "queendodge".equals(MODE);
    private static final boolean LOOT = "queenloot".equals(MODE) || "queenloottop".equals(MODE);
    private static final boolean TOP = "queenloottop".equals(MODE);
    private static final int BUILD = 40;
    private static final int SPAWN = 70;
    private static final int MOBS = 90;
    private static final int CROSS = 200;
    private static final int KILL = TOP ? 250 : 214;
    private static final int END = DODGE ? 1700 : 480;
    private static final int[][] CHESTS = {{-1, 65, -61}, {33, 41, -61}, {-35, 41, -61}};

    private static final List<Mob> MOBS_SEEN = new ArrayList<>();
    private static QueenCageLayout cage;
    private static UUID queenId;
    private static String last = "";
    private static String lastRunning = "";
    private static int wrongSide;
    private static boolean wasAcross;
    private static ArmorStand eye;

    private QueenAfterScene() {
    }

    static boolean on() {
        return DODGE || LOOT;
    }

    static void setUp(ServerPlayer player) {
        ServerLevel thoraxis = player.server.getLevel(ResourceKey.create(Registries.DIMENSION, Antarchy.id("thoraxis")));
        cage = QueenCageLayout.custom(0, 0);
        player.setGameMode(GameType.SURVIVAL);
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(thoraxis, 8.5D, -6.0D, 8.5D, 0.0F, 0.0F);
    }

    static boolean server(ServerLevel level, ServerPlayer player, long t) {
        if (t == BUILD) {
            BossHarness.NOTES.add("Cage built: " + QueenCageBuilder.build(level, cage));
            chests(level, player, t);
            side(level, player, true);
        }
        if (t == SPAWN) {
            QueenEntity queen = QueenEntity.spawnInCage(level, cage.spawnPos(), cage.homePos(), cage.id(), 0.0F);
            queenId = queen.getUUID();
            queen.hurt(level.damageSources().playerAttack(player), 1.0F);
        }
        if (t <= SPAWN) {
            return false;
        }
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        QueenEntity queen = level.getEntity(queenId) instanceof QueenEntity found ? found : null;
        if (queen != null) {
            BossHarness.otherId = queen.getId();
        }
        if (t == MOBS && LOOT) {
            mobs(level, player);
        }
        if (t > MOBS && t < MOBS + 100 && t % 10 == 0) {
            for (Mob mob : MOBS_SEEN) {
                VfxScene.mark(t, mob.getType().toShortString() + " at " + at(mob.position()) + (cage.inCage(mob.getX(), mob.getY(), mob.getZ()) ? " INSIDE" : " outside"));
            }
        }
        if (DODGE) {
            return dodge(level, player, queen, t);
        }
        if (queen != null && t < CROSS) {
            queen.setHealth(queen.getMaxHealth());
            calm(queen, true);
        }
        if (t == CROSS - 40 && TOP) {
            queen.stopPath();
            queen.landAcross(new Vec3(0.5D, 1.0D, 0.5D), false, new Vec3(0.0D, 0.0D, 1.0D));
        }
        if (t == CROSS) {
            side(level, player, TOP);
            QueenCagePlates.putOnSide(player, TOP);
            VfxScene.mark(t, "cross started " + cross(queen, level.getGameTime()) + " sealed " + sealed(level));
        }
        if (t == KILL) {
            VfxScene.mark(t, "killed at " + at(queen.position()) + " under " + queen.upsideDown());
            queen.invulnerableTime = 0;
            queen.hurt(level.damageSources().playerAttack(player), 1.0F);
            queen.hurt(level.damageSources().genericKill(), Float.MAX_VALUE);
        }
        if (t > KILL && t % 10 == 0) {
            StringBuilder items = new StringBuilder();
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof ItemEntity item && Math.abs(item.getX()) < 45.0D && Math.abs(item.getZ()) < 45.0D && !item.getItem().toString().contains("bed_bug") && !item.getItem().toString().contains("nadir")) {
                    items.append(item.getItem().getItem()).append(GravityApi.isGravityInverted(item) ? " up " : " down ").append(at(item.position())).append("; ");
                }
            }
            String now = (queen == null ? "gone" : "queen " + at(queen.position()) + " under " + queen.upsideDown()) + " opened " + QueenCages.get(level).isOpened(cage.id())
                    + " sealed " + sealed(level) + " items " + items;
            if (!now.equals(last)) {
                last = now;
                VfxScene.mark(t, now);
            }
        }
        return t > END;
    }

    private static boolean dodge(ServerLevel level, ServerPlayer player, QueenEntity queen, long t) {
        if (queen == null) {
            return true;
        }
        queen.setHealth(queen.getMaxHealth());
        boolean across = player.getY() > 0.0D != !queen.upsideDown();
        if (wasAcross && !across) {
            VfxScene.mark(t, "player ended up on her side");
        }
        wasAcross = across;
        wrongSide = across ? 0 : wrongSide + 1;
        if (wrongSide >= 30) {
            VfxScene.mark(t, "player goes back across");
            side(level, player, !queen.upsideDown());
            wrongSide = 0;
        }
        Object chooser = BossHarness.read(BossHarness.read(queen, "fight"), "chooser");
        String now = "dodged " + (Integer) BossHarness.read(chooser, "dodged") / 240 + " lesson " + BossHarness.read(chooser, "lesson");
        if (!now.equals(last)) {
            last = now;
            VfxScene.mark(t, now);
        }
        StringBuilder running = new StringBuilder();
        for (Object attack : (Iterable<?>) BossHarness.read(BossHarness.read(queen, "fight"), "running")) {
            running.append(attack.getClass().getSimpleName()).append(' ');
        }
        if (!running.toString().equals(lastRunning)) {
            lastRunning = running.toString();
            VfxScene.mark(t, "running " + lastRunning + (across ? "(across)" : "(same side)"));
        }
        return t > END;
    }

    private static void mobs(ServerLevel level, ServerPlayer player) {
        EntityType<?> nightmare = BuiltInRegistries.ENTITY_TYPE.get(Antarchy.id("nightmare"));
        add(level, (Mob) nightmare.create(level), new Vec3(48.0D, 6.0D, 4.0D));
        add(level, (Mob) nightmare.create(level), new Vec3(12.0D, 6.0D, 12.0D));
        add(level, EntityType.ZOMBIE.create(level), new Vec3(-12.0D, 1.0D, 12.0D));
        Wolf wolf = EntityType.WOLF.create(level);
        wolf.tame(player);
        add(level, wolf, new Vec3(14.0D, 1.0D, -14.0D));
    }

    private static void add(ServerLevel level, Mob mob, Vec3 at) {
        mob.setPos(at);
        mob.setPersistenceRequired();
        level.addFreshEntity(mob);
        MOBS_SEEN.add(mob);
    }

    private static void chests(ServerLevel level, ServerPlayer player, long t) {
        for (int[] spot : CHESTS) {
            for (int dx = 0; dx <= 1; dx++) {
                BlockPos pos = new BlockPos(spot[0] + dx, spot[1], spot[2]);
                if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity chest)) {
                    VfxScene.mark(t, "no chest at " + pos + ": " + level.getBlockState(pos));
                    continue;
                }
                String table = String.valueOf(chest.getLootTable());
                chest.unpackLootTable(player);
                List<String> items = new ArrayList<>();
                for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                    if (!chest.getItem(slot).isEmpty()) {
                        items.add(chest.getItem(slot).toString());
                    }
                }
                VfxScene.mark(t, level.getBlockState(pos) + " blocked " + net.minecraft.world.level.block.ChestBlock.isChestBlockedAt(level, pos) + " " + table + " -> " + items);
            }
        }
    }

    private static String sealed(ServerLevel level) {
        int hard = 0;
        int soft = 0;
        for (int x = cage.low(); x <= cage.high(); x++) {
            for (int z = cage.low(); z <= cage.high(); z++) {
                for (int y = -1; y <= 0; y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (!level.getBlockState(pos).isAir()) {
                        if (level.getBlockState(pos).getDestroySpeed(level, pos) < 0.0F) {
                            hard++;
                        } else {
                            soft++;
                        }
                    }
                }
            }
        }
        return hard + " unbreakable, " + soft + " breakable";
    }

    private static void side(ServerLevel level, ServerPlayer player, boolean under) {
        player.getAbilities().flying = false;
        player.getAbilities().mayfly = false;
        player.onUpdateAbilities();
        QueenCagePlates.putOnSide(player, under);
        player.teleportTo(level, 20.5D, under ? -1.0D : 1.0D, 20.5D, 0.0F, 0.0F);
        player.setDeltaMovement(Vec3.ZERO);
    }

    private static boolean cross(QueenEntity queen, long now) {
        try {
            calm(queen, false);
            Object chooser = BossHarness.read(BossHarness.read(queen, "fight"), "chooser");
            Class<?> kinds = Class.forName("com.craisinlord.antarchy.content.entity.queen.QueenAttacks");
            Method start = chooser.getClass().getDeclaredMethod("startAnywhere", kinds, long.class);
            start.setAccessible(true);
            Field kind = kinds.getDeclaredField("CROSS");
            kind.setAccessible(true);
            return (Boolean) start.invoke(chooser, kind.get(null), now);
        } catch (ReflectiveOperationException e) {
            BossHarness.NOTES.add("Could not cross: " + e + " / " + e.getCause());
            return false;
        }
    }

    private static void calm(QueenEntity queen, boolean on) {
        Object chooser = BossHarness.read(BossHarness.read(queen, "fight"), "chooser");
        try {
            Field calm = chooser.getClass().getDeclaredField("calmUntil");
            calm.setAccessible(true);
            calm.set(chooser, on ? Long.MAX_VALUE : 0L);
        } catch (ReflectiveOperationException e) {
            BossHarness.NOTES.add("Could not calm the Queen: " + e);
        }
    }

    private static String at(Vec3 pos) {
        return String.format("%.1f %.1f %.1f", pos.x, pos.y, pos.z);
    }

    static void client(Minecraft mc, long t, boolean first) {
        if (first) {
            mc.options.hideGui = true;
            mc.options.gamma().set(1.0D);
        }
        if (mc.level == null) {
            return;
        }
        if (eye == null || eye.level() != mc.level) {
            eye = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
        }
        if (LOOT && t > 400) {
            int[] spot = CHESTS[(int) (t / 5 % 3)];
            boolean near = t / 15 % 2 == 0;
            look(mc, new Vec3(spot[0] + 1.0D, spot[1] + (near ? 1.5D : 4.0D), spot[2] + (near ? 5.0D : 34.0D)), new Vec3(spot[0] + 1.0D, spot[1] + 0.5D, spot[2] + 0.5D));
            if (t % 5 == 4) {
                BossHarnessClient.shootNow();
            }
            return;
        }
        if (DODGE) {
            mc.setCameraEntity(mc.player);
        } else {
            double side = t / 20 % 2 == 0 ? 1.0D : -1.0D;
            look(mc, new Vec3(22.0D, 12.0D * side, 22.0D), new Vec3(0.0D, 0.0D, 0.0D));
        }
        if (t > CROSS - 10 && t % 20 == 10) {
            BossHarnessClient.shootNow();
        }
    }

    private static void look(Minecraft mc, Vec3 from, Vec3 middle) {
        Vec3 to = middle.subtract(from);
        float yaw = (float) (Math.toDegrees(Math.atan2(to.z, to.x)) - 90.0D);
        float pitch = (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance()));
        eye.setPos(from.x, from.y - 1.78D, from.z);
        eye.setOldPosAndRot();
        eye.setYRot(yaw);
        eye.setXRot(pitch);
        eye.setYHeadRot(yaw);
        eye.yRotO = yaw;
        eye.xRotO = pitch;
        eye.yHeadRotO = yaw;
        mc.setCameraEntity(eye);
    }
}
