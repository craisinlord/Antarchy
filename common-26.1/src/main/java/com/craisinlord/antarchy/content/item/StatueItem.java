package com.craisinlord.antarchy.content.item;

import com.craisinlord.antarchy.content.block.entity.StatueBlockEntity;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.jetbrains.annotations.Nullable;

public class StatueItem extends BlockItem {
    public StatueItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Nullable
    public static CompoundTag statueData(ItemStack stack) {
        TypedEntityData<BlockEntityType<?>> data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (data == null) {
            return null;
        }
        CompoundTag tag = data.copyTagWithoutId();
        if (tag.getString(StatueBlockEntity.ENTITY_TYPE_TAG).isEmpty() || tag.getCompound(StatueBlockEntity.ENTITY_DATA_TAG).isEmpty()) {
            return null;
        }
        return tag;
    }

    @Nullable
    public static EntityType<?> statueEntityType(ItemStack stack) {
        TypedEntityData<BlockEntityType<?>> data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (data == null || !data.contains(StatueBlockEntity.ENTITY_TYPE_TAG)) {
            return null;
        }
        Identifier id = data.getUnsafe().getString(StatueBlockEntity.ENTITY_TYPE_TAG).map(Identifier::tryParse).orElse(null);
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
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        TypedEntityData<BlockEntityType<?>> data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (data == null) {
            return;
        }
        data.getUnsafe().getCompound(StatueBlockEntity.ENTITY_DATA_TAG)
                .flatMap(entityData -> entityData.read("CustomName", ComponentSerialization.CODEC))
                .ifPresent(name -> tooltip.accept(name.copy().withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)));
    }
}
