package com.craisinlord.antarchy.content.block;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import org.jetbrains.annotations.Nullable;

public final class Fossils {
    private static volatile List<ResourceLocation> entities;

    private Fossils() {
    }

    public static List<ResourceLocation> entities() {
        List<ResourceLocation> cached = entities;
        if (cached == null) {
            List<ResourceLocation> found = new ArrayList<>();
            for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
                ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
                if (SpawnEggItem.byId(type) != null) {
                    found.add(key);
                }
            }
            found.sort(Comparator.comparing(ResourceLocation::toString));
            cached = List.copyOf(found);
            entities = cached;
        }
        return cached;
    }

    @Nullable
    public static SpawnEggItem spawnEgg(@Nullable ResourceLocation entityId) {
        if (entityId == null) {
            return null;
        }
        return BuiltInRegistries.ENTITY_TYPE.getOptional(entityId).map(SpawnEggItem::byId).orElse(null);
    }

    public static ItemStack spawnEggStack(@Nullable ResourceLocation entityId) {
        SpawnEggItem egg = spawnEgg(entityId);
        return egg == null ? ItemStack.EMPTY : new ItemStack(egg);
    }

    public static ItemStack spawnEggStack(EntityType<?> type) {
        return spawnEggStack(BuiltInRegistries.ENTITY_TYPE.getKey(type));
    }
}
