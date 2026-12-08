package com.craisinlord.antarchy.forge;

import com.craisinlord.antarchy.config.AntarchyConfigCatalog.Section;
import net.minecraftforge.common.ForgeConfigSpec;

public final class AntarchyToolsConfig {
    public static final ForgeConfigSpec SPEC = AntarchyConfigModuleForge.buildSpec(Section.TOOLS);

    private AntarchyToolsConfig() {}
}
