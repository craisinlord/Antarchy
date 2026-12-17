package com.craisinlord.antarchy.content.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;

public final class AntarchySpawnEggs {
    private AntarchySpawnEggs() {
    }

    public static EntityType<?> type(ItemStack stack) {
        TypedEntityData<EntityType<?>> entityData = stack.get(DataComponents.ENTITY_DATA);
        return entityData == null ? null : entityData.type();
    }
}
