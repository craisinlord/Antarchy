package com.craisinlord.antarchy.compat.jei;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaFeeding;
import com.craisinlord.antarchy.content.entity.glimmer.GlimmerVariant;
import com.craisinlord.antarchy.content.item.GlimmerBottleItem;
import com.craisinlord.antarchy.content.recipe.AmericanizeRecipe;
import com.craisinlord.antarchy.content.recipe.CustomBrewingRecipes;
import com.craisinlord.antos.content.AntOSObjects;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import com.craisinlord.antarchy.content.block.Fossils;
import com.craisinlord.antarchy.content.fossil.FossilPools;
import com.craisinlord.antarchy.content.fossil.FossilType;
import com.craisinlord.antarchy.content.recipe.BileDigestionRecipe;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.vanilla.IJeiBrewingRecipe;
import mezz.jei.api.recipe.vanilla.IVanillaRecipeFactory;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.item.Item;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

@JeiPlugin
public class AntarchyJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID = Antarchy.id("jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(AntarchyObjects.GLIMMER_BOTTLE.get(), componentSubtype(AntarchyObjects.GLIMMER_VARIANT_COMPONENT.get()));
        registration.registerSubtypeInterpreter(AntOSObjects.FLOPPY_DISK.get(), componentSubtype(AntOSObjects.FLOPPY_DISK_COMPONENT.get()));
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        ItemStack hfcs = new ItemStack(CustomBrewingRecipes.highFructoseCornSyrupItem());
        registration.addRecipeCategories(new AmericanizeJeiRecipeCategory(registration.getJeiHelpers().getGuiHelper(), hfcs));
        registration.addRecipeCategories(new BroodWombJeiRecipeCategory(registration.getJeiHelpers().getGuiHelper(), new ItemStack(AntarchyObjects.BROOD_WOMB.get())));
        registration.addRecipeCategories(new BileDigestionJeiRecipeCategory(registration.getJeiHelpers().getGuiHelper(), bileIcon()));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalysts(BroodWombJeiRecipeCategory.TYPE, AntarchyObjects.BROOD_WOMB.get());
        registration.addRecipeCatalyst(bileIcon(), BileDigestionJeiRecipeCategory.TYPE);
    }

    private static ItemStack bileIcon() {
        return new ItemStack(BuiltInRegistries.ITEM.get(Antarchy.id("bile_bucket")));
    }

    private static List<BroodWombJeiRecipeCategory.Recipe> broodWombRecipes() {
        List<BroodWombJeiRecipeCategory.Recipe> recipes = new ArrayList<>();
        Level level = Minecraft.getInstance().level;
        Map<FossilType, List<EntityType<?>>> pools = FossilPools.all(level);
        for (FossilType fossil : FossilType.values()) {
            List<EntityType<?>> pool = pools.get(fossil);
            if (fossil.stack().isEmpty()) {
                continue;
            }
            for (EntityType<?> type : pool) {
                ItemStack egg = Fossils.spawnEggStack(type);
                if (egg.isEmpty()) {
                    continue;
                }
                recipes.add(new BroodWombJeiRecipeCategory.Recipe(fossil.stack(), egg, pool.size()));
            }
        }
        return recipes;
    }

    private static List<BileDigestionRecipe> bileDigestionRecipes() {
        Level level = Minecraft.getInstance().level;
        if (level == null) {
            return List.of();
        }
        List<BileDigestionRecipe> recipes = new ArrayList<>();
        for (RecipeHolder<BileDigestionRecipe> holder : level.getRecipeManager().getAllRecipesFor(AntarchyObjects.BILE_DIGESTION_RECIPE_TYPE.get())) {
            recipes.add(holder.value());
        }
        return recipes;
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        IVanillaRecipeFactory factory = registration.getVanillaRecipeFactory();
        List<IJeiBrewingRecipe> recipes = new ArrayList<>();

        recipes.add(factory.createBrewingRecipe(
                List.of(new ItemStack(CustomBrewingRecipes.cornItem())),
                CustomBrewingRecipes.waterBottleStack(),
                new ItemStack(CustomBrewingRecipes.highFructoseCornSyrupItem())));

        recipes.add(factory.createBrewingRecipe(
                tagItems(CustomBrewingRecipes.rootsTag()),
                new ItemStack(CustomBrewingRecipes.highFructoseCornSyrupItem()),
                new ItemStack(CustomBrewingRecipes.rootBeerItem())));

        ItemStack glimmerBottleInput = GlimmerBottleItem.create(GlimmerVariant.APPLE_COW);
        recipes.add(factory.createBrewingRecipe(tagItems(AntarchyTags.Items.GLIMMER_AUGMENT_OURANWOOD_DEER),
                glimmerBottleInput, GlimmerBottleItem.create(GlimmerVariant.OURANWOOD_DEER)));
        recipes.add(factory.createBrewingRecipe(tagItems(AntarchyTags.Items.GLIMMER_AUGMENT_FROG),
                glimmerBottleInput, GlimmerBottleItem.create(GlimmerVariant.FROG)));
        recipes.add(factory.createBrewingRecipe(tagItems(AntarchyTags.Items.GLIMMER_AUGMENT_ANT),
                glimmerBottleInput, GlimmerBottleItem.create(GlimmerVariant.ANT)));
        recipes.add(factory.createBrewingRecipe(tagItems(AntarchyTags.Items.GLIMMER_AUGMENT_ELKA),
                glimmerBottleInput, GlimmerBottleItem.create(GlimmerVariant.ELKA)));

        ItemStack glimmerBottleDeer = GlimmerBottleItem.create(GlimmerVariant.OURANWOOD_DEER);
        recipes.add(factory.createBrewingRecipe(tagItems(AntarchyTags.Items.GLIMMER_AUGMENT_APPLE_COW),
                glimmerBottleDeer, GlimmerBottleItem.create(GlimmerVariant.APPLE_COW)));

        List<ItemStack> antzillaSummoning = new ArrayList<>(tagItems(AntarchyTags.Items.ANTZILLA_FOOD));
        antzillaSummoning.add(new ItemStack(AntarchyObjects.FISSION_HEART.get()));
        registration.addItemStackInfo(antzillaSummoning,
                Component.translatable("jei.antarchy.antzilla.info", AntzillaFeeding.FEEDINGS));
        addPage(registration, "crystallized_amber", "crystallized_amber");
        addPage(registration, "brood_womb", "brood_womb");
        addPage(registration, "royal_egg", "prince_egg", "princess_egg");
        addPage(registration, "hercules_horn", "hercules_horn");
        addPage(registration, "broodfruit", "broodfruit");
        addPage(registration, "spirit_apple", "spirit_apple");
        addPage(registration, "duplicator_sapling", "duplicator_sapling");
        addPage(registration, "royal_sapling", "royal_sapling");
        addPage(registration, "nadir_sapling", "nadir_sapling");
        registration.addRecipes(RecipeTypes.BREWING, recipes);
        registration.addRecipes(BroodWombJeiRecipeCategory.TYPE, broodWombRecipes());
        registration.addRecipes(BileDigestionJeiRecipeCategory.TYPE, bileDigestionRecipes());
        if (AntarchySettings.americanizingEnabled()) {
            registration.addRecipes(AmericanizeJeiRecipeCategory.TYPE, List.of(americanizeDisplay()));
        }
    }

    private static AmericanizeJeiRecipeCategory.Recipe americanizeDisplay() {
        List<ItemStack> foods = new ArrayList<>();
        List<ItemStack> results = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack stack = new ItemStack(item);
            if (AmericanizeRecipe.isEligibleFood(stack)) {
                foods.add(stack);
                ItemStack result = stack.copyWithCount(1);
                result.set(AntarchyObjects.AMERICAN_COMPONENT.get(), Unit.INSTANCE);
                results.add(result);
            }
        }

        ItemStack hfcs = new ItemStack(CustomBrewingRecipes.highFructoseCornSyrupItem());
        return new AmericanizeJeiRecipeCategory.Recipe(foods, hfcs, results);
    }

    private static ISubtypeInterpreter<ItemStack> componentSubtype(DataComponentType<?> type) {
        return new ISubtypeInterpreter<>() {
            @Override
            public Object getSubtypeData(ItemStack stack, UidContext context) {
                return stack.get(type);
            }

            @Override
            public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
                Object value = stack.get(type);
                return value == null ? "" : value.toString();
            }
        };
    }

    private static void addPage(IRecipeRegistration registration, String page, String... items) {
        List<ItemStack> stacks = new ArrayList<>();
        for (String item : items) {
            BuiltInRegistries.ITEM.getOptional(Antarchy.id(item)).ifPresent(found -> stacks.add(new ItemStack(found)));
        }
        if (!stacks.isEmpty()) {
            registration.addItemStackInfo(stacks, Component.translatable("jei.antarchy." + page + ".info"));
        }
    }

    private static List<ItemStack> tagItems(TagKey<Item> tag) {
        return List.of(Ingredient.of(tag).getItems());
    }
}
