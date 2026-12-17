package com.craisinlord.antarchy.content.block;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import org.jetbrains.annotations.Nullable;

public final class Fossils {
    private static volatile List<Identifier> entities;

    private Fossils() {
    }

    public static List<Identifier> entities() {
        List<Identifier> cached = entities;
        if (cached == null) {
            List<Identifier> found = new ArrayList<>();
            for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
                Identifier key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
                if (SpawnEggItem.byId(type).isPresent()) {
                    found.add(key);
                }
            }
            found.sort(Comparator.comparing(Identifier::toString));
            cached = List.copyOf(found);
            if (!cached.isEmpty()) {
                entities = cached;
            }
        }
        return cached;
    }

    @Nullable
    public static SpawnEggItem spawnEgg(@Nullable Identifier entityId) {
        if (entityId == null) {
            return null;
        }
        return BuiltInRegistries.ENTITY_TYPE.getOptional(entityId)
                .flatMap(type -> SpawnEggItem.byId(type).map(Holder::value))
                .filter(SpawnEggItem.class::isInstance)
                .map(SpawnEggItem.class::cast)
                .orElse(null);
    }

    public static ItemStack spawnEggStack(@Nullable Identifier entityId) {
        SpawnEggItem egg = spawnEgg(entityId);
        return egg == null ? ItemStack.EMPTY : new ItemStack(egg);
    }

    public static ItemStack spawnEggStack(EntityType<?> type) {
        return spawnEggStack(BuiltInRegistries.ENTITY_TYPE.getKey(type));
    }
}
