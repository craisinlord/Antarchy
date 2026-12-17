package com.craisinlord.antarchy.content.rules;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.entity.BedBugEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;

public final class DreadSleepRules {
    private static final int BED_BUG_COOLDOWN_TICKS = 6000;

    private DreadSleepRules() {
    }

    public static boolean preventsSleep(Player player) {
        return player.hasEffect(AntarchyObjects.DREAD.get());
    }

    public static long refuseSleep(ServerLevel level, Player player, BlockPos bedPos, long nextSpawnTime) {
        player.sendOverlayMessage(Component.translatable("message.antarchy.dread_too_scared_to_sleep"));

        long gameTime = level.getGameTime();
        if (nextSpawnTime > gameTime) {
            return nextSpawnTime;
        }
        BedBugEntity bedBug = AntarchyObjects.BED_BUG.get().create(level, EntitySpawnReason.EVENT);
        if (bedBug == null) {
            return nextSpawnTime;
        }
        bedBug.snapTo(bedPos.getX() + 0.5D, bedPos.getY() + 0.5D, bedPos.getZ() + 0.5D,
                level.getRandom().nextFloat() * 360.0F, 0.0F);
        bedBug.finalizeSpawn(level, level.getCurrentDifficultyAt(bedPos), EntitySpawnReason.EVENT, null);
        level.addFreshEntity(bedBug);
        return gameTime + BED_BUG_COOLDOWN_TICKS;
    }
}
