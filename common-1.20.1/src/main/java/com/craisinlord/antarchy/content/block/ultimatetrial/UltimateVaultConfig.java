package com.craisinlord.antarchy.content.block.ultimatetrial;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;

public record UltimateVaultConfig(
        ResourceLocation lootTable,
        double activationRange,
        double deactivationRange,
        ItemStack keyItem,
        Optional<ResourceLocation> overrideLootTableToDisplay,
        UltimatePlayerDetector playerDetector
) {
    static final String TAG_NAME = "config";
    public static final ResourceLocation DEFAULT_LOOT_TABLE = UltimateTrialRegistry.id("chests/ultimate_dungeon/vault");
    static final double DEFAULT_ACTIVATION_RANGE = 4.0D;
    static final double DEFAULT_DEACTIVATION_RANGE = 4.5D;
    static final Codec<ItemStack> LENIENT_ITEM_CODEC = new Codec<>() {
        @Override
        public <T> DataResult<com.mojang.datafixers.util.Pair<ItemStack, T>> decode(com.mojang.serialization.DynamicOps<T> ops, T input) {
            DataResult<com.mojang.datafixers.util.Pair<ItemStack, T>> result = ItemStack.CODEC.decode(ops, input);
            return result.result().isPresent() ? result : DataResult.success(com.mojang.datafixers.util.Pair.of(ItemStack.EMPTY, input));
        }

        @Override
        public <T> DataResult<T> encode(ItemStack input, com.mojang.serialization.DynamicOps<T> ops, T prefix) {
            return ItemStack.CODEC.encode(input, ops, prefix);
        }
    };
    static final Codec<UltimateVaultConfig> CODEC = ExtraCodecs.validate(RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.optionalFieldOf("loot_table", DEFAULT_LOOT_TABLE).forGetter(UltimateVaultConfig::lootTable),
            Codec.DOUBLE.optionalFieldOf("activation_range", DEFAULT_ACTIVATION_RANGE).forGetter(UltimateVaultConfig::activationRange),
            Codec.DOUBLE.optionalFieldOf("deactivation_range", DEFAULT_DEACTIVATION_RANGE).forGetter(UltimateVaultConfig::deactivationRange),
            LENIENT_ITEM_CODEC.optionalFieldOf("key_item", ItemStack.EMPTY).forGetter(UltimateVaultConfig::keyItem),
            ResourceLocation.CODEC.optionalFieldOf("override_loot_table_to_display").forGetter(UltimateVaultConfig::overrideLootTableToDisplay)
    ).apply(instance, UltimateVaultConfig::new)), UltimateVaultConfig::validate);

    public UltimateVaultConfig(ResourceLocation lootTable, double activationRange, double deactivationRange, ItemStack keyItem, Optional<ResourceLocation> overrideLootTableToDisplay) {
        this(lootTable, activationRange, deactivationRange, keyItem, overrideLootTableToDisplay, UltimatePlayerDetector.INCLUDING_CREATIVE_PLAYERS);
    }

    static UltimateVaultConfig createDefault() {
        return new UltimateVaultConfig(DEFAULT_LOOT_TABLE, DEFAULT_ACTIVATION_RANGE, DEFAULT_DEACTIVATION_RANGE,
                new ItemStack(UltimateTrialRegistry.ULTIMATE_TRIAL_KEY.get()), Optional.empty());
    }

    private DataResult<UltimateVaultConfig> validate() {
        return this.activationRange > this.deactivationRange
                ? DataResult.error(() -> "Activation range must (" + this.activationRange + ") be less or equal to deactivation range (" + this.deactivationRange + ")")
                : DataResult.success(this);
    }
}
