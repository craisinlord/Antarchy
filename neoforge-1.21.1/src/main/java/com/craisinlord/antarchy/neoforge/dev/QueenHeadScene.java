package com.craisinlord.antarchy.neoforge.dev;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.queen.QueenHead;
import com.craisinlord.antarchy.content.entity.queen.QueenHeadEntity;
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
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class QueenHeadScene {
    static final String NAME = "queenheads";
    private static final boolean TOP = "queenheadstop".equals(System.getProperty(BossHarness.PROPERTY));
    private static final boolean TILES = "queentiles".equals(System.getProperty(BossHarness.PROPERTY));
    private static final int MISSES = 620;
    private static final int BUILD = 40;
    private static final int SPAWN = 70;
    private static final int LEFT = TOP ? 450 : 220;
    private static final int AWAY = 360;
    private static final int BACK = 430;
    private static final int AWAY_AGAIN = 520;
    private static final int BACK_AGAIN = 600;
    private static final int RIGHT = 700;
    private static final int BROKEN_PLATE = 830;
    private static final int KILL = 890;
    private static final int END = TOP ? 560 : 1040;
    private static final double FAR = 900.0D;

    private static QueenCageLayout cage;
    private static UUID queenId;
    private static String lastServer = "";
    private static String lastClient = "";
    private static ArmorStand eye;

    private QueenHeadScene() {
    }

    static boolean on() {
        return TOP || TILES || NAME.equals(System.getProperty(BossHarness.PROPERTY));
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
        if (t == BUILD) {
            BossHarness.NOTES.add("Cage built: " + QueenCageBuilder.build(level, cage));
            QueenCages.get(level).remember(cage);
            home(level, player);
        }
        if (t == SPAWN) {
            QueenEntity queen = QueenEntity.spawnInCage(level, cage.spawnPos(), cage.homePos(), cage.id(), 0.0F);
            if (queen == null) {
                BossHarness.NOTES.add("The Queen did not spawn");
                return true;
            }
            queenId = queen.getUUID();
            if (!TILES) {
                queen.hurt(level.damageSources().playerAttack(player), 1.0F);
            }
        }
        if (t <= SPAWN) {
            return false;
        }
        QueenEntity queen = level.getEntity(queenId) instanceof QueenEntity found ? found : null;
        note(level, queen, t);
        if (TILES) {
            return tiles(level, player, queen, t);
        }
        if (queen != null && t < KILL) {
            BossHarness.otherId = queen.getId();
            queen.setHealth(queen.getMaxHealth());
            calm(queen);
        }
        if (TOP && t == SPAWN + 60 && queen != null) {
            queen.stopPath();
            queen.landAcross(new Vec3(0.5D, 1.0D, 0.5D), false, new Vec3(0.0D, 0.0D, 1.0D));
        }
        if (t == LEFT || t == RIGHT) {
            sever(queen, t == LEFT ? QueenHead.LEFT : QueenHead.RIGHT, t);
        }
        if (!TOP && (t == AWAY || t == AWAY_AGAIN)) {
            VfxScene.mark(t, "player leaves");
            player.teleportTo(level, FAR, -6.0D, t == AWAY ? FAR : 0.5D, 0.0F, 0.0F);
        }
        if (!TOP && (t == BACK || t == BACK_AGAIN)) {
            VfxScene.mark(t, "player returns");
            home(level, player);
        }
        if (t == BROKEN_PLATE) {
            breakUnderHeads(level, t);
        }
        if (t == KILL && queen != null) {
            VfxScene.mark(t, "killed");
            queen.hurt(level.damageSources().genericKill(), Float.MAX_VALUE);
        }
        return t > END;
    }

    private static boolean tiles(ServerLevel level, ServerPlayer player, QueenEntity queen, long t) {
        if (t < SPAWN + MISSES) {
            player.getAbilities().mayfly = true;
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            player.teleportTo(level, 20.5D, 9.0D, 20.5D, 0.0F, 0.0F);
        } else if (t == SPAWN + MISSES) {
            player.getAbilities().flying = false;
            player.getAbilities().mayfly = false;
            player.onUpdateAbilities();
            player.teleportTo(level, 20.5D, 1.0D, 20.5D, 0.0F, 0.0F);
            VfxScene.mark(t, "player steps onto a tile");
        }
        int pending = QueenCages.get(level).entranceTiles(cage.id());
        String now = "entrance " + (pending < 0 ? "not started" : pending == 0 ? "done" : "tiles waiting") + ", player " + (player.getY() < 0.0D ? "under" : "on top")
                + ", queen " + (queen == null ? "missing" : queen.engaged() ? "fighting" : "waiting");
        if (!now.equals(lastServer)) {
            lastServer = now;
            VfxScene.mark(t, now);
        }
        return t > SPAWN + MISSES + 420;
    }

    private static void home(ServerLevel level, ServerPlayer player) {
        player.getAbilities().flying = false;
        player.getAbilities().mayfly = false;
        player.onUpdateAbilities();
        QueenCagePlates.putOnSide(player, !TOP);
        player.teleportTo(level, 20.5D, TOP ? 1.0D : -1.0D, 20.5D, 0.0F, 0.0F);
        player.setDeltaMovement(Vec3.ZERO);
    }

    private static void sever(QueenEntity queen, QueenHead head, long t) {
        if (queen == null) {
            VfxScene.mark(t, "no Queen to cut " + head);
            return;
        }
        try {
            Object fight = BossHarness.read(queen, "fight");
            Method cut = fight.getClass().getMethod("breakHead", QueenHead.class);
            cut.setAccessible(true);
            cut.invoke(fight, head);
            VfxScene.mark(t, "cut " + head);
        } catch (ReflectiveOperationException e) {
            BossHarness.NOTES.add("Could not cut " + head + ": " + e + " / " + e.getCause());
        }
    }

    private static void breakUnderHeads(ServerLevel level, long t) {
        QueenCagePlates plates = QueenCagePlates.of(level, cage);
        for (QueenHeadEntity head : level.getEntitiesOfClass(QueenHeadEntity.class, AABB.of(cage.bounds()))) {
            int plate = cage.plateIndex((int) Math.floor(head.getX()), (int) Math.floor(head.getZ()));
            plates.breakPlate(plate);
            VfxScene.mark(t, "broke plate " + plate + " under " + head.head() + ": " + plates.broken(plate));
            return;
        }
        VfxScene.mark(t, "no head to drop");
    }

    private static void calm(QueenEntity queen) {
        Object chooser = BossHarness.read(BossHarness.read(queen, "fight"), "chooser");
        try {
            Field calm = chooser.getClass().getDeclaredField("calmUntil");
            calm.setAccessible(true);
            calm.set(chooser, Long.MAX_VALUE);
        } catch (ReflectiveOperationException e) {
            BossHarness.NOTES.add("Could not calm the Queen: " + e);
        }
    }

    private static void note(ServerLevel level, QueenEntity queen, long t) {
        List<String> heads = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof QueenHeadEntity head) {
                heads.add(head.head() + (head.landedFor(level.getGameTime()) > 0.0D ? " down" : " flying"));
            }
        }
        String now = "server: " + (queen == null ? "no queen" : "queen scale " + queen.cageScale() + " broken " + queen.brokenHeads() + " gone " + queen.goneHeads()
                + (queen.isDeadOrDying() ? " dying" : "")) + ", heads " + heads;
        if (!now.equals(lastServer)) {
            lastServer = now;
            VfxScene.mark(t, now);
        }
    }

    static void client(Minecraft mc, long t, boolean first) {
        if (first) {
            mc.options.hideGui = true;
            mc.options.gamma().set(1.0D);
        }
        if (mc.level == null) {
            return;
        }
        List<String> seen = new ArrayList<>();
        QueenEntity queen = null;
        QueenHeadEntity last = null;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof QueenEntity found) {
                queen = found;
                seen.add("queen scale " + found.cageScale() + " box " + BossHarness.round(found.getBbHeight()) + (found.upsideDown() ? " under" : " on top"));
            } else if (entity instanceof QueenHeadEntity head) {
                last = head;
                seen.add(head.head().name());
            }
        }
        String now = "client: " + seen;
        if (!now.equals(lastClient)) {
            lastClient = now;
            VfxScene.mark(t, now);
        }
        boolean away = !TOP && (t >= AWAY && t < BACK || t >= AWAY_AGAIN && t < BACK_AGAIN);
        if (away) {
            mc.setCameraEntity(mc.player);
            return;
        }
        if (queen != null || last != null) {
            film(mc, queen, last, t);
        }
        VfxScene.tally(mc, "heads");
        boolean moment = t >= LEFT && t < LEFT + 100 || t >= RIGHT && t < RIGHT + 100 || t >= KILL && t < KILL + 130 || t >= BROKEN_PLATE && t < BROKEN_PLATE + 40;
        if (t > SPAWN && t % (moment ? 2 : 10) == 0) {
            BossHarnessClient.shootNow();
        }
    }

    private static void film(Minecraft mc, QueenEntity queen, QueenHeadEntity head, long t) {
        if (eye == null || eye.level() != mc.level) {
            eye = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
        }
        boolean low = head != null && (t >= LEFT + 100 && t < AWAY || t >= RIGHT + 100 && t < KILL);
        Vec3 middle;
        Vec3 from;
        if (low || queen == null) {
            double up = head.upsideDown() ? -1.0D : 1.0D;
            middle = head.position().add(0.0D, up, 0.0D);
            from = new Vec3(head.getX() + (t % 20 < 10 ? 10.0D : -10.0D), head.getY() + 0.7D * up - 1.78D, head.getZ() + (t % 40 < 20 ? 10.0D : -10.0D));
            middle = middle.add(0.0D, -1.78D, 0.0D);
        } else {
            double up = queen.upsideDown() ? -1.0D : 1.0D;
            Vec3 forward = queen.front(1.0F);
            middle = queen.position().add(forward.scale(9.0D)).add(0.0D, 8.0D * up, 0.0D);
            from = middle.add(new Vec3(-forward.z, 0.0D, forward.x).scale(14.0D)).add(forward.scale(26.0D)).add(0.0D, 3.0D * up, 0.0D);
            from = new Vec3(Math.max(-38.0D, Math.min(38.0D, from.x)), from.y, Math.max(-38.0D, Math.min(38.0D, from.z)));
        }
        Vec3 to = middle.subtract(from);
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
}
