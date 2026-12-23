package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.antarchy.Antarchy;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.jetbrains.annotations.Nullable;

final class RoyalScaling {
    private static final ResourceLocation PLAYERS = Antarchy.id("royal_players");

    private RoyalScaling() {
    }

    static void set(@Nullable AttributeInstance attribute, double amount) {
        if (attribute == null) {
            return;
        }
        attribute.removeModifier(PLAYERS);
        if (amount > 0.0D) {
            attribute.addPermanentModifier(new AttributeModifier(PLAYERS, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    static double amount(AttributeInstance attribute) {
        AttributeModifier modifier = attribute.getModifier(PLAYERS);
        return modifier == null ? 0.0D : modifier.amount();
    }
}
