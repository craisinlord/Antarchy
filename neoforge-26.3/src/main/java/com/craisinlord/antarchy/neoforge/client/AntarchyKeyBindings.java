package com.craisinlord.antarchy.neoforge.client;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.AntarchyClientKeys;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

@EventBusSubscriber(modid = Antarchy.MODID, value = Dist.CLIENT)
public final class AntarchyKeyBindings {
    public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(Antarchy.id("antarchy"));

    public static final KeyMapping BRUTALFLY_FLAP = new KeyMapping(
            "key.antarchy.brutalfly_flap",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_LSHIFT,
            CATEGORY
    );

    public static final KeyMapping MOUNT_SPECIAL = new KeyMapping(
            "key.antarchy.mount_special",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_LCONTROL,
            CATEGORY
    );

    public static final KeyMapping MOUNT_FLIGHT_TOGGLE = new KeyMapping(
            "key.antarchy.mount_flight_toggle",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_R,
            CATEGORY
    );
    public static final KeyMapping MOUNT_BEAM = new KeyMapping(
            "key.antarchy.mount_beam",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_H,
            CATEGORY
    );

    public static final KeyMapping MOUNT_SIGNATURE = new KeyMapping(
            "key.antarchy.mount_signature",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_J,
            CATEGORY
    );
    public static final KeyMapping TIGERS_EYE_CAMOUFLAGE = new KeyMapping(
            "key.antarchy.tigers_eye_camouflage",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYBOARD,
            InputConstants.UNKNOWN.getValue(),
            CATEGORY
    );

    public static final KeyMapping ROYAL_INVERSION_TOGGLE = new KeyMapping(
            "key.antarchy.royal_inversion_toggle",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_V,
            CATEGORY
    );
    public static final KeyMapping ROYAL_KNEEL = new KeyMapping(
            "key.antarchy.royal_kneel",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_B,
            CATEGORY
    );
    public static final KeyMapping ANT_COMMAND = new KeyMapping(
            "key.antarchy.ant_command",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_K,
            CATEGORY
    );
    public static final KeyMapping ANT_WAVE = new KeyMapping(
            "key.antarchy.ant_wave",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_N,
            CATEGORY
    );
    public static final KeyMapping PORTAL_GUN_ZOOM = new KeyMapping(
            "key.antarchy.portal_gun_zoom",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.MOUSE,
            InputConstants.MOUSE_BUTTON_MIDDLE,
            CATEGORY
    );
    public static final KeyMapping PORTAL_GUN_RESET = new KeyMapping(
            "key.antarchy.portal_gun_reset",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_R,
            CATEGORY
    );

    private AntarchyKeyBindings() {}

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        event.register(BRUTALFLY_FLAP);
        event.register(MOUNT_SPECIAL);
        event.register(MOUNT_FLIGHT_TOGGLE);
        event.register(MOUNT_BEAM);
        event.register(MOUNT_SIGNATURE);
        event.register(TIGERS_EYE_CAMOUFLAGE);
        event.register(ROYAL_INVERSION_TOGGLE);
        event.register(ROYAL_KNEEL);
        event.register(ANT_COMMAND);
        event.register(ANT_WAVE);
        event.register(PORTAL_GUN_ZOOM);
        event.register(PORTAL_GUN_RESET);
        AntarchyClientKeys.bind(new AntarchyClientKeys.Source() {
            @Override
            public boolean brutalflyFlapDown() {
                return BRUTALFLY_FLAP.isDown();
            }

            @Override
            public Component brutalflyFlapName() {
                return BRUTALFLY_FLAP.getTranslatedKeyMessage();
            }

            @Override
            public boolean mountSpecialDown() {
                return isMountSpecialPressed();
            }

            @Override
            public boolean mountFlightToggleDown() {
                return isMountFlightTogglePressed();
            }

            @Override
            public boolean mountBeamDown() {
                return isMountBeamPressed();
            }

            @Override
            public boolean mountSignatureDown() {
                return isMountSignaturePressed();
            }

            @Override
            public boolean consumeTigerEyeCamouflage() {
                return consumeTigerEyeCamouflagePressed();
            }

            @Override
            public boolean consumeRoyalInversionToggle() {
                return consumeRoyalInversionTogglePressed();
            }

            @Override
            public boolean consumeRoyalKneel() {
                return consumeRoyalKneelPressed();
            }

            @Override
            public boolean consumeAntCommand() {
                return consumeAntCommandPressed();
            }

            @Override
            public boolean consumeAntWave() {
                return consumeAntWavePressed();
            }

            @Override
            public boolean consumePortalGunZoom() {
                return consumePortalGunZoomPressed();
            }

            @Override
            public boolean portalGunResetDown() {
                return isPortalGunResetDown();
            }
        });
    }

    public static boolean isMountFlightTogglePressed() {
        return MOUNT_FLIGHT_TOGGLE.isDown();
    }

    public static boolean isMountBeamPressed() {
        return MOUNT_BEAM.isDown();
    }

    public static boolean isMountSignaturePressed() {
        return MOUNT_SIGNATURE.isDown();
    }

    public static boolean isMountSpecialPressed() {
        return MOUNT_SPECIAL.isDown();
    }

    public static boolean consumeTigerEyeCamouflagePressed() {
        return TIGERS_EYE_CAMOUFLAGE.consumeClick();
    }

    public static boolean consumeRoyalInversionTogglePressed() {
        return ROYAL_INVERSION_TOGGLE.consumeClick();
    }

    public static boolean consumeRoyalKneelPressed() {
        return ROYAL_KNEEL.consumeClick();
    }

    public static boolean consumeAntCommandPressed() {
        return ANT_COMMAND.consumeClick();
    }

    public static boolean consumeAntWavePressed() {
        return ANT_WAVE.consumeClick();
    }

    public static boolean consumePortalGunZoomPressed() {
        return PORTAL_GUN_ZOOM.consumeClick();
    }

    public static boolean consumePortalGunResetPressed() {
        return PORTAL_GUN_RESET.consumeClick();
    }

    public static boolean isPortalGunResetDown() {
        return PORTAL_GUN_RESET.isDown() || PORTAL_GUN_RESET.consumeClick();
    }
}
