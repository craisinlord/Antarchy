package com.craisinlord.antarchy.content.recipe;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

public final class BileDigestionRecipe implements Recipe<Container> {
    public static final int DEFAULT_TIME = 100;
    public static final RecipeSerializer<BileDigestionRecipe> SERIALIZER = new RecipeSerializer<>() {
        @Override
        public BileDigestionRecipe fromJson(ResourceLocation id, JsonObject json) {
            Ingredient ingredient = Ingredient.fromJson(json.get("ingredient"), false);
            ItemStack result = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result"));
            if (ingredient.isEmpty() || result.isEmpty()) {
                throw new JsonParseException("Bile digestion recipe " + id + " needs an ingredient and a result");
            }
            return new BileDigestionRecipe(id, ingredient, result, GsonHelper.getAsInt(json, "time", DEFAULT_TIME));
        }

        @Override
        public BileDigestionRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            return new BileDigestionRecipe(id, Ingredient.fromNetwork(buffer), buffer.readItem(), buffer.readVarInt());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, BileDigestionRecipe recipe) {
            recipe.ingredient.toNetwork(buffer);
            buffer.writeItem(recipe.result);
            buffer.writeVarInt(recipe.time);
        }
    };
    public static final RecipeType<BileDigestionRecipe> TYPE = new RecipeType<>() {
        @Override
        public String toString() {
            return "antarchy:bile_digestion";
        }
    };

    private final ResourceLocation id;
    private final Ingredient ingredient;
    private final ItemStack result;
    private final int time;

    public BileDigestionRecipe(ResourceLocation id, Ingredient ingredient, ItemStack result, int time) {
        this.id = id;
        this.ingredient = ingredient;
        this.result = result;
        this.time = Math.max(1, time);
    }

    public Ingredient ingredient() {
        return this.ingredient;
    }

    public ItemStack result() {
        return this.result;
    }

    public int time() {
        return this.time;
    }

    @Override
    public ResourceLocation getId() {
        return this.id;
    }

    @Override
    public boolean matches(Container input, Level level) {
        return this.ingredient.test(input.getItem(0));
    }

    @Override
    public ItemStack assemble(Container input, RegistryAccess registries) {
        return this.result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return this.result;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.of(Ingredient.EMPTY, this.ingredient);
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<?> getType() {
        return AntarchyObjects.BILE_DIGESTION_RECIPE_TYPE.get();
    }
}
