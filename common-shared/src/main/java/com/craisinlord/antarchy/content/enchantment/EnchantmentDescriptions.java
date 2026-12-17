package com.craisinlord.antarchy.content.enchantment;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class EnchantmentDescriptions {
    private static final String PREFIX = "enchantment.antarchy.";

    private EnchantmentDescriptions() {
    }

    public static List<Component> describe(List<Component> tooltip) {
        List<Component> described = new ArrayList<>();
        for (Component line : tooltip) {
            described.add(line);
            if (line.getContents() instanceof TranslatableContents name && name.getKey().startsWith(PREFIX)) {
                String description = name.getKey() + ".tooltip";
                if (Language.getInstance().has(description)) {
                    described.add(Component.literal(" ").append(Component.translatable(description))
                            .withStyle(ChatFormatting.DARK_GRAY));
                }
            }
        }
        return described;
    }
}
