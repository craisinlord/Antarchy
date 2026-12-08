package com.craisinlord.antarchy.neoforge.network;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.item.SpringyBootsHelper;
import com.craisinlord.antarchy.content.item.SpringyBootsItem;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

@EventBusSubscriber(modid = Antarchy.MODID)
public final class SpringyBootsNetworking {
    private SpringyBootsNetworking() {
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!SpringyBootsItem.isWearingSpringyBoots(player)) {
            return;
        }
        long protectionUntil = player.getPersistentData().getLongOr(SpringyBootsHelper.FALL_PROTECTION_NBT_KEY, 0L);
        if (player.level().getGameTime() < protectionUntil) {
            event.setDamageMultiplier(event.getDamageMultiplier() * 0.25F);
        }
    }
}
