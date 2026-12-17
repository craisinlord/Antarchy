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

    public static boolean whipStopsAttack(Player player, Entity target) {
        if (!(target instanceof LivingEntity) || !isWhipTethered(player)) {
            return false;
        }
        if (ScorpionWhipTetherManager.isTetheredTo(player, target)) {
            player.resetAttackStrengthTicker();
        }
        return true;
    }

    public static boolean whipStopsBlockHit(Player player) {
        return isWhipTethered(player);
    }

    public static boolean pullWhip(Player player) {
        return isWhipTethered(player) && ScorpionWhipTetherManager.pullAndDetach((ServerPlayer) player);
    }

    private static boolean isWhipTethered(Player player) {
        return player instanceof ServerPlayer
                && player.getMainHandItem().getItem() instanceof ScorpionWhipItem
                && ScorpionWhipTetherManager.hasTether(player);
    }
}
