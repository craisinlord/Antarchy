package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.fossil.FossilRarity;
import com.craisinlord.antarchy.content.fossil.FossilType;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class FossilItemProperties {
    public static final ResourceLocation RARITY = ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "fossil_rarity");

    private FossilItemProperties() {
    }

    public static void register() {
        for (FossilType type : FossilType.values()) {
            Item item = type.item();
            if (type.hasRarity() && item != Items.AIR) {
                ItemProperties.register(item, RARITY, (stack, level, entity, seed) -> FossilRarity.of(stack).modelValue());
            }
        }
    }
}
