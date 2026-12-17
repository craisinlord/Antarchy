package com.craisinlord.antarchy.content.recipe;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

public final class BileDigestionRecipe implements Recipe<SingleRecipeInput> {
    public static final int DEFAULT_TIME = 100;
    public static final MapCodec<BileDigestionRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC.fieldOf("ingredient").forGetter(BileDigestionRecipe::ingredient),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(recipe -> recipe.result),
            Codec.INT.optionalFieldOf("time", DEFAULT_TIME).forGetter(BileDigestionRecipe::time)
    ).apply(instance, BileDigestionRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, BileDigestionRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, BileDigestionRecipe::ingredient,
            ItemStackTemplate.STREAM_CODEC, recipe -> recipe.result,
            ByteBufCodecs.VAR_INT, BileDigestionRecipe::time,
            BileDigestionRecipe::new
    );
    public static final RecipeSerializer<BileDigestionRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);
    public static final RecipeType<BileDigestionRecipe> TYPE = new RecipeType<>() {
        @Override
        public String toString() {
            return "antarchy:bile_digestion";
        }
    };

    private final Ingredient ingredient;
    private final ItemStackTemplate result;
    private final int time;

    public BileDigestionRecipe(Ingredient ingredient, ItemStackTemplate result, int time) {
        this.ingredient = ingredient;
        this.result = result;
        this.time = Math.max(1, time);
    }

    public Ingredient ingredient() {
        return this.ingredient;
    }

    public ItemStack result() {
        return this.result.create();
    }

    public int time() {
        return this.time;
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return this.ingredient.test(input.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input) {
        return this.result.create();
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<BileDigestionRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<BileDigestionRecipe> getType() {
        return AntarchyObjects.BILE_DIGESTION_RECIPE_TYPE.get();
    }
}
