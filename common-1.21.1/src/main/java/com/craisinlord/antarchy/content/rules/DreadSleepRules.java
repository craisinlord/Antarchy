package com.craisinlord.antarchy.content.rules;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.entity.BedBugEntity;
import java.util.function.LongConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;

public final class DreadSleepRules {
    public static final String NEXT_BED_BUG_KEY = Antarchy.MODID + ":dread_bed_bug_next_spawn";
    private static final int BED_BUG_COOLDOWN_TICKS = 6000;

    private DreadSleepRules() {
    }

    public static boolean preventsSleep(Player player) {
        return player.hasEffect(AntarchyObjects.DREAD.get());
    }

    public static void onSleepRefused(ServerLevel level, Player player, BlockPos bedPos, long nextBedBugTime, LongConsumer saveNextBedBugTime) {
        player.displayClientMessage(Component.translatable("message.antarchy.dread_too_scared_to_sleep"), true);

        long gameTime = level.getGameTime();
        if (nextBedBugTime > gameTime) {
            return;
        }
        BedBugEntity bedBug = AntarchyObjects.BED_BUG.get().create(level);
        if (bedBug == null) {
            return;
        }

        saveNextBedBugTime.accept(gameTime + BED_BUG_COOLDOWN_TICKS);
        bedBug.moveTo(bedPos.getX() + 0.5D, bedPos.getY() + 0.5D, bedPos.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
        bedBug.finalizeSpawn(level, level.getCurrentDifficultyAt(bedPos), MobSpawnType.EVENT, null);
        level.addFreshEntity(bedBug);
    }
}
