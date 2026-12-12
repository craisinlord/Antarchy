package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.antarchy.config.AntarchySettings;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

public final class AntzillaHordeVisit {
    private static final Set<UUID> LEFT_UNBEATEN = new HashSet<>();

    private AntzillaHordeVisit() {
    }

    @Nullable
    public static AntzillaEntity roll(ServerLevel level, BlockPos center) {
        if (level.random.nextDouble() >= AntarchySettings.antzillaHordeChance() || !AntzillaFeeding.hasRoom(level, center)) {
            return null;
        }
        return AntzillaEntity.summon(level, center, AntzillaEntity.Arrival.HORDE);
    }

    static void leftUnbeaten(AntzillaEntity antzilla) {
        LEFT_UNBEATEN.add(antzilla.getUUID());
    }

    public static boolean wentBackUnder(UUID id) {
        return LEFT_UNBEATEN.remove(id);
    }

    public static int timeoutTicks() {
        return AntarchySettings.antzillaHordeTimeoutTicks();
    }
}
