package com.craisinlord.antarchy.content.entity.royal;

import java.util.UUID;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.jetbrains.annotations.Nullable;

final class RoyalScaling {
    private static final UUID PLAYERS = UUID.fromString("6f0d8a52-3c1b-4e0f-9a57-2b8e4d71c936");

    private RoyalScaling() {
    }

    static void set(@Nullable AttributeInstance attribute, double amount) {
        if (attribute == null) {
            return;
        }
        attribute.removeModifier(PLAYERS);
        if (amount > 0.0D) {
            attribute.addPermanentModifier(new AttributeModifier(PLAYERS, "antarchy:royal_players", amount, AttributeModifier.Operation.MULTIPLY_BASE));
        }
    }

    static double amount(AttributeInstance attribute) {
        AttributeModifier modifier = attribute.getModifier(PLAYERS);
        return modifier == null ? 0.0D : modifier.getAmount();
    }
}
