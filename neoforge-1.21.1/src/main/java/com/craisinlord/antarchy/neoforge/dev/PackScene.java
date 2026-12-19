package com.craisinlord.antarchy.neoforge.dev;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.cavaryn.BugMove;
import com.craisinlord.antarchy.content.entity.cavaryn.PackBug;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class PackScene {
    static final String NAME = "pack";
    private static final int FLOOR = 160;
    private static final int SPACING = 34;
    private static final int COUNT_FROM = 60;
    private static final int COUNT_UNTIL = COUNT_FROM + 3600;
    private static final int FIGHT = COUNT_UNTIL + 40;
    private static final int SHOT_DOWN = FIGHT + 420;
    private static final int EGGS = SHOT_DOWN + 260;
    private static final int END = EGGS + 420;
    private static final double SPRINT = 0.28D;
    private static final double WALK = 0.215D;
    private static final int[][] PACKS = {{3, 0}, {0, 2}, {3, 2}};

    private enum Player { STILL, RUNS, STRAFES, DODGES }

    private static final List<Arena> ARENAS = new ArrayList<>();
    private static final List<Mob> FILMED = new ArrayList<>();
    private static Villager prey;
    private static String last = "";
    private static volatile Vec3 look = new Vec3(0.0D, FLOOR + 1.0D, 0.0D);
    private static volatile boolean filming;

    private PackScene() {
    }

    static boolean on() {
        return NAME.equals(System.getProperty(BossHarness.PROPERTY));
    }

    static void setUp(ServerLevel level, ServerPlayer player) {
        for (BlockPos pos : BlockPos.betweenClosed(-70, FLOOR - 1, -54, 70, FLOOR - 1, 54)) {
            level.setBlock(pos, Blocks.DEEPSLATE.defaultBlockState(), 2);
        }
        player.setGameMode(GameType.SPECTATOR);
        player.teleportTo(level, 0.5D, FLOOR + 14.0D, 0.5D, 0.0F, 60.0F);
        level.setDayTime(6000L);
    }

    private static <T extends Mob> T add(ServerLevel level, T mob, double x, double y, double z) {
        mob.moveTo(x, y, z, 0.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.COMMAND, null);
        mob.setPersistenceRequired();
        level.addFreshEntity(mob);
        return mob;
    }

    private static Mob bug(ServerLevel level, String name, double x, double y, double z) {
        return add(level, (Mob) BuiltInRegistries.ENTITY_TYPE.get(Antarchy.id(name)).create(level), x, y, z);
    }

    private static Villager villager(ServerLevel level, double x, double y, double z) {
        Villager villager = add(level, EntityType.VILLAGER.create(level), x, y, z);
        villager.setNoAi(true);
        return villager;
    }

    static boolean server(ServerLevel level, ServerPlayer player, long t) {
        if (t == COUNT_FROM) {
            int i = 0;
            for (Player kind : Player.values()) {
                for (int[] pack : PACKS) {
                    ARENAS.add(new Arena(level, kind, pack, (i % 4 - 1.5D) * SPACING, (i / 4 - 1.0D) * SPACING));
                    i++;
                }
            }
            level.getServer().tickRateManager().setTickRate(80.0F);
        }
        if (t > COUNT_FROM && t < COUNT_UNTIL) {
            ARENAS.forEach(arena -> arena.tick(t));
        }
        if (t == COUNT_UNTIL) {
            level.getServer().tickRateManager().setTickRate(20.0F);
            ARENAS.forEach(Arena::finish);
            clear(level);
        }
        if (t == FIGHT) {
            stage(level);
            prey = villager(level, -5.5D, FLOOR + 2.0D, -3.0D);
            for (int i = 0; i < 3; i++) {
                FILMED.add(bug(level, "crawling_blight", -5.0D + i * 5.0D, FLOOR, 7.0D));
            }
            FILMED.add(bug(level, "skulking_fright", 3.0D, FLOOR, -8.0D));
            player.teleportTo(level, 2.5D, FLOOR + 4.0D, -8.5D, 0.0F, 0.0F);
            filming = true;
        }
        if (t == SHOT_DOWN) {
            FILMED.forEach(Entity::discard);
            FILMED.clear();
            FILMED.add(bug(level, "skulking_fright", 4.0D, FLOOR, 6.0D));
        }
        if (t == EGGS) {
            FILMED.forEach(Entity::discard);
            FILMED.clear();
            for (int x = 0; x < 3; x++) {
                level.setBlock(new BlockPos(-6 + x, FLOOR, 5), egg(x == 1 ? "skulking_fright_egg" : "crawling_blight_egg", x + 1), 3);
            }
            Mob hurt = bug(level, "crawling_blight", 2.0D, FLOOR, 6.0D);
            hurt.setHealth(hurt.getMaxHealth() * 0.4F);
            FILMED.add(hurt);
            player.teleportTo(level, -1.5D, FLOOR + 3.5D, -3.5D, 0.0F, 0.0F);
        }
        if (t > FIGHT) {
            film(level, player, t);
        }
        return t >= END;
    }

    private static BlockState egg(String name, int count) {
        Block block = BuiltInRegistries.BLOCK.get(Antarchy.id(name));
        return block.defaultBlockState().setValue(BlockStateProperties.EGGS, count);
    }

    private static void stage(ServerLevel level) {
        for (int x = -9; x <= -3; x++) {
            for (int z = -8; z <= 2; z++) {
                int high = Math.min(3, (-x - 1) / 2);
                for (int y = 0; y < high; y++) {
                    level.setBlock(new BlockPos(x, FLOOR + y, z), Blocks.DEEPSLATE.defaultBlockState(), 2);
                }
            }
        }
    }

    private static void film(ServerLevel level, ServerPlayer player, long t) {
        prey.setHealth(prey.getMaxHealth());
        prey.setYRot(0.0F);
        prey.setYHeadRot(0.0F);
        StringBuilder line = new StringBuilder();
        Vec3 sum = prey.position();
        int alive = 1;
        for (Mob mob : FILMED) {
            if (!mob.isAlive()) {
                continue;
            }
            if (t < EGGS) {
                mob.setHealth(mob.getMaxHealth());
            }
            mob.setTarget(prey);
            BugMove move = ((PackBug) mob).move();
            if (t > SHOT_DOWN && t < EGGS && move == BugMove.SWOOP && mob.distanceTo(prey) < 3.5D) {
                mob.hurt(level.damageSources().playerAttack(player), 1.0F);
            }
            line.append(mob.getType().toShortString(), 0, 1).append(' ').append(move).append(mob.onGround() ? " ground; " : " air; ");
            sum = sum.add(mob.position());
            alive++;
        }
        look = sum.scale(1.0D / alive).add(0.0D, 0.6D, 0.0D);
        if (t > EGGS) {
            look = new Vec3(-3.0D, FLOOR + 0.6D, 4.0D);
            line.append("bugs ").append(level.getEntitiesOfClass(Mob.class, new AABB(prey.blockPosition()).inflate(24.0D), m -> m instanceof PackBug).size());
        }
        String now = line.toString();
        if (!now.equals(last)) {
            last = now;
            VfxScene.mark(t, now);
        }
    }

    private static void clear(ServerLevel level) {
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(new BlockPos(0, FLOOR, 0)).inflate(120.0D))) {
            mob.discard();
        }
    }

    static void client(Minecraft mc, long t, boolean first) {
        if (first) {
            mc.options.hideGui = true;
            mc.options.gamma().set(1.0D);
            mc.options.fov().set(60);
        }
        if (mc.player == null || !filming) {
            return;
        }
        BossHarnessClient.lookAt(mc.player, look);
        if (t % 4 == 0) {
            BossHarnessClient.shootNow();
        }
    }

    private static final class Arena {
        private final Player kind;
        private final String pack;
        private final Vec3 middle;
        private final Villager victim;
        private final List<Mob> bugs = new ArrayList<>();
        private final Map<Integer, BugMove> was = new HashMap<>();
        private final Map<String, Integer> counts = new TreeMap<>();
        private final RandomSource random = RandomSource.create(7L);
        private final Map<Integer, Integer> since = new HashMap<>();
        private double heading;
        private int turnIn;

        private Arena(ServerLevel level, Player kind, int[] pack, double x, double z) {
            this.kind = kind;
            this.pack = pack[0] + " blights, " + pack[1] + " frights";
            this.middle = new Vec3(x, FLOOR, z);
            this.victim = villager(level, x, FLOOR, z);
            for (int i = 0; i < pack[0] + pack[1]; i++) {
                double angle = i * 1.3D;
                this.bugs.add(bug(level, i < pack[0] ? "crawling_blight" : "skulking_fright", x + Math.cos(angle) * 9.0D, FLOOR, z + Math.sin(angle) * 9.0D));
            }
        }

        private void tick(long t) {
            if (this.victim.getHealth() < this.victim.getMaxHealth() && this.victim.getLastDamageSource() != null
                    && this.victim.getLastDamageSource().getEntity() instanceof PackBug bug) {
                this.count("hit by " + bug.move());
            }
            this.victim.setHealth(this.victim.getMaxHealth());
            Vec3 dodge = null;
            Mob nearest = null;
            for (Mob mob : this.bugs) {
                mob.setTarget(this.victim);
                mob.setHealth(mob.getMaxHealth());
                BugMove move = ((PackBug) mob).move();
                if (move != this.was.put(mob.getId(), move)) {
                    this.count("start " + move);
                    this.since.put(mob.getId(), 0);
                }
                int age = this.since.merge(mob.getId(), 1, Integer::sum);
                boolean tell = move == BugMove.REAR && age > 8 || move == BugMove.HUSH && age > 9 || move == BugMove.LUNGE || move == BugMove.SWOOP;
                if (tell) {
                    Vec3 to = this.victim.position().subtract(mob.position());
                    dodge = new Vec3(-to.z, 0.0D, to.x).normalize();
                }
                if (nearest == null || mob.distanceToSqr(this.victim) < nearest.distanceToSqr(this.victim)) {
                    nearest = mob;
                }
            }
            this.walk(dodge);
            Vec3 to = nearest.position().subtract(this.victim.position());
            float wanted = (float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90.0F;
            if (this.kind == Player.RUNS) {
                wanted = (float) Math.toDegrees(this.heading) - 90.0F;
            }
            float yaw = Mth.approachDegrees(this.victim.getYRot(), wanted, 12.0F);
            this.victim.setYRot(yaw);
            this.victim.setYHeadRot(yaw);
            this.victim.setYBodyRot(yaw);
        }

        private void walk(Vec3 dodge) {
            Vec3 off = this.victim.position().subtract(this.middle);
            Vec3 step = Vec3.ZERO;
            switch (this.kind) {
                case RUNS -> {
                    double angle = Math.atan2(off.z, off.x);
                    this.heading = angle + Math.PI / 2.0D + (12.0D - off.horizontalDistance()) * -0.1D;
                    step = new Vec3(Math.cos(this.heading), 0.0D, Math.sin(this.heading)).scale(SPRINT);
                }
                case STRAFES, DODGES -> {
                    if (--this.turnIn <= 0) {
                        this.turnIn = 10 + this.random.nextInt(20);
                        this.heading = off.horizontalDistance() > 8.0D ? Math.atan2(-off.z, -off.x) : this.random.nextDouble() * Math.PI * 2.0D;
                    }
                    step = new Vec3(Math.cos(this.heading), 0.0D, Math.sin(this.heading)).scale(this.kind == Player.DODGES ? WALK * 0.5D : WALK);
                    if (this.kind == Player.DODGES && dodge != null) {
                        step = dodge.scale(SPRINT);
                    }
                }
                default -> {
                }
            }
            Vec3 at = this.victim.position().add(step);
            this.victim.teleportTo(at.x, FLOOR, at.z);
        }

        private void count(String what) {
            this.counts.merge(what, 1, Integer::sum);
        }

        private void finish() {
            BossHarness.NOTES.add("3 minutes, player " + this.kind + ", " + this.pack + ": " + this.counts);
        }
    }
}
