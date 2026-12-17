package com.craisinlord.antarchy.content.block;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import org.jetbrains.annotations.Nullable;

public final class Fossils {
    private static volatile Map<ResourceLocation, SpawnEggItem> eggs;
    private static volatile List<ResourceLocation> entities;

    private Fossils() {
    }

    private static Map<ResourceLocation, SpawnEggItem> eggs() {
        Map<ResourceLocation, SpawnEggItem> cached = eggs;
        if (cached == null) {
            Map<ResourceLocation, SpawnEggItem> found = new HashMap<>();
            for (Item item : BuiltInRegistries.ITEM) {
                if (item instanceof SpawnEggItem egg) {
                    EntityType<?> type = egg.getType(null);
                    if (type != null) {
                        found.putIfAbsent(BuiltInRegistries.ENTITY_TYPE.getKey(type), egg);
                    }
                }
            }
            cached = Map.copyOf(found);
            eggs = cached;
        }
        return cached;
    }

    public static List<ResourceLocation> entities() {
        List<ResourceLocation> cached = entities;
        if (cached == null) {
            List<ResourceLocation> found = new ArrayList<>();
            Map<ResourceLocation, SpawnEggItem> known = eggs();
            for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
                ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
                if (known.containsKey(key)) {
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
        return eggs().get(entityId);
    }

    public static ItemStack spawnEggStack(@Nullable ResourceLocation entityId) {
        SpawnEggItem egg = spawnEgg(entityId);
        return egg == null ? ItemStack.EMPTY : new ItemStack(egg);
    }
}
