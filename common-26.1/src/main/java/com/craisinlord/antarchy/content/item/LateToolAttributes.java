package com.craisinlord.antarchy.content.item;

import java.util.function.Supplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;

public final class LateToolAttributes {
    private LateToolAttributes() {
    }

    public static void register(Item.Properties properties, Supplier<ItemAttributeModifiers> attributes) {
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.add(
                ResourceKey.create(Registries.ITEM, properties.effectiveModel()),
                (components, context, key) -> components.set(DataComponents.ATTRIBUTE_MODIFIERS, attributes.get()));
    }
}
