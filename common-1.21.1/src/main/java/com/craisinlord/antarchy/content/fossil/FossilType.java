package com.craisinlord.antarchy.content.fossil;

import com.craisinlord.antarchy.Antarchy;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

public enum FossilType {
    SKULL,
    CLAW,
    FEATHER,
    TENTACLE,
    SHELL,
    LIMB,
    FIN,
    HORN,
    SCALE,
    EGG;

    private final String name = this.name().toLowerCase(Locale.ROOT);
    private final ResourceLocation itemId = ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, this.name + "_fossil");
    private final TagKey<EntityType<?>> poolTag = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "fossil_pool/" + this.name));

    public String serializedName() {
        return this.name;
    }

    public ResourceLocation itemId() {
        return this.itemId;
    }

    public TagKey<EntityType<?>> poolTag() {
        return this.poolTag;
    }

    public Item item() {
        return BuiltInRegistries.ITEM.getOptional(this.itemId).orElse(Items.AIR);
    }

    public ItemStack stack() {
        return new ItemStack(this.item());
    }

    public ItemStack stack(FossilRarity rarity) {
        ItemStack stack = this.stack();
        return this.hasRarity() ? rarity.apply(stack) : stack;
    }

    public boolean hasRarity() {
        return this != EGG;
    }

    @Nullable
    public static FossilType byName(@Nullable String name) {
        if (name == null) {
            return null;
        }
        for (FossilType type : values()) {
            if (type.name.equals(name)) {
                return type;
            }
        }
        return null;
    }

    @Nullable
    public static FossilType of(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        for (FossilType type : values()) {
            if (type.itemId.equals(id)) {
                return type;
            }
        }
        return null;
    }
}
