package com.craisinlord.antarchy.content.item.antzilla;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.entity.swarm.AntSwarms;
import com.craisinlord.antarchy.content.item.AntarchyItemProperties;
import com.craisinlord.antarchy.content.item.AntarchyRepairTags;
import com.craisinlord.antarchy.content.item.royal.RoyalGearHelper;
import java.util.EnumMap;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import org.jspecify.annotations.Nullable;

public class AntzillaArmorItem extends Item {
    private static final float TOUGHNESS = 3.0F;
    private static final double KNOCKBACK_RESISTANCE = 0.1D;
    private static final List<ResourceKey<Enchantment>> PROTECTIONS = List.of(Enchantments.PROTECTION,
            Enchantments.FIRE_PROTECTION, Enchantments.PROJECTILE_PROTECTION, Enchantments.BLAST_PROTECTION);
    private static Supplier<Component> waveKey = () -> Component.literal("?");
    private static Supplier<Player> viewer = () -> null;
    private final ArmorType type;

    public AntzillaArmorItem(ArmorMaterial material, ArmorType type, Properties properties) {
        super(AntarchyItemProperties.configEnchantable(
                AntarchyItemProperties.configAttributes(
                        properties.humanoidArmor(material, type)
                                .stacksTo(1)
                                .component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.ATTRIBUTE_MODIFIERS, true))
                                .durability(type.getDurability(AntarchySettings.royalArmorDurabilityMultiplier())),
                        () -> buildAttributes(type)
                ),
                AntarchySettings::royalArmorEnchantability
        ));
        this.type = type;
    }

    public static ArmorMaterial createMaterial() {
        ResourceKey<EquipmentAsset> asset = ResourceKey.create(EquipmentAssets.ROOT_ID, Antarchy.id("radiant"));
        return new ArmorMaterial(15, new EnumMap<>(ArmorType.class), AntarchySettings.royalArmorEnchantability(),
                SoundEvents.ARMOR_EQUIP_NETHERITE, TOUGHNESS, (float) KNOCKBACK_RESISTANCE, AntarchyRepairTags.ANTZILLA, asset);
    }

    public static void setWaveKeyName(Supplier<Component> name) {
        waveKey = name;
    }

    public static void setViewer(Supplier<Player> player) {
        viewer = player;
    }

    private static ItemAttributeModifiers buildAttributes(ArmorType type) {
        String prefix = "antzilla_" + type.getName();
        EquipmentSlotGroup slot = EquipmentSlotGroup.bySlot(type.getSlot());
        return ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR, new AttributeModifier(Identifier.withDefaultNamespace(prefix + "_armor"), defense(type), AttributeModifier.Operation.ADD_VALUE), slot)
                .add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(Identifier.withDefaultNamespace(prefix + "_armor_toughness"), TOUGHNESS, AttributeModifier.Operation.ADD_VALUE), slot)
                .add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(Identifier.withDefaultNamespace(prefix + "_knockback_resistance"), KNOCKBACK_RESISTANCE, AttributeModifier.Operation.ADD_VALUE), slot)
                .build();
    }

    private static int defense(ArmorType type) {
        return switch (type) {
            case HELMET, BOOTS -> 3;
            case CHESTPLATE, BODY -> 6;
            case LEGGINGS -> 4;
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.antarchy.antzilla_armor.ants",
                AntarchySettings.antzillaArmorAntsPerPiece()).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.antarchy.antzilla_armor.irradiate",
                Math.round(AntSwarms.irradiateChance(this.type.getSlot()) * 100.0D)).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.antarchy.antzilla_armor.wave", waveKey.get()).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.antarchy.antzilla_armor.full_set").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, display, tooltip, flag);
        this.appendStats(stack, tooltip);
    }

    private void appendStats(ItemStack stack, Consumer<Component> tooltip) {
        Player player = viewer.get();
        double armor = defense(this.type);
        boolean worn = player != null && player.getItemBySlot(this.type.getSlot()) == stack;
        if (worn) {
            armor += AntSwarms.colonyArmor(player) / Math.max(1, AntSwarms.piecesWorn(player));
        }
        tooltip.accept(CommonComponents.EMPTY);
        tooltip.accept(Component.translatable("item.modifiers." + EquipmentSlotGroup.bySlot(this.type.getSlot()).getSerializedName())
                .withStyle(ChatFormatting.GRAY));
        tooltip.accept(stat(armor, Attributes.ARMOR).append(perAnt(AntSwarms.ARMOR_PER_ANT)));
        tooltip.accept(stat(TOUGHNESS, Attributes.ARMOR_TOUGHNESS));
        tooltip.accept(stat(KNOCKBACK_RESISTANCE * 10.0D, Attributes.KNOCKBACK_RESISTANCE));
    }

    private static MutableComponent stat(double amount, Holder<Attribute> attribute) {
        return Component.translatable("attribute.modifier.plus.0", ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(amount),
                Component.translatable(attribute.value().getDescriptionId())).withStyle(ChatFormatting.BLUE);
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
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        super.inventoryTick(stack, level, entity, slot);
        if (entity.tickCount % RoyalGearHelper.CHECK_TICKS == 0 && missingEnchantments(stack, level.registryAccess())) {
            RoyalGearHelper.ensureRoyalArmorEnchantments(stack, level.registryAccess());
        }
        if (entity instanceof ServerPlayer wearer && wearer.getItemBySlot(this.type.getSlot()) == stack) {
            AntSwarms.upkeep(wearer);
        }
    }

    private static boolean missingEnchantments(ItemStack stack, HolderLookup.Provider registries) {
        if (!AntarchySettings.royalArmorComesEnchanted()) {
            return false;
        }
        int wanted = AntarchySettings.royalArmorProtectionLevel();
        ItemEnchantments current = stack.getEnchantments();
        HolderLookup.RegistryLookup<Enchantment> enchantments = registries.lookupOrThrow(Registries.ENCHANTMENT);
        for (ResourceKey<Enchantment> key : PROTECTIONS) {
            if (current.getLevel(enchantments.getOrThrow(key)) < wanted) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void onCraftedBy(ItemStack stack, Player player) {
        super.onCraftedBy(stack, player);
        RoyalGearHelper.ensureRoyalArmorEnchantments(stack, player.level().registryAccess());
    }
}
