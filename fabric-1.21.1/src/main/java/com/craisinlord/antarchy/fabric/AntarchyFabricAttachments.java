package com.craisinlord.antarchy.fabric;

import com.craisinlord.antarchy.content.rules.DreadSleepRules;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.resources.ResourceLocation;

public final class AntarchyFabricAttachments {
    public static final AttachmentType<Long> NEXT_BED_BUG =
            AttachmentRegistry.createPersistent(ResourceLocation.parse(DreadSleepRules.NEXT_BED_BUG_KEY), Codec.LONG);

    private AntarchyFabricAttachments() {
    }

    public static void init() {
    }
}
