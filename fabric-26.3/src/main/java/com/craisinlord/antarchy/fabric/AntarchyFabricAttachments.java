package com.craisinlord.antarchy.fabric;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.util.SyncedEntityFlags;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.Entity;

public final class AntarchyFabricAttachments {
    public static final AttachmentType<Boolean> KNEELING = flag("kneeling");
    public static final AttachmentType<Boolean> ON_ANTIMETAL_RAIL = flag("on_antimetal_rail");
    public static final AttachmentType<Long> DREAD_BED_BUG_NEXT_SPAWN =
            AttachmentRegistry.createPersistent(Antarchy.id("dread_bed_bug_next_spawn"), Codec.LONG);

    private AntarchyFabricAttachments() {
    }

    private static AttachmentType<Boolean> flag(String name) {
        return AttachmentRegistry.<Boolean>create(
                Antarchy.id(name),
                builder -> builder.initializer(() -> Boolean.FALSE).syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all())
        );
    }

    private static AttachmentType<Boolean> type(SyncedEntityFlags.Flag flag) {
        return switch (flag) {
            case KNEELING -> KNEELING;
            case ON_ANTIMETAL_RAIL -> ON_ANTIMETAL_RAIL;
        };
    }

    public static void register() {
        SyncedEntityFlags.bind(new SyncedEntityFlags.Backend() {
            @Override
            public boolean get(Entity entity, SyncedEntityFlags.Flag flag) {
                return entity.getAttachedOrElse(type(flag), Boolean.FALSE);
            }

            @Override
            public void set(Entity entity, SyncedEntityFlags.Flag flag, boolean value) {
                entity.setAttached(type(flag), value);
            }
        });
    }
}
