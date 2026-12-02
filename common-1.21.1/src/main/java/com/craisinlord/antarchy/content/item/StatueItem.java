package com.craisinlord.antarchy.content.item;

import com.craisinlord.antarchy.content.block.entity.StatueBlockEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

public class StatueItem extends BlockItem {
    public StatueItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Nullable
    public static CompoundTag statueData(ItemStack stack) {
        CustomData data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (data == null || data.isEmpty()) {
            return null;
        }
        CompoundTag tag = data.copyTag();
        if (!tag.contains(StatueBlockEntity.ENTITY_TYPE_TAG, Tag.TAG_STRING) || !tag.contains(StatueBlockEntity.ENTITY_DATA_TAG, Tag.TAG_COMPOUND)) {
            return null;
        }
        return tag;
    }

    @Nullable
    @SuppressWarnings("deprecation")
    public static EntityType<?> statueEntityType(ItemStack stack) {
        CustomData data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (data == null || !data.contains(StatueBlockEntity.ENTITY_TYPE_TAG)) {
            return null;
        }
        ResourceLocation id = ResourceLocation.tryParse(data.getUnsafe().getString(StatueBlockEntity.ENTITY_TYPE_TAG));
        return id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
    }

    @Override
    public Component getName(ItemStack stack) {
        EntityType<?> type = statueEntityType(stack);
        if (type == null) {
            return super.getName(stack);
        }
        return Component.translatable(this.getDescriptionId() + ".named", type.getDescription());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = statueData(stack);
        if (tag == null) {
            return;
        }
        CompoundTag entityData = tag.getCompound(StatueBlockEntity.ENTITY_DATA_TAG);
        if (entityData.contains("CustomName", Tag.TAG_STRING) && context.registries() != null) {
            Component name = Component.Serializer.fromJson(entityData.getString("CustomName"), context.registries());
            if (name != null) {
                tooltip.add(name.copy().withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            }
        }
    }
}
