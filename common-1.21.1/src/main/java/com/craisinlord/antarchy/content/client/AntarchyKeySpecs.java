package com.craisinlord.antarchy.content.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class AntarchyKeySpecs {
    public static final String CATEGORY = "key.categories.antarchy";

    public record Spec(String name, InputConstants.Type type, int defaultKey) {
        private static Spec key(String id, int key) {
            return new Spec("key.antarchy." + id, InputConstants.Type.KEYSYM, key);
        }
    }

    public static final Spec BRUTALFLY_FLAP = Spec.key("brutalfly_flap", InputConstants.KEY_G);
    public static final Spec MOUNT_SPECIAL = Spec.key("mount_special", InputConstants.KEY_LCONTROL);
    public static final Spec MOUNT_FLIGHT_TOGGLE = Spec.key("mount_flight_toggle", InputConstants.KEY_R);
    public static final Spec MOUNT_BEAM = Spec.key("mount_beam", InputConstants.KEY_H);
    public static final Spec MOUNT_SIGNATURE = Spec.key("mount_signature", InputConstants.KEY_J);
    public static final Spec TIGERS_EYE_CAMOUFLAGE = Spec.key("tigers_eye_camouflage", InputConstants.UNKNOWN.getValue());
    public static final Spec ROYAL_INVERSION_TOGGLE = Spec.key("royal_inversion_toggle", InputConstants.KEY_V);
    public static final Spec ROYAL_KNEEL = Spec.key("royal_kneel", InputConstants.KEY_B);
    public static final Spec ANT_COMMAND = Spec.key("ant_command", InputConstants.KEY_K);
    public static final Spec ANT_WAVE = Spec.key("ant_wave", InputConstants.KEY_N);
    public static final Spec PORTAL_GUN_ZOOM = Spec.key("portal_gun_zoom", InputConstants.KEY_Z);
    public static final Spec PORTAL_GUN_RESET = Spec.key("portal_gun_reset", InputConstants.KEY_R);

    public static final List<Spec> ALL = List.of(
            BRUTALFLY_FLAP,
            MOUNT_SPECIAL,
            MOUNT_FLIGHT_TOGGLE,
            MOUNT_BEAM,
            MOUNT_SIGNATURE,
            TIGERS_EYE_CAMOUFLAGE,
            ROYAL_INVERSION_TOGGLE,
            ROYAL_KNEEL,
            ANT_COMMAND,
            ANT_WAVE,
            PORTAL_GUN_ZOOM,
            PORTAL_GUN_RESET
    );

    private AntarchyKeySpecs() {
    }

    private static boolean inGame() {
        return Minecraft.getInstance().screen == null;
    }

    public static boolean down(KeyMapping mapping) {
        return inGame() && mapping.isDown();
    }

    public static boolean consume(KeyMapping mapping) {
        return inGame() && mapping.consumeClick();
    }

    public static void bind(Function<Spec, KeyMapping> mappings) {
        KeyMapping flap = mappings.apply(BRUTALFLY_FLAP);
        KeyMapping special = mappings.apply(MOUNT_SPECIAL);
        KeyMapping flight = mappings.apply(MOUNT_FLIGHT_TOGGLE);
        KeyMapping beam = mappings.apply(MOUNT_BEAM);
        KeyMapping signature = mappings.apply(MOUNT_SIGNATURE);
        KeyMapping camouflage = mappings.apply(TIGERS_EYE_CAMOUFLAGE);
        KeyMapping inversion = mappings.apply(ROYAL_INVERSION_TOGGLE);
        KeyMapping boundary = mappings.apply(ROYAL_KNEEL);
        KeyMapping command = mappings.apply(ANT_COMMAND);
        KeyMapping wave = mappings.apply(ANT_WAVE);
        KeyMapping zoom = mappings.apply(PORTAL_GUN_ZOOM);
        KeyMapping reset = mappings.apply(PORTAL_GUN_RESET);
        AntarchyClientKeys.bind(new AntarchyClientKeys.Source() {
            @Override
            public boolean brutalflyFlapDown() {
                return down(flap);
            }

            @Override
            public Component brutalflyFlapName() {
                return flap.getTranslatedKeyMessage();
            }

            @Override
            public boolean mountSpecialDown() {
                return down(special);
            }

            @Override
            public boolean mountFlightToggleDown() {
                return down(flight);
            }

            @Override
            public boolean mountBeamDown() {
                return down(beam);
            }

            @Override
            public boolean mountSignatureDown() {
                return down(signature);
            }

            @Override
            public boolean consumeTigerEyeCamouflage() {
                return consume(camouflage);
            }

            @Override
            public boolean consumeRoyalInversionToggle() {
                return consume(inversion);
            }

            @Override
            public boolean consumeRoyalKneel() {
                return consume(boundary);
            }

            @Override
            public boolean consumeAntCommand() {
                return consume(command);
            }

            @Override
            public boolean consumeAntWave() {
                return consume(wave);
            }

            @Override
            public boolean consumePortalGunZoom() {
                return consume(zoom);
            }

            @Override
            public boolean portalGunResetDown() {
                return inGame() && (reset.isDown() || reset.consumeClick());
            }
        });
    }
}
