package com.craisinlord.antarchy.neoforge;

import com.craisinlord.antarchy.config.AntarchyConfigCatalog.Section;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class AntarchyMobsConfig {
    public static final ModConfigSpec SPEC = AntarchyConfigModuleNeoforge.buildSpec(Section.MOBS);

    private AntarchyMobsConfig() {}
}
