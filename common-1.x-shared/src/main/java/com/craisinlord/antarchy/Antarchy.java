package com.craisinlord.antarchy;

import com.craisinlord.antarchy.content.AntarchyAnthologyHooks;
import com.craisinlord.antarchy.content.computer.AntarchyArchiveLocators;
import com.craisinlord.antarchy.content.migration.DimensionResetManager;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.util.AttributeRangeInit;
import com.craisinlord.antarchy.content.worldgen.VillagePoolAdditions;
import com.craisinlord.integrated_api.events.lifecycle.ServerGoingToStartEvent;
import net.minecraft.resources.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class Antarchy {
    public static final String MODID = "antarchy";
    public static final String MOD_VERSION = "2.0.0";
    public static final Logger LOGGER = LogManager.getLogger();
    public static volatile boolean physicalClient;

    public static void init() {
        AntarchyNetwork.verifyServerBound();
        AttributeRangeInit.apply();
        AntarchyArchiveLocators.register();
        AntarchyAnthologyHooks.register();
        ServerGoingToStartEvent.EVENT.addListener(Antarchy::serverAboutToStart);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    private static void serverAboutToStart(final ServerGoingToStartEvent event) {
        DimensionResetManager.onServerGoingToStart(event.getServer());
        VillagePoolAdditions.apply(event.getServer());
    }
}
