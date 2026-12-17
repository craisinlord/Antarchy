package com.craisinlord.antarchy.content.client;

public final class BossMusicGate {
    private static boolean held;

    private BossMusicGate() {
    }

    public static boolean held() {
        return held;
    }

    public static void hold(boolean hold) {
        held = hold;
    }
}
