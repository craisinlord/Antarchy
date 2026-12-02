package com.craisinlord.antarchy.content.block.ultimatetrial;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.random.SimpleWeightedRandomList;
import net.minecraft.world.level.LightLayer;

public record UltimateSpawnData(CompoundTag entityToSpawn, Optional<UltimateSpawnData.CustomSpawnRules> customSpawnRules, Optional<UltimateEquipmentTable> equipment) {
    public static final Codec<UltimateSpawnData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            CompoundTag.CODEC.fieldOf("entity").forGetter(UltimateSpawnData::entityToSpawn),
            CustomSpawnRules.CODEC.optionalFieldOf("custom_spawn_rules").forGetter(UltimateSpawnData::customSpawnRules),
            UltimateEquipmentTable.CODEC.optionalFieldOf("equipment").forGetter(UltimateSpawnData::equipment)
    ).apply(instance, UltimateSpawnData::new));
    public static final Codec<SimpleWeightedRandomList<UltimateSpawnData>> LIST_CODEC = SimpleWeightedRandomList.wrappedCodecAllowingEmpty(CODEC);

    public UltimateSpawnData() {
        this(new CompoundTag(), Optional.empty(), Optional.empty());
    }

    public UltimateSpawnData {
        if (entityToSpawn.contains("id")) {
            ResourceLocation id = ResourceLocation.tryParse(entityToSpawn.getString("id"));
            if (id != null) {
                entityToSpawn.putString("id", id.toString());
            } else {
                entityToSpawn.remove("id");
            }
        }
    }

    public CompoundTag getEntityToSpawn() {
        return this.entityToSpawn;
    }

    public Optional<CustomSpawnRules> getCustomSpawnRules() {
        return this.customSpawnRules;
    }

    public Optional<UltimateEquipmentTable> getEquipment() {
        return this.equipment;
    }

    public record CustomSpawnRules(InclusiveRange<Integer> blockLightLimit, InclusiveRange<Integer> skyLightLimit) {
        private static final InclusiveRange<Integer> LIGHT_RANGE = new InclusiveRange<>(0, 15);
        public static final Codec<CustomSpawnRules> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                lightLimit("block_light_limit").forGetter(CustomSpawnRules::blockLightLimit),
                lightLimit("sky_light_limit").forGetter(CustomSpawnRules::skyLightLimit)
        ).apply(instance, CustomSpawnRules::new));

        private static DataResult<InclusiveRange<Integer>> checkLightBoundaries(InclusiveRange<Integer> range) {
            return !LIGHT_RANGE.contains(range)
                    ? DataResult.error(() -> "Light values must be withing range " + LIGHT_RANGE)
                    : DataResult.success(range);
        }

        private static MapCodec<InclusiveRange<Integer>> lightLimit(String name) {
            return ExtraCodecs.validate(InclusiveRange.INT.optionalFieldOf(name, LIGHT_RANGE), CustomSpawnRules::checkLightBoundaries);
        }

        public boolean isValidPosition(BlockPos pos, ServerLevel level) {
            return this.blockLightLimit.isValueInRange(level.getBrightness(LightLayer.BLOCK, pos))
                    && this.skyLightLimit.isValueInRange(level.getBrightness(LightLayer.SKY, pos));
        }
    }
}
