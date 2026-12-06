package com.craisinlord.antarchy.content.fossil;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyObjects;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;

public enum FossilRarity implements StringRepresentable {
    COMMON(ChatFormatting.WHITE, 70, 25, 5, 70),
    UNCOMMON(ChatFormatting.YELLOW, 40, 40, 20, 25),
    RARE(ChatFormatting.AQUA, 15, 35, 50, 5);

    public static final StringRepresentable.EnumCodec<FossilRarity> CODEC = StringRepresentable.fromEnum(FossilRarity::values);
    public static final StreamCodec<ByteBuf, FossilRarity> STREAM_CODEC = ByteBufCodecs.idMapper(i -> values()[Math.floorMod(i, values().length)], FossilRarity::ordinal);

    private final String name = this.name().toLowerCase(Locale.ROOT);
    private final ChatFormatting color;
    private final int[] mobOdds;
    private final int amberWeight;
    private final TagKey<EntityType<?>> mobTag = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "fossil_rarity/" + this.name));

    FossilRarity(ChatFormatting color, int common, int uncommon, int rare, int amberWeight) {
        this.color = color;
        this.mobOdds = new int[]{common, uncommon, rare};
        this.amberWeight = amberWeight;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }

    public ChatFormatting color() {
        return this.color;
    }

    public int amberWeight() {
        return this.amberWeight;
    }

    public TagKey<EntityType<?>> mobTag() {
        return this.mobTag;
    }

    public int mobOdds(FossilRarity mobRarity) {
        return this.mobOdds[mobRarity.ordinal()];
    }

    public float modelValue() {
        return this.ordinal() / 2.0F;
    }

    public FossilRarity rollMobRarity(RandomSource random) {
        int roll = random.nextInt(this.mobOdds[0] + this.mobOdds[1] + this.mobOdds[2]);
        for (FossilRarity rarity : values()) {
            roll -= this.mobOdds[rarity.ordinal()];
            if (roll < 0) {
                return rarity;
            }
        }
        return COMMON;
    }

    public static FossilRarity rollFossil(RandomSource random) {
        int total = 0;
        for (FossilRarity rarity : values()) {
            total += rarity.amberWeight;
        }
        int roll = random.nextInt(total);
        for (FossilRarity rarity : values()) {
            roll -= rarity.amberWeight;
            if (roll < 0) {
                return rarity;
            }
        }
        return COMMON;
    }

    public static FossilRarity of(ItemStack stack) {
        FossilRarity rarity = stack.get(AntarchyObjects.FOSSIL_RARITY_COMPONENT.get());
        return rarity == null ? COMMON : rarity;
    }

    public ItemStack apply(ItemStack stack) {
        if (this == COMMON) {
            stack.remove(AntarchyObjects.FOSSIL_RARITY_COMPONENT.get());
        } else {
            stack.set(AntarchyObjects.FOSSIL_RARITY_COMPONENT.get(), this);
        }
        return stack;
    }
}
