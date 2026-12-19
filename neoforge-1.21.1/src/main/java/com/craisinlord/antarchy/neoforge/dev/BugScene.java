package com.craisinlord.antarchy.neoforge.dev;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.SpitBugEntity;
import com.craisinlord.antarchy.content.entity.SpringbugEntity;
import com.craisinlord.antarchy.content.entity.bug.SpringbugState;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class BugScene {
    static final String NAME = "bugs";
    private static final int HALF = 12;
    private static final int HEIGHT = 9;
    private static final int TOPPLES_FROM = 500;
    private static final int END = 1500;
    private static final BlockPos MIDDLE = new BlockPos(0, 160, 0);

    private static SpringbugEntity spring;
    private static SpitBugEntity spit;
    private static Villager prey;
    private static String last = "";
    private static SpringbugState was;

    private BugScene() {
    }

    static boolean on() {
        return NAME.equals(System.getProperty(BossHarness.PROPERTY));
    }

    static void setUp(ServerLevel level, ServerPlayer player) {
        for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-HALF - 1, -1, -HALF - 1), MIDDLE.offset(HALF + 1, HEIGHT, HALF + 1))) {
            int x = Math.abs(pos.getX());
            int z = Math.abs(pos.getZ());
            int y = pos.getY() - MIDDLE.getY();
            boolean lamp = (y == HEIGHT || y < 0) && x % 6 == 3 && z % 6 == 3;
            BlockState block = lamp ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.STONE.defaultBlockState();
            level.setBlock(pos, y < 0 || y == HEIGHT || x > HALF || z > HALF ? block : Blocks.AIR.defaultBlockState(), 2);
        }
        player.setGameMode(GameType.SPECTATOR);
        player.teleportTo(level, 0.5D - HALF + 1.5D, MIDDLE.getY() + 2.5D, 0.5D - HALF + 1.5D, -45.0F, 0.0F);
    }

    private static <T extends Mob> T add(ServerLevel level, T mob, double x, double z) {
        mob.moveTo(x, MIDDLE.getY(), z, 0.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.COMMAND, null);
        mob.setPersistenceRequired();
        level.addFreshEntity(mob);
        return mob;
    }

    static boolean server(ServerLevel level, ServerPlayer player, long t) {
        if (t == 40) {
            spring = add(level, (SpringbugEntity) BuiltInRegistries.ENTITY_TYPE.get(Antarchy.id("springbug")).create(level), 6.0D, 4.0D);
            spit = add(level, (SpitBugEntity) BuiltInRegistries.ENTITY_TYPE.get(Antarchy.id("spit_bug")).create(level), 8.0D, -5.0D);
            prey = add(level, EntityType.VILLAGER.create(level), 0.0D, 0.0D);
            prey.setNoAi(true);
        }
        if (t <= 40 || spring == null) {
            return false;
        }
        prey.setHealth(prey.getMaxHealth());
        prey.clearFire();
        if (!prey.isPassenger()) {
            double turn = t / 160 * 1.1D;
            prey.teleportTo(Math.cos(turn) * 3.0D, MIDDLE.getY(), Math.sin(turn) * 3.0D);
        }
        spring.setHealth(spring.getMaxHealth());
        spit.setHealth(spit.getMaxHealth());
        spring.setTarget(prey);
        spit.setTarget(prey);
        if (t > TOPPLES_FROM && spring.state() == SpringbugState.AIR && was == SpringbugState.AIR && spring.fight().attacking()) {
            spring.hurt(level.damageSources().playerAttack(player), 1.0F);
        }
        was = spring.state();
        String now = "springbug " + spring.state() + " " + spring.surface() + (spring.isVehicle() ? " holds " + spring.getFirstPassenger().getType().toShortString() : "") + ", spit bug " + spit.state();
        if (!now.equals(last)) {
            last = now;
            VfxScene.mark(t, now);
        }
        return t >= END;
    }

    static void client(Minecraft mc, long t, boolean first) {
        if (first) {
            mc.options.hideGui = true;
            mc.options.gamma().set(1.0D);
        }
        if (mc.player == null || t < 40) {
            return;
        }
        BossHarnessClient.lookAt(mc.player, new Vec3(1.0D, MIDDLE.getY() + 3.2D, 1.0D));
        if (t % 4 == 0) {
            BossHarnessClient.shootNow();
        }
    }
}
