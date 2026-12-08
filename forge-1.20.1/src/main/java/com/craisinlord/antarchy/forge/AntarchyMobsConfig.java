package com.craisinlord.antarchy.forge;

import com.craisinlord.antarchy.config.AntarchyConfigCatalog.Section;
import net.minecraftforge.common.ForgeConfigSpec;

public final class AntarchyMobsConfig {
    public static final ForgeConfigSpec SPEC = AntarchyConfigModuleForge.buildSpec(Section.MOBS);

    private AntarchyMobsConfig() {}
}
