package com.craisinlord.antarchy.content.item.antzilla;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.entity.swarm.AntSwarms;
import com.craisinlord.antarchy.content.item.royal.RoyalGearHelper;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;

public class AntzillaArmorItem extends ArmorItem {
    private static final double KNOCKBACK_RESISTANCE = 0.1D;
    private static Supplier<Component> commandKey = () -> Component.literal("?");

    public AntzillaArmorItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties.stacksTo(1).durability(type.getDurability(AntarchySettings.royalArmorDurabilityMultiplier())));
    }

    public static void setCommandKeyName(Supplier<Component> name) {
        commandKey = name;
    }

    @Override
    public int getDefense() {
        return switch (this.type) {
            case HELMET, BOOTS -> 2;
            case CHESTPLATE, BODY -> 4;
            case LEGGINGS -> 3;
        };
    }

    @Override
    public float getToughness() {
        return 0.5F;
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        String prefix = "antzilla_" + this.type.getName();
        EquipmentSlotGroup slot = EquipmentSlotGroup.bySlot(this.type.getSlot());
        return ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR, new AttributeModifier(ResourceLocation.withDefaultNamespace(prefix + "_armor"),
                        this.getDefense(), AttributeModifier.Operation.ADD_VALUE), slot)
                .add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(ResourceLocation.withDefaultNamespace(prefix + "_armor_toughness"),
                        this.getToughness(), AttributeModifier.Operation.ADD_VALUE), slot)
                .add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(ResourceLocation.withDefaultNamespace(prefix + "_knockback_resistance"),
                        KNOCKBACK_RESISTANCE, AttributeModifier.Operation.ADD_VALUE), slot)
                .build();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.antarchy.antzilla_armor").withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable("tooltip.antarchy.antzilla_armor.colony").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.antarchy.antzilla_armor.irradiate",
                Math.round(AntSwarms.irradiateChance(this.type.getSlot()) * 100.0D)).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.antarchy.antzilla_armor.ride").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.antarchy.antzilla_armor.command", commandKey.get())
                .withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return stack.getCount() == 1;
    }

    @Override
    public int getEnchantmentValue() {
        return AntarchySettings.royalArmorEnchantability();
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        RoyalGearHelper.ensureRoyalArmorEnchantments(stack, level.registryAccess());
        if (entity instanceof ServerPlayer wearer && wearer.getItemBySlot(this.type.getSlot()) == stack) {
            AntSwarms.upkeep(wearer);
        }
    }

    @Override
    public void onCraftedBy(ItemStack stack, Level level, Player player) {
        super.onCraftedBy(stack, level, player);
        RoyalGearHelper.ensureRoyalArmorEnchantments(stack, level.registryAccess());
    }
}
