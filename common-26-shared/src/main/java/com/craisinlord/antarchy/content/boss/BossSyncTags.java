package com.craisinlord.antarchy.content.boss;

import com.craisinlord.antarchy.Antarchy;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;

public final class BossSyncTags {
    private BossSyncTags() {
    }

    public static String encode(CompoundTag tag) {
        return tag.toString();
    }

    public static CompoundTag decode(String value) {
        if (value.isEmpty()) {
            return new CompoundTag();
        }
        try {
            return TagParser.parseCompoundFully(value);
        } catch (CommandSyntaxException exception) {
            Antarchy.LOGGER.warn("Could not read synced boss data {}", value, exception);
            return new CompoundTag();
        }
    }
}
