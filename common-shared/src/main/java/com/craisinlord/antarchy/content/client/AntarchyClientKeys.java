package com.craisinlord.antarchy.content.client;

import net.minecraft.network.chat.Component;

public final class AntarchyClientKeys {
    public interface Source {
        boolean brutalflyFlapDown();

        Component brutalflyFlapName();

        boolean mountSpecialDown();

        boolean mountFlightToggleDown();

        boolean mountBeamDown();

        boolean mountSignatureDown();

        boolean consumeTigerEyeCamouflage();

        boolean consumeRoyalInversionToggle();

        boolean consumeRoyalKneel();

        boolean consumePortalGunZoom();

        boolean portalGunResetDown();

        default boolean consumeAntCommand() {
            return false;
        }

        default boolean consumeAntWave() {
            return false;
        }
    }

    private static Source source;

    private AntarchyClientKeys() {
    }

    public static void bind(Source keys) {
        source = keys;
    }

    public static boolean brutalflyFlapDown() {
        return source.brutalflyFlapDown();
    }

    public static Component brutalflyFlapName() {
        return source.brutalflyFlapName();
    }

    public static boolean mountSpecialDown() {
        return source.mountSpecialDown();
    }

    public static boolean mountFlightToggleDown() {
        return source.mountFlightToggleDown();
    }

    public static boolean mountBeamDown() {
        return source.mountBeamDown();
    }

    public static boolean mountSignatureDown() {
        return source.mountSignatureDown();
    }

    public static boolean consumeTigerEyeCamouflage() {
        return source.consumeTigerEyeCamouflage();
    }

    public static boolean consumeRoyalInversionToggle() {
        return source.consumeRoyalInversionToggle();
    }

    public static boolean consumeRoyalKneel() {
        return source.consumeRoyalKneel();
    }

    public static boolean consumeAntCommand() {
        return source.consumeAntCommand();
    }

    public static boolean consumeAntWave() {
        return source.consumeAntWave();
    }

    public static boolean consumePortalGunZoom() {
        return source.consumePortalGunZoom();
    }

    public static boolean portalGunResetDown() {
        return source.portalGunResetDown();
    }
}
