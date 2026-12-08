package com.craisinlord.antarchy.neoforge;

import com.craisinlord.antarchy.config.AntarchyConfigCatalog.Section;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class AntarchyToolsConfig {
    public static final ModConfigSpec SPEC = AntarchyConfigModuleNeoforge.buildSpec(Section.TOOLS);

    private AntarchyToolsConfig() {}
}
