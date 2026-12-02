package com.craisinlord.antarchy.content.block.ultimatetrial;

import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public interface UltimatePlayerDetector {
    UltimatePlayerDetector NO_CREATIVE_PLAYERS = (level, blockPos, range, requireSight) -> players(level,
            player -> player.blockPosition().closerThan(blockPos, range) && !player.isCreative() && !player.isSpectator())
            .stream()
            .filter(player -> !requireSight || inLineOfSight(level, blockPos.getCenter(), player.getEyePosition()))
            .map(Entity::getUUID)
            .toList();
    UltimatePlayerDetector INCLUDING_CREATIVE_PLAYERS = (level, blockPos, range, requireSight) -> players(level,
            player -> player.blockPosition().closerThan(blockPos, range) && !player.isSpectator())
            .stream()
            .filter(player -> !requireSight || inLineOfSight(level, blockPos.getCenter(), player.getEyePosition()))
            .map(Entity::getUUID)
            .toList();

    List<UUID> detect(ServerLevel level, BlockPos pos, double range, boolean requireLineOfSight);

    private static List<? extends Player> players(ServerLevel level, Predicate<? super Player> predicate) {
        return level.getPlayers(predicate);
    }

    static boolean inLineOfSight(Level level, Vec3 target, Vec3 from) {
        BlockHitResult hit = level.clip(new ClipContext(from, target, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, null));
        return hit.getBlockPos().equals(BlockPos.containing(target)) || hit.getType() == HitResult.Type.MISS;
    }
}
