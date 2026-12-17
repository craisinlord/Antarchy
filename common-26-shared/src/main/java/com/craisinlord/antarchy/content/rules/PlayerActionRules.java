package com.craisinlord.antarchy.content.rules;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.item.ScorpionWhipItem;
import com.craisinlord.antarchy.content.item.ScorpionWhipTetherManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class PlayerActionRules {
    private PlayerActionRules() {
    }

    public static boolean isParalyzed(Player player) {
        return player.hasEffect(AntarchyObjects.PARALYZED_EFFECT.get());
    }

    public static boolean whipBlocksAttack(Player player, Entity target) {
        if (!(target instanceof LivingEntity living) || !(player instanceof ServerPlayer serverPlayer) || !holdsTetheredWhip(player)) {
            return false;
        }
        if (ScorpionWhipTetherManager.isTetheredTo(serverPlayer, living)) {
            serverPlayer.resetAttackStrengthTicker();
        }
        return true;
    }

    public static boolean whipBlocksLeftClick(Player player) {
        return holdsTetheredWhip(player);
    }

    public static boolean whipPullsOnRightClick(Player player) {
        return holdsTetheredWhip(player) && ScorpionWhipTetherManager.pullAndDetach((ServerPlayer) player);
    }

    private static boolean holdsTetheredWhip(Player player) {
        return player instanceof ServerPlayer serverPlayer
                && player.getMainHandItem().getItem() instanceof ScorpionWhipItem
                && ScorpionWhipTetherManager.hasTether(serverPlayer);
    }
}
