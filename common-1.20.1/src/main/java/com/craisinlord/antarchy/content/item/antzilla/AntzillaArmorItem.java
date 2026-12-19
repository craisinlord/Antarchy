package com.craisinlord.antarchy.content.item.antzilla;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.compat.entity.EntityReach;
import com.craisinlord.antarchy.compat.item.ArmorDurability;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.entity.swarm.AntSwarms;
import com.craisinlord.antarchy.content.item.royal.RoyalGearHelper;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class AntzillaArmorItem extends ArmorItem {
    private static final double KNOCKBACK_RESISTANCE = 0.1D;
    private static final List<Enchantment> PROTECTIONS = List.of(Enchantments.ALL_DAMAGE_PROTECTION,
            Enchantments.FIRE_PROTECTION, Enchantments.PROJECTILE_PROTECTION, Enchantments.BLAST_PROTECTION);
    private static Supplier<Component> waveKey = () -> Component.literal("?");
    private static Supplier<Player> viewer = () -> null;

    public AntzillaArmorItem(ArmorMaterial material, Type type, Properties properties) {
        super(material, type, properties.stacksTo(1).durability(ArmorDurability.forType(type, AntarchySettings.royalArmorDurabilityMultiplier())));
    }

    public static void setWaveKeyName(Supplier<Component> name) {
        waveKey = name;
    }

    public static void setViewer(Supplier<Player> player) {
        viewer = player;
    }

    @Override
    public int getDefense() {
        return switch (this.type) {
            case HELMET, BOOTS -> 3;
            case CHESTPLATE -> 6;
            case LEGGINGS -> 4;
        };
    }

    @Override
    public float getToughness() {
        return 3.0F;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != this.type.getSlot()) {
            return super.getDefaultAttributeModifiers(slot);
        }
        String prefix = "antzilla_" + this.type.getName();
        return ImmutableMultimap.<Attribute, AttributeModifier>builder()
                .put(Attributes.ARMOR, EntityReach.modifier(Antarchy.id(prefix + "_armor"),
                        this.getDefense(), AttributeModifier.Operation.ADDITION))
                .put(Attributes.ARMOR_TOUGHNESS, EntityReach.modifier(Antarchy.id(prefix + "_armor_toughness"),
                        this.getToughness(), AttributeModifier.Operation.ADDITION))
                .put(Attributes.KNOCKBACK_RESISTANCE, EntityReach.modifier(Antarchy.id(prefix + "_knockback_resistance"),
                        KNOCKBACK_RESISTANCE, AttributeModifier.Operation.ADDITION))
                .build();
    }

    @Override
    public int getDefaultTooltipHideFlags(ItemStack stack) {
        return ItemStack.TooltipPart.MODIFIERS.getMask();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.antarchy.antzilla_armor.ants",
                AntarchySettings.antzillaArmorAntsPerPiece()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.antarchy.antzilla_armor.irradiate",
                Math.round(AntSwarms.irradiateChance(this.type.getSlot()) * 100.0D)).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.antarchy.antzilla_armor.wave", waveKey.get()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.antarchy.antzilla_armor.full_set").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, level, tooltip, flag);
        this.appendStats(stack, tooltip);
    }

    private void appendStats(ItemStack stack, List<Component> tooltip) {
        Player player = viewer.get();
        double armor = this.getDefense();
        boolean worn = player != null && player.getItemBySlot(this.type.getSlot()) == stack;
        if (worn) {
            armor += AntSwarms.colonyArmor(player) / Math.max(1, AntSwarms.piecesWorn(player));
        }
        tooltip.add(CommonComponents.EMPTY);
        tooltip.add(Component.translatable("item.modifiers." + this.type.getSlot().getName())
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(stat(armor, Attributes.ARMOR).append(perAnt(AntSwarms.ARMOR_PER_ANT)));
        tooltip.add(stat(this.getToughness(), Attributes.ARMOR_TOUGHNESS));
        tooltip.add(stat(KNOCKBACK_RESISTANCE * 10.0D, Attributes.KNOCKBACK_RESISTANCE));
    }

    private static MutableComponent stat(double amount, Attribute attribute) {
        return Component.translatable("attribute.modifier.plus.0", ItemStack.ATTRIBUTE_MODIFIER_FORMAT.format(amount),
                Component.translatable(attribute.getDescriptionId())).withStyle(ChatFormatting.BLUE);
    }

    private static Component perAnt(double amount) {
        return Component.literal(" ").append(Component.translatable("tooltip.antarchy.antzilla_armor.per_ant", number(amount)))
                .withStyle(ChatFormatting.DARK_GREEN);
    }

    private static String number(double value) {
        double rounded = Math.round(value * 10.0D) / 10.0D;
        return rounded == Math.rint(rounded) ? Long.toString((long) rounded) : Double.toString(rounded);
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
        if (entity.tickCount % RoyalGearHelper.CHECK_TICKS == 0 && !level.isClientSide && missingEnchantments(stack)) {
            RoyalGearHelper.ensureRoyalArmorEnchantments(stack, level.registryAccess());
        }
        if (entity instanceof ServerPlayer wearer && wearer.getItemBySlot(this.type.getSlot()) == stack) {
            AntSwarms.upkeep(wearer);
        }
    }

    private static boolean missingEnchantments(ItemStack stack) {
        if (!AntarchySettings.royalArmorComesEnchanted()) {
            return false;
        }
        int wanted = AntarchySettings.royalArmorProtectionLevel();
        for (Enchantment enchantment : PROTECTIONS) {
            if (EnchantmentHelper.getTagEnchantmentLevel(enchantment, stack) < wanted) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void onCraftedBy(ItemStack stack, Level level, Player player) {
        super.onCraftedBy(stack, level, player);
        RoyalGearHelper.ensureRoyalArmorEnchantments(stack, level.registryAccess());
    }
}
