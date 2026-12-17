package com.craisinlord.antarchy.neoforge.client;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.AntarchyKeySpecs;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

@EventBusSubscriber(modid = Antarchy.MODID, value = Dist.CLIENT)
public final class AntarchyKeyBindings {
    private static final Map<AntarchyKeySpecs.Spec, KeyMapping> MAPPINGS = new LinkedHashMap<>();

    static {
        for (AntarchyKeySpecs.Spec spec : AntarchyKeySpecs.ALL) {
            MAPPINGS.put(spec, new KeyMapping(spec.name(), KeyConflictContext.IN_GAME, spec.type(), spec.defaultKey(), AntarchyKeySpecs.CATEGORY));
        }
    }

    public static final KeyMapping TIGERS_EYE_CAMOUFLAGE = MAPPINGS.get(AntarchyKeySpecs.TIGERS_EYE_CAMOUFLAGE);
    public static final KeyMapping ANT_COMMAND = MAPPINGS.get(AntarchyKeySpecs.ANT_COMMAND);
    public static final KeyMapping ANT_WAVE = MAPPINGS.get(AntarchyKeySpecs.ANT_WAVE);
    public static final KeyMapping PORTAL_GUN_ZOOM = MAPPINGS.get(AntarchyKeySpecs.PORTAL_GUN_ZOOM);
    public static final KeyMapping PORTAL_GUN_RESET = MAPPINGS.get(AntarchyKeySpecs.PORTAL_GUN_RESET);

    private AntarchyKeyBindings() {}

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        for (KeyMapping mapping : MAPPINGS.values()) {
            event.register(mapping);
        }
        AntarchyKeySpecs.bind(MAPPINGS::get);
    }

    public static boolean consumePortalGunZoomPressed() {
        return AntarchyKeySpecs.consume(PORTAL_GUN_ZOOM);
    }

    public static boolean isPortalGunResetDown() {
        return AntarchyKeySpecs.down(PORTAL_GUN_RESET) || AntarchyKeySpecs.consume(PORTAL_GUN_RESET);
    }
}
