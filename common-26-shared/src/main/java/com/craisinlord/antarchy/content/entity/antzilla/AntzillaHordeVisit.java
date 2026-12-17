package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.horde.CavarynHordeManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

public final class AntzillaHordeVisit {
    private AntzillaHordeVisit() {
    }

    @Nullable
    public static AntzillaEntity roll(ServerLevel level, BlockPos center) {
        if (level.getRandom().nextDouble() >= AntarchySettings.antzillaHordeChance() || !AntzillaFeeding.hasRoom(level, center)) {
            return null;
        }
        return AntzillaEntity.summon(level, center, AntzillaEntity.Arrival.HORDE);
    }

    static void leftUnbeaten(AntzillaEntity antzilla) {
        if (antzilla.level() instanceof ServerLevel level) {
            CavarynHordeManager.herculesLeft(level, antzilla.getUUID());
        }
    }

    public static int timeoutTicks() {
        return AntarchySettings.antzillaHordeTimeoutTicks();
    }
}
