package com.craisinlord.antarchy.fabric.client;

import com.craisinlord.antarchy.content.client.AntarchyKeySpecs;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;

public final class AntarchyKeyBindings {
    private static final Map<AntarchyKeySpecs.Spec, KeyMapping> MAPPINGS = new LinkedHashMap<>();

    static {
        for (AntarchyKeySpecs.Spec spec : AntarchyKeySpecs.ALL) {
            MAPPINGS.put(spec, new KeyMapping(spec.name(), spec.type(), spec.defaultKey(), AntarchyKeySpecs.CATEGORY));
        }
    }

    public static final KeyMapping TIGERS_EYE_CAMOUFLAGE = MAPPINGS.get(AntarchyKeySpecs.TIGERS_EYE_CAMOUFLAGE);
    public static final KeyMapping ANT_COMMAND = MAPPINGS.get(AntarchyKeySpecs.ANT_COMMAND);
    public static final KeyMapping ANT_WAVE = MAPPINGS.get(AntarchyKeySpecs.ANT_WAVE);
    public static final KeyMapping PORTAL_GUN_ZOOM = MAPPINGS.get(AntarchyKeySpecs.PORTAL_GUN_ZOOM);
    public static final KeyMapping PORTAL_GUN_RESET = MAPPINGS.get(AntarchyKeySpecs.PORTAL_GUN_RESET);

    private AntarchyKeyBindings() {}

    public static void register() {
        for (KeyMapping mapping : MAPPINGS.values()) {
            KeyBindingHelper.registerKeyBinding(mapping);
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
