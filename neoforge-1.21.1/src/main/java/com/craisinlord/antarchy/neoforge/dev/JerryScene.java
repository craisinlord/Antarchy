package com.craisinlord.antarchy.neoforge.dev;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.JerryEntity;
import com.craisinlord.antarchy.content.entity.jerry.JerryMove;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class JerryScene {
    static final String NAME = "jerry";
    private static final int FLOOR = 160;
    private static final int SPACING = 34;
    private static final int COUNT_FROM = 60;
    private static final int COUNT_UNTIL = COUNT_FROM + 1800;
    private static final int YOUNG = COUNT_UNTIL + 40;
    private static final int ALPHA = YOUNG + 160;
    private static final int GAMMA = ALPHA + 320;
    private static final int ARROWS = GAMMA + 260;
    private static final int NUCLEUS = ARROWS + 200;
    private static final int SHAKE_OFF = NUCLEUS + 260;
    private static final int END = SHAKE_OFF + 400;
    private static final double SPRINT = 0.28D;
    private static final double WALK = 0.215D;
    private static final JerryEntity.Stage I = JerryEntity.Stage.INFANT;
    private static final JerryEntity.Stage M = JerryEntity.Stage.MATURE;
    private static final JerryEntity.Stage A = JerryEntity.Stage.ALPHA;
    private static final JerryEntity.Stage G = JerryEntity.Stage.GAMMA;
    private static final JerryEntity.Stage[][] PACKS = {{I, I, M}, {A}, {G}, {I, I, I, M, A, G}};

    private enum Player { STILL, RUNS, STRAFES, DODGES }

    private static final List<Arena> ARENAS = new ArrayList<>();
    private static final List<JerryEntity> FILMED = new ArrayList<>();
    private static Villager prey;
    private static String last = "";
    private static volatile Vec3 look = new Vec3(0.0D, FLOOR + 1.0D, 0.0D);
    private static volatile boolean filming;
    private static volatile boolean jumps;
    private static volatile boolean swings;

    private JerryScene() {
    }

    static boolean on() {
        return NAME.equals(System.getProperty(BossHarness.PROPERTY));
    }

    static void setUp(ServerLevel level, ServerPlayer player) {
        for (BlockPos pos : BlockPos.betweenClosed(-70, FLOOR - 1, -70, 70, FLOOR - 1, 70)) {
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

    private static JerryEntity jerry(ServerLevel level, JerryEntity.Stage stage, double x, double y, double z) {
        JerryEntity jerry = (JerryEntity) BuiltInRegistries.ENTITY_TYPE.get(Antarchy.id("jerry")).create(level);
        jerry.setStage(stage);
        return add(level, jerry, x, y, z);
    }

    private static Villager villager(ServerLevel level, double x, double y, double z) {
        Villager villager = add(level, EntityType.VILLAGER.create(level), x, y, z);
        villager.setNoAi(true);
        return villager;
    }

    private static ItemStack nucleus(int count) {
        return new ItemStack(BuiltInRegistries.ITEM.get(Antarchy.id("jerry_nucleus")), count);
    }

    private static void next(ServerPlayer player, ServerLevel level, double x, double y, double z) {
        FILMED.forEach(JerryEntity::discard);
        FILMED.clear();
        player.teleportTo(level, x, FLOOR + y, z, 0.0F, 0.0F);
    }

    static boolean server(ServerLevel level, ServerPlayer player, long t) {
        if (t == COUNT_FROM) {
            int i = 0;
            for (Player kind : Player.values()) {
                for (JerryEntity.Stage[] pack : PACKS) {
                    ARENAS.add(new Arena(level, kind, pack, (i % 4 - 1.5D) * SPACING, (i / 4 - 1.5D) * SPACING));
                    i++;
                }
            }
            level.getServer().tickRateManager().setTickRate(80.0F);
        }
        if (t > COUNT_FROM && t < COUNT_UNTIL) {
            ARENAS.forEach(Arena::tick);
        }
        if (t == COUNT_UNTIL) {
            level.getServer().tickRateManager().setTickRate(20.0F);
            ARENAS.forEach(Arena::finish);
            for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(new BlockPos(0, FLOOR, 0)).inflate(120.0D))) {
                mob.discard();
            }
        }
        if (t == YOUNG) {
            prey = villager(level, 0.0D, FLOOR, 0.0D);
            next(player, level, 3.5D, 1.6D, -3.5D);
            FILMED.add(jerry(level, I, -6.0D, FLOOR, 1.0D));
            FILMED.add(jerry(level, M, -7.0D, FLOOR, -2.0D));
            filming = true;
        }
        if (t == ALPHA) {
            next(player, level, 8.0D, 2.5D, -3.0D);
            FILMED.add(jerry(level, A, -4.0D, FLOOR + 2.0D, 2.0D));
            FILMED.add(jerry(level, I, -5.0D, FLOOR, 2.0D));
            FILMED.add(jerry(level, I, -4.0D, FLOOR, 3.0D));
        }
        if (t == GAMMA) {
            for (BlockPos pos : BlockPos.betweenClosed(-7, FLOOR, -2, -4, FLOOR, 1)) {
                level.setBlock(pos, Blocks.DEEPSLATE.defaultBlockState(), 2);
            }
            next(player, level, -3.0D, 2.0D, -5.5D);
            FILMED.add(jerry(level, G, -13.0D, FLOOR, 0.0D));
        }
        if (t == ARROWS) {
            next(player, level, -4.0D, 2.2D, -7.0D);
            FILMED.add(jerry(level, G, -7.0D, FLOOR, 0.0D));
            FILMED.add(jerry(level, A, -5.0D, FLOOR + 4.0D, 6.0D));
        }
        if (t > ARROWS + 8 && t < ARROWS + 50 && (t - ARROWS) % 10 == 0 && !FILMED.isEmpty()) {
            JerryEntity aimed = FILMED.get(t < ARROWS + 45 ? 0 : 1);
            Vec3 from = prey.getEyePosition().add(-0.8D, 0.0D, 0.0D);
            Arrow arrow = new Arrow(level, from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
            arrow.setOwner(prey);
            Vec3 way = aimed.getBoundingBox().getCenter().subtract(from);
            arrow.shoot(way.x, way.y + way.length() * 0.02D, way.z, 2.5F, 0.0F);
            level.addFreshEntity(arrow);
        }
        if (t == ARROWS + 62) {
            Arrow arrow = new Arrow(level, FILMED.get(1).getX(), FILMED.get(1).getY() + 4.0D, FILMED.get(1).getZ(), new ItemStack(Items.ARROW), null);
            arrow.setOwner(prey);
            arrow.shoot(0.0D, -1.0D, 0.0D, 1.5F, 0.0F);
            level.addFreshEntity(arrow);
        }
        if (t == NUCLEUS) {
            next(player, level, 0.0D, 2.0D, -5.0D);
            FILMED.add(jerry(level, I, -3.0D, FLOOR, 2.0D));
            FILMED.add(jerry(level, M, 3.0D, FLOOR, 2.0D));
            FILMED.add(jerry(level, A, 0.0D, FLOOR + 2.0D, 4.0D));
            prey.teleportTo(0.0D, FLOOR, 40.0D);
            for (int x = -1; x <= 1; x++) {
                ItemEntity item = new ItemEntity(level, x * 2.5D, FLOOR + 0.5D, 1.0D, nucleus(1), 0.0D, 0.0D, 0.0D);
                level.addFreshEntity(item);
            }
        }
        if (t == SHAKE_OFF) {
            prey.discard();
            next(player, level, 0.5D, 0.0D, -20.5D);
            player.setGameMode(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
            FILMED.add(jerry(level, I, -3.0D, FLOOR, -18.0D));
            FILMED.add(jerry(level, I, 3.0D, FLOOR, -18.0D));
            FILMED.add(jerry(level, M, 0.0D, FLOOR, -16.0D));
        }
        if (t > SHAKE_OFF) {
            player.setHealth(player.getMaxHealth());
            player.getFoodData().setFoodLevel(20);
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false));
            jumps = t > SHAKE_OFF + 160 && t < SHAKE_OFF + 215;
            swings = t > SHAKE_OFF + 290;
        }
        if (t > YOUNG) {
            film(level, player, t);
        }
        return t >= END || t > COUNT_UNTIL + 2 && Boolean.getBoolean("antarchy.jerrycount");
    }

    private static void film(ServerLevel level, ServerPlayer player, long t) {
        StringBuilder line = new StringBuilder();
        boolean real = t > SHAKE_OFF;
        boolean eating = t >= NUCLEUS && t < SHAKE_OFF;
        if (!real) {
            prey.setHealth(prey.getMaxHealth());
        }
        Vec3 sum = real ? player.position() : eating ? new Vec3(0.0D, FLOOR, 1.5D) : prey.position();
        int alive = 1;
        for (JerryEntity jerry : FILMED) {
            if (!jerry.isAlive()) {
                continue;
            }
            if (!real) {
                jerry.setHealth(jerry.getMaxHealth());
            }
            if (!eating) {
                jerry.setTarget(real ? player : prey);
            } else if (t == NUCLEUS + 120 && jerry.move() == JerryMove.SWALLOW) {
                jerry.hurt(level.damageSources().playerAttack(player), 1.0F);
            }
            line.append(jerry.getStage()).append(' ').append(jerry.host() != null ? "STUCK" : jerry.isPassenger() ? "RIDES" : jerry.move());
            if (jerry.caughtArrows() > 0) {
                line.append(" arrows ").append(jerry.caughtArrows());
            }
            line.append("; ");
            if (!eating && !real) {
                sum = sum.add(jerry.position());
                alive++;
            }
        }
        look = sum.scale(1.0D / alive).add(0.0D, 0.8D, 0.0D);
        if (real) {
            line.append(jumps ? "jumping " : swings ? "swinging " : "").append("speed ").append(String.format("%.3f", player.getSpeed()));
        }
        String now = line.toString();
        if (!now.equals(last)) {
            last = now;
            VfxScene.mark(t, now);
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
        if (mc.player.isSpectator()) {
            BossHarnessClient.lookAt(mc.player, look);
        } else {
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
            mc.options.keyJump.setDown(jumps);
            if (swings && t % 14 == 0) {
                mc.player.swing(InteractionHand.MAIN_HAND);
            }
        }
        if (t % 4 == 0) {
            BossHarnessClient.shootNow();
        }
    }

    private static final class Arena {
        private final Player kind;
        private final String pack;
        private final Vec3 middle;
        private final Villager victim;
        private final List<JerryEntity> jerrys = new ArrayList<>();
        private final Map<Integer, JerryMove> was = new HashMap<>();
        private final Map<Integer, Integer> since = new HashMap<>();
        private final Map<String, Integer> counts = new TreeMap<>();
        private final RandomSource random = RandomSource.create(7L);
        private final StringBuilder misses = new StringBuilder();
        private Vec3 lastDodge;
        private double heading;
        private int turnIn;

        private Arena(ServerLevel level, Player kind, JerryEntity.Stage[] pack, double x, double z) {
            this.kind = kind;
            this.pack = java.util.Arrays.toString(pack);
            this.middle = new Vec3(x, FLOOR, z);
            this.victim = villager(level, x, FLOOR, z);
            for (int i = 0; i < pack.length; i++) {
                double angle = i * 1.3D;
                this.jerrys.add(jerry(level, pack[i], x + Math.cos(angle) * 9.0D, FLOOR, z + Math.sin(angle) * 9.0D));
            }
        }

        private void tick() {
            if (this.victim.getHealth() < this.victim.getMaxHealth() && this.victim.getLastDamageSource() != null
                    && this.victim.getLastDamageSource().getEntity() instanceof JerryEntity jerry) {
                this.count("hit by " + jerry.getStage() + " " + (jerry.host() != null ? "STUCK" : jerry.move()));
            }
            this.victim.setHealth(this.victim.getMaxHealth());
            Vec3 dodge = null;
            int young = 0;
            int adults = 0;
            for (JerryEntity jerry : this.jerrys) {
                jerry.setTarget(this.victim);
                jerry.setHealth(jerry.getMaxHealth());
                JerryMove move = jerry.move();
                JerryMove before = this.was.put(jerry.getId(), move);
                if (this.kind == Player.RUNS && before != move && (before == JerryMove.DROP || before == JerryMove.POUNCE || before == JerryMove.LEAP)) {
                    Vec3 off = jerry.position().subtract(this.victim.position());
                    Vec3 along = new Vec3(Math.cos(this.heading), 0.0D, Math.sin(this.heading));
                    this.misses.append(String.format(" %s(%.1f ahead, %.1f side, %d ticks)", before, off.dot(along), off.x * along.z - off.z * along.x, this.since.get(jerry.getId())));
                }
                if (move != before) {
                    this.count("start " + jerry.getStage() + " " + move);
                    this.since.put(jerry.getId(), 0);
                }
                int age = this.since.merge(jerry.getId(), 1, Integer::sum);
                if (jerry.isPassenger()) {
                    this.count("ticks ridden");
                }
                if (move == JerryMove.NONE || move == JerryMove.TUMBLE) {
                    continue;
                }
                if (jerry.isAdultStage()) {
                    adults++;
                } else {
                    young++;
                }
                boolean out = move == JerryMove.LEAP || move == JerryMove.DROP || move == JerryMove.SNAP || move == JerryMove.POUNCE;
                if ((age > 11 || out) && move != JerryMove.SHAKE) {
                    Vec3 to = this.victim.position().subtract(jerry.position());
                    dodge = new Vec3(-to.z, 0.0D, to.x).normalize();
                }
            }
            this.counts.merge("most young at once", young, Math::max);
            this.counts.merge("most adults at once", adults, Math::max);
            this.walk(dodge);
        }

        private void walk(Vec3 found) {
            Vec3 dodge = found == null ? null : this.lastDodge == null ? found : this.lastDodge;
            this.lastDodge = dodge;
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
            float yaw = Mth.approachDegrees(this.victim.getYRot(), (float) Math.toDegrees(this.heading) - 90.0F, 12.0F);
            this.victim.setYRot(yaw);
            this.victim.setYHeadRot(yaw);
            this.victim.setYBodyRot(yaw);
        }

        private void count(String what) {
            this.counts.merge(what, 1, Integer::sum);
        }

        private void finish() {
            BossHarness.NOTES.add("90 seconds, player " + this.kind + ", " + this.pack + ": " + this.counts + this.misses);
        }
    }
}
