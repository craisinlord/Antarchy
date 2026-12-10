package com.craisinlord.antarchy.content.brood;

public final class BroodPlatform {
    private BroodPlatform() {}

    public static void animateHunter(net.minecraft.world.entity.monster.Monster hunter) {
        hunter.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT);
    }
}
