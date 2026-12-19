package com.craisinlord.antarchy.neoforge.dev;

import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.RollyPollyEntity;
import com.craisinlord.antarchy.content.entity.rolly.RollyState;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class RollyScene {
    static final String NAME = "rolly";
    private static final int FLOOR = 160;
    private static final int PUNT = 40;
    private static final int FIGHT = PUNT + 340;
    private static final int FARM = FIGHT + 700;
    private static final int SCATTER = FARM + 700;
    private static final int JOYRIDE = SCATTER + 360;
    private static final int CEILING = JOYRIDE + 1300;
    private static final int END = CEILING + 200;

    private static final List<Mob> MADE = new ArrayList<>();
    private static RollyPollyEntity star;
    private static String last = "";
    private static int hurtFoes;
    private static float foeHealth;
    private static int playerHits;
    private static volatile Vec3 look = new Vec3(0.0D, FLOOR, 8.0D);
    private static volatile boolean filming;

    private RollyScene() {
    }

    static boolean on() {
        return NAME.equals(System.getProperty(BossHarness.PROPERTY));
    }

    private static void fill(ServerLevel level, int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        for (BlockPos pos : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1)) {
            level.setBlock(pos, state, 2);
        }
    }

    static void setUp(ServerLevel level, ServerPlayer player) {
        fill(level, -40, FLOOR - 1, -20, 40, FLOOR - 1, 60, Blocks.GRASS_BLOCK.defaultBlockState());
        fill(level, -8, FLOOR, 24, 8, FLOOR + 3, 24, Blocks.STONE_BRICKS.defaultBlockState());
        player.setGameMode(GameType.SURVIVAL);
        player.teleportTo(level, 0.5D, FLOOR, 0.5D, 0.0F, 20.0F);
        level.setDayTime(6000L);
    }

    @SuppressWarnings("unchecked")
    private static <T extends Mob> T spawn(ServerLevel level, String id, double x, double y, double z) {
        T mob = (T) BuiltInRegistries.ENTITY_TYPE.get(id.indexOf(':') < 0 ? Antarchy.id(id) : net.minecraft.resources.ResourceLocation.parse(id)).create(level);
        mob.moveTo(x, y, z, 180.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.COMMAND, null);
        mob.setPersistenceRequired();
        level.addFreshEntity(mob);
        MADE.add(mob);
        return mob;
    }

    private static RollyPollyEntity rolly(ServerLevel level, ServerPlayer owner, double x, double y, double z) {
        RollyPollyEntity rolly = spawn(level, "rolly_polly", x, y, z);
        if (owner != null) {
            rolly.setTame(true, true);
            rolly.setOwnerUUID(owner.getUUID());
        }
        return rolly;
    }

    private static void clear() {
        MADE.forEach(Entity::discard);
        MADE.clear();
        star = null;
        last = "";
        hurtFoes = 0;
        foeHealth = 0.0F;
        playerHits = 0;
    }

    private static void at(ServerPlayer player, double x, double y, double z, float yaw) {
        player.teleportTo(player.serverLevel(), x, y, z, yaw, 20.0F);
    }

    private static void hill(ServerLevel level) {
        for (int i = 0; i < 5; i++) {
            fill(level, -6, FLOOR + i, 8 + 2 * i, 6, FLOOR + i, 22, Blocks.GRASS_BLOCK.defaultBlockState());
        }
    }

    static boolean server(ServerLevel level, ServerPlayer player, long t) {
        player.getFoodData().setFoodLevel(20);
        if (t == PUNT) {
            filming = true;
            star = rolly(level, player, 0.5D, FLOOR, 3.5D);
            for (int i = 0; i < 3; i++) {
                Mob husk = spawn(level, "minecraft:husk", 0.1D + i * 0.9D, FLOOR, 9.0D + i * 2.0D);
                husk.setNoAi(i == 2);
            }
            look = new Vec3(0.5D, FLOOR, 8.0D);
        }
        if (t == PUNT + 20) {
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            note(t, "click: " + star.mobInteract(player, InteractionHand.MAIN_HAND) + " parked " + star.roll().isParked());
        }
        if (t == PUNT + 60 || t == PUNT + 240) {
            at(player, star.getX(), FLOOR, star.getZ() - 2.0D, 0.0F);
            player.setYRot(0.0F);
            player.setSprinting(t > PUNT + 100);
            float health = star.getHealth();
            player.attack(star);
            player.setSprinting(false);
            note(t, "punt, lost " + (health - star.getHealth()) + " health");
        }
        if (t == FIGHT) {
            clear();
            at(player, 0.5D, FLOOR, 0.5D, 0.0F);
            star = rolly(level, player, 2.5D, FLOOR, 1.5D);
            foe(level, "crawling_blight", -6.0D, 12.0D);
            foe(level, "crawling_blight", 5.0D, 13.0D);
            foe(level, "minecraft:zombie", 0.0D, 12.0D).setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(net.minecraft.world.item.Items.LEATHER_HELMET));
        }
        if (t == FARM) {
            clear();
            fill(level, -5, FLOOR - 1, 5, 5, FLOOR - 1, 11, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
            fill(level, -5, FLOOR - 1, 8, 5, FLOOR - 1, 8, Blocks.WATER.defaultBlockState());
            fill(level, -5, FLOOR, 5, 5, FLOOR, 7, Blocks.WHEAT.defaultBlockState());
            fill(level, -5, FLOOR, 9, 5, FLOOR, 11, Blocks.CARROTS.defaultBlockState());
            level.setBlock(new BlockPos(-7, FLOOR, 4), Blocks.COMPOSTER.defaultBlockState().setValue(ComposterBlock.LEVEL, 8), 3);
            at(player, 0.5D, FLOOR + 3.0D, 0.5D, 0.0F);
            fill(level, 0, FLOOR + 2, 0, 0, FLOOR + 2, 0, Blocks.GLASS.defaultBlockState());
            star = rolly(level, player, -4.5D, FLOOR, 2.5D);
            look = new Vec3(0.0D, FLOOR, 7.0D);
        }
        if (t == SCATTER) {
            clear();
            note(t, "farmland left " + count(level, Blocks.FARMLAND.defaultBlockState()) + " of 66");
            fill(level, -8, FLOOR, 0, 8, FLOOR + 2, 12, Blocks.AIR.defaultBlockState());
            fill(level, -5, FLOOR - 1, 5, 5, FLOOR - 1, 11, Blocks.GRASS_BLOCK.defaultBlockState());
            hill(level);
            for (int i = 0; i < 6; i++) {
                RollyPollyEntity wild = rolly(level, null, -3.0D + i * 1.2D, FLOOR + 5.0D, 17.0D + i % 2 * 1.5D);
                if (i % 3 == 2) {
                    wild.setAge(-24000);
                }
                star = i == 0 ? wild : star;
            }
            at(player, 0.5D, FLOOR + 5.0D, 20.5D, 180.0F);
        }
        if (t == SCATTER + 60) {
            star.hurt(level.damageSources().playerAttack(player), 1.0F);
            note(t, "hit a wild one");
        }
        if (t == JOYRIDE) {
            clear();
            at(player, 14.5D, FLOOR, 2.5D, 0.0F);
            star = rolly(level, null, 0.5D, FLOOR, 4.5D);
            rolly(level, null, 2.0D, FLOOR, 3.5D).setAge(-24000);
            rolly(level, null, -1.0D, FLOOR, 3.5D).setAge(-24000);
            rolly(level, null, 1.0D, FLOOR, 2.0D).setAge(-24000);
            level.getServer().tickRateManager().setTickRate(40.0F);
        }
        if (t == CEILING) {
            level.getServer().tickRateManager().setTickRate(20.0F);
            clear();
            fill(level, -6, FLOOR, 8, 6, FLOOR + 5, 22, Blocks.AIR.defaultBlockState());
            fill(level, -8, FLOOR + 5, 0, 8, FLOOR + 5, 23, Blocks.DEEPSLATE.defaultBlockState());
            at(player, 0.5D, FLOOR, 4.5D, 0.0F);
            star = rolly(level, player, 0.5D, FLOOR + 5.0D, 8.5D);
            GravityApi.setGravityDirection(star, GravityDirection.UP);
        }
        if (t == CEILING + 30) {
            star.roll().togglePark();
        }
        if (t == CEILING + 70) {
            at(player, 0.5D, FLOOR + 2.0D, star.getZ() - 2.0D, 0.0F);
            player.attack(star);
            note(t, "punt on the ceiling");
        }
        if (t > PUNT) {
            watch(level, player, t);
        }
        return t >= END;
    }

    private static Mob foe(ServerLevel level, String id, double x, double z) {
        Mob foe = spawn(level, id, x, FLOOR, z);
        foeHealth += foe.getHealth();
        return foe;
    }

    private static int count(ServerLevel level, BlockState like) {
        int found = 0;
        for (BlockPos pos : BlockPos.betweenClosed(-5, FLOOR - 1, 5, 5, FLOOR - 1, 11)) {
            found += level.getBlockState(pos).is(like.getBlock()) ? 1 : 0;
        }
        return found;
    }

    private static void note(long t, String text) {
        VfxScene.mark(t, text);
        BossHarness.LOG.info("ROLLY {} {}", t, text);
    }

    private static void watch(ServerLevel level, ServerPlayer player, long t) {
        if (player.getHealth() < player.getMaxHealth() - 0.01F) {
            playerHits++;
        }
        player.setHealth(player.getMaxHealth());
        if (star == null) {
            return;
        }
        if (t < FARM || t >= SCATTER) {
            look = star.position().add(0.0D, 0.4D, 0.0D);
        }
        StringBuilder line = new StringBuilder();
        line.append(star.rollState());
        if (t > FIGHT && t < FARM) {
            float now = 0.0F;
            int alive = 0;
            for (Mob mob : MADE) {
                if (mob != star && mob.isAlive()) {
                    if (mob.getTarget() == null) {
                        mob.setTarget(player);
                    }
                    now += mob.getHealth();
                    alive++;
                }
            }
            if (now < foeHealth - 0.01F) {
                hurtFoes++;
                note(t, String.format(Locale.ROOT, "foes lost %.1f, %d left with %.1f, player hit %d times", foeHealth - now, alive, now, playerHits));
            }
            foeHealth = now;
        }
        if (t > FARM && t < SCATTER) {
            int grown = 0;
            for (BlockPos pos : BlockPos.betweenClosed(-5, FLOOR, 5, 5, FLOOR, 11)) {
                BlockState state = level.getBlockState(pos);
                grown += state.getBlock() instanceof CropBlock crop && crop.getAge(state) > 0 ? 1 : 0;
            }
            line.append(" scraps ").append(star.roll().scraps()).append(" grown ").append(grown);
        }
        if (t > SCATTER && t < CEILING) {
            for (Mob mob : MADE) {
                if (mob instanceof RollyPollyEntity other && other != star) {
                    line.append(' ').append(other.rollState().name(), 0, 2);
                }
            }
        }
        String now = line.toString();
        boolean rolling = star.rollState() == RollyState.BALL && star.roll().speed() > 0.5D && t % 5 == 0;
        if (!now.equals(last) || rolling) {
            last = now;
            note(t, String.format(Locale.ROOT, "%s at %.1f %.2f %.1f, %.1f b/s, target %s", now, star.getX(), star.getY() - FLOOR, star.getZ(), star.roll().speed(),
                    star.getTarget() == null ? "-" : star.getTarget().getType().toShortString()));
        }
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(new BlockPos(0, FLOOR, 10)).inflate(60.0D), mob -> !MADE.contains(mob))) {
            mob.discard();
        }
    }

    static void client(Minecraft mc, long t, boolean first) {
        if (first) {
            mc.options.hideGui = true;
            mc.options.gamma().set(1.0D);
            mc.options.fov().set(70);
        }
        if (mc.player == null || !filming) {
            return;
        }
        if (t % 4 == 0) {
            BossHarnessClient.lookAt(mc.player, look);
            BossHarnessClient.shootNow();
        }
    }
}
