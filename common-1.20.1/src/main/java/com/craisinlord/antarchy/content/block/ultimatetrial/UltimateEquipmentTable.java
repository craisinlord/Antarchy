package com.craisinlord.antarchy.content.block.ultimatetrial;

import com.google.common.collect.Maps;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;

public record UltimateEquipmentTable(ResourceLocation lootTable, Map<EquipmentSlot, Float> slotDropChances) {
    public static final Codec<EquipmentSlot> SLOT_CODEC = Codec.STRING.comapFlatMap(name -> {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getName().equals(name)) {
                return DataResult.success(slot);
            }
        }
        return DataResult.error(() -> "Unknown equipment slot " + name);
    }, EquipmentSlot::getName);
    public static final Codec<Map<EquipmentSlot, Float>> DROP_CHANCES_CODEC = Codec.either(Codec.FLOAT, Codec.unboundedMap(SLOT_CODEC, Codec.FLOAT))
            .xmap(either -> either.map(UltimateEquipmentTable::createForAllSlots, Function.identity()), map -> {
                boolean uniform = map.values().stream().distinct().count() == 1L;
                boolean allSlots = map.keySet().containsAll(Arrays.asList(EquipmentSlot.values()));
                return uniform && allSlots ? Either.left(map.values().stream().findFirst().orElse(0.0F)) : Either.right(map);
            });
    public static final Codec<UltimateEquipmentTable> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("loot_table").forGetter(UltimateEquipmentTable::lootTable),
            DROP_CHANCES_CODEC.optionalFieldOf("slot_drop_chances", Map.of()).forGetter(UltimateEquipmentTable::slotDropChances)
    ).apply(instance, UltimateEquipmentTable::new));

    private static Map<EquipmentSlot, Float> createForAllSlots(float chance) {
        Map<EquipmentSlot, Float> map = Maps.newHashMap();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            map.put(slot, chance);
        }
        return map;
    }
}
