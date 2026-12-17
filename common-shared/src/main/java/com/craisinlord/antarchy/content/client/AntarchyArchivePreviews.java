package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.nightmare.NightmareEntity;
import com.craisinlord.antos.api.client.archive.ArchiveEntityPreviewRegistry;

public final class AntarchyArchivePreviews {
    private AntarchyArchivePreviews() {}

    public static void register() {
        ArchiveEntityPreviewRegistry.register(Antarchy.id("nightmare"), entity -> {
            if (entity instanceof NightmareEntity nightmare) nightmare.setArchivePreviewFlying();
        });
    }
}
