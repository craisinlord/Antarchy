package com.craisinlord.antarchy.neoforge;

import com.craisinlord.antarchy.config.AntarchyConfigCatalog.Section;
import com.craisinlord.antarchy.config.AntarchyOptions;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class AntarchyMiscConfig {
    public static final ModConfigSpec SPEC = AntarchyConfigModuleNeoforge.buildSpec(Section.MISC);

    private AntarchyMiscConfig() {}

    public static boolean permanentPortalsEnabled() {
        return AntarchyOptions.PERMANENT_PORTALS_ENABLED.get();
    }

    public static boolean permanentPortalsFlintAndSteelEnabled() {
        return AntarchyOptions.PERMANENT_PORTALS_FLINT_AND_STEEL_ENABLED.get();
    }

    public static boolean elythiaPortalEnabled() {
        return AntarchyOptions.ELYTHIA_PORTAL_ENABLED.get();
    }

    public static boolean thoraxisPortalEnabled() {
        return AntarchyOptions.THORAXIS_PORTAL_ENABLED.get();
    }

    public static boolean cavarynPortalEnabled() {
        return AntarchyOptions.CAVARYN_PORTAL_ENABLED.get();
    }

    public static boolean portalGunCanFireThroughGlass() {
        return AntarchyOptions.PORTAL_GUN_CAN_FIRE_THROUGH_GLASS.get();
    }

    public static boolean portalGunCanFireThroughLiquid() {
        return AntarchyOptions.PORTAL_GUN_CAN_FIRE_THROUGH_LIQUID.get();
    }

    public static boolean portalGunCanPortalsResizeWhenCreated() {
        return AntarchyOptions.PORTAL_GUN_CAN_PORTALS_RESIZE_WHEN_CREATED.get();
    }

    public static boolean portalGunCanPortalProjectilesChunkload() {
        return AntarchyOptions.PORTAL_GUN_CAN_PORTAL_PROJECTILES_CHUNKLOAD.get();
    }

    public static boolean portalGunCanPortalsChunkload() {
        return AntarchyOptions.PORTAL_GUN_CAN_PORTALS_CHUNKLOAD.get();
    }

    public static boolean portalGunSeeThroughPortals() {
        return AntarchyOptions.PORTAL_GUN_SEE_THROUGH_PORTALS.get();
    }

    public static boolean portalGunFancyPortals() {
        return AntarchyOptions.PORTAL_GUN_FANCY_PORTALS.get();
    }

    public static int portalGunMaxShootDistance() {
        return AntarchyOptions.PORTAL_GUN_MAX_SHOOT_DISTANCE.get();
    }

    public static double portalGunMinFloorExitSpeed() {
        return AntarchyOptions.PORTAL_GUN_MIN_FLOOR_EXIT_SPEED.get();
    }

    public static int portalGunMaxLiveViews() {
        return AntarchyOptions.PORTAL_GUN_MAX_LIVE_VIEWS.get();
    }

    public static double portalGunMaxExitSpeed() {
        return AntarchyOptions.PORTAL_GUN_MAX_EXIT_SPEED.get();
    }

    public static boolean portalGunMoonPullsBlocks() {
        return AntarchyOptions.PORTAL_GUN_MOON_PULLS_BLOCKS.get();
    }

    public static int portalGunMoonPortalSeconds() {
        return AntarchyOptions.PORTAL_GUN_MOON_PORTAL_SECONDS.get();
    }

    public static int portalGunMoonBlockCap() {
        return AntarchyOptions.PORTAL_GUN_MOON_BLOCK_CAP.get();
    }
}
