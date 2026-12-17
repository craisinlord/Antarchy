package com.craisinlord.antarchy.fabric.client;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.AntarchyClientKeys;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class AntarchyKeyBindings {
    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Antarchy.id(Antarchy.MODID));

    public static final KeyMapping BRUTALFLY_FLAP = new KeyMapping(
            "key.antarchy.brutalfly_flap",
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_G,
            CATEGORY
    );

    public static final KeyMapping MOUNT_SPECIAL = new KeyMapping(
            "key.antarchy.mount_special",
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_LCONTROL,
            CATEGORY
    );

    public static final KeyMapping MOUNT_FLIGHT_TOGGLE = new KeyMapping(
            "key.antarchy.mount_flight_toggle",
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_R,
            CATEGORY
    );
    public static final KeyMapping MOUNT_BEAM = new KeyMapping(
            "key.antarchy.mount_beam",
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_H,
            CATEGORY
    );

    public static final KeyMapping MOUNT_SIGNATURE = new KeyMapping(
            "key.antarchy.mount_signature",
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_J,
            CATEGORY
    );
    public static final KeyMapping TIGERS_EYE_CAMOUFLAGE = new KeyMapping(
            "key.antarchy.tigers_eye_camouflage",
            InputConstants.Type.KEYBOARD,
            InputConstants.UNKNOWN.getValue(),
            CATEGORY
    );

    public static final KeyMapping ROYAL_INVERSION_TOGGLE = new KeyMapping(
            "key.antarchy.royal_inversion_toggle",
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_V,
            CATEGORY
    );
    public static final KeyMapping ROYAL_KNEEL = new KeyMapping(
            "key.antarchy.royal_kneel",
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_B,
            CATEGORY
    );
    public static final KeyMapping ANT_COMMAND = new KeyMapping(
            "key.antarchy.ant_command",
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_K,
            CATEGORY
    );
    public static final KeyMapping ANT_WAVE = new KeyMapping(
            "key.antarchy.ant_wave",
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_N,
            CATEGORY
    );
    public static final KeyMapping PORTAL_GUN_ZOOM = new KeyMapping(
            "key.antarchy.portal_gun_zoom",
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_Z,
            CATEGORY
    );
    public static final KeyMapping PORTAL_GUN_RESET = new KeyMapping(
            "key.antarchy.portal_gun_reset",
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_R,
            CATEGORY
    );

    private AntarchyKeyBindings() {}

    public static void register() {
        KeyMappingHelper.registerKeyMapping(BRUTALFLY_FLAP);
        KeyMappingHelper.registerKeyMapping(MOUNT_SPECIAL);
        KeyMappingHelper.registerKeyMapping(MOUNT_FLIGHT_TOGGLE);
        KeyMappingHelper.registerKeyMapping(MOUNT_BEAM);
        KeyMappingHelper.registerKeyMapping(MOUNT_SIGNATURE);
        KeyMappingHelper.registerKeyMapping(TIGERS_EYE_CAMOUFLAGE);
        KeyMappingHelper.registerKeyMapping(ROYAL_INVERSION_TOGGLE);
        KeyMappingHelper.registerKeyMapping(ROYAL_KNEEL);
        KeyMappingHelper.registerKeyMapping(ANT_COMMAND);
        KeyMappingHelper.registerKeyMapping(ANT_WAVE);
        KeyMappingHelper.registerKeyMapping(PORTAL_GUN_ZOOM);
        KeyMappingHelper.registerKeyMapping(PORTAL_GUN_RESET);
        AntarchyClientKeys.bind(new AntarchyClientKeys.Source() {
            @Override
            public boolean brutalflyFlapDown() {
                return isBrutalflyFlapPressed();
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

    public static boolean isBrutalflyFlapPressed() {
        return Minecraft.getInstance().gui.screen() == null && BRUTALFLY_FLAP.isDown();
    }

    public static boolean isMountSpecialPressed() {
        return Minecraft.getInstance().gui.screen() == null && MOUNT_SPECIAL.isDown();
    }

    public static boolean isMountFlightTogglePressed() {
        return Minecraft.getInstance().gui.screen() == null && MOUNT_FLIGHT_TOGGLE.isDown();
    }

    public static boolean isMountBeamPressed() {
        return Minecraft.getInstance().gui.screen() == null && MOUNT_BEAM.isDown();
    }

    public static boolean isMountSignaturePressed() {
        return Minecraft.getInstance().gui.screen() == null && MOUNT_SIGNATURE.isDown();
    }

    public static boolean consumeTigerEyeCamouflagePressed() {
        return Minecraft.getInstance().gui.screen() == null && TIGERS_EYE_CAMOUFLAGE.consumeClick();
    }

    public static boolean consumeRoyalInversionTogglePressed() {
        return Minecraft.getInstance().gui.screen() == null && ROYAL_INVERSION_TOGGLE.consumeClick();
    }

    public static boolean consumeRoyalKneelPressed() {
        return Minecraft.getInstance().gui.screen() == null && ROYAL_KNEEL.consumeClick();
    }

    public static boolean consumeAntCommandPressed() {
        return Minecraft.getInstance().gui.screen() == null && ANT_COMMAND.consumeClick();
    }

    public static boolean consumeAntWavePressed() {
        return Minecraft.getInstance().gui.screen() == null && ANT_WAVE.consumeClick();
    }

    public static boolean consumePortalGunZoomPressed() {
        return Minecraft.getInstance().gui.screen() == null && PORTAL_GUN_ZOOM.consumeClick();
    }

    public static boolean consumePortalGunResetPressed() {
        return Minecraft.getInstance().gui.screen() == null && PORTAL_GUN_RESET.consumeClick();
    }

    public static boolean isPortalGunResetDown() {
        return Minecraft.getInstance().gui.screen() == null && (PORTAL_GUN_RESET.isDown() || PORTAL_GUN_RESET.consumeClick());
    }
}
