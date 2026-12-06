package com.craisinlord.antarchy.compat.jei;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.block.entity.BroodWombBlockEntity;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class BroodWombJeiRecipeCategory implements IRecipeCategory<BroodWombJeiRecipeCategory.Recipe> {
    public static final RecipeType<Recipe> TYPE = RecipeType.create(Antarchy.MODID, "brood_womb", Recipe.class);

    private final IDrawable icon;
    private final IDrawableStatic arrow;

    public record Recipe(List<ItemStack> fossils, ItemStack egg, int poolSize, @Nullable float[] chances) {
    }

    public BroodWombJeiRecipeCategory(IGuiHelper guiHelper, ItemStack wombIcon) {
        this.icon = guiHelper.createDrawableItemStack(wombIcon);
        this.arrow = guiHelper.getRecipeArrow();
    }

    @Override
    public RecipeType<Recipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.antarchy.brood_womb");
    }

    @Override
    public int getWidth() {
        return 172;
    }

    @Override
    public int getHeight() {
        return 44;
    }

    @Override
    public IDrawable getIcon() {
        return this.icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Recipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 6, 4)
                .setStandardSlotBackground()
                .addItemStacks(recipe.fossils());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 148, 4)
                .setOutputSlotBackground()
                .addItemStack(recipe.egg());
    }

    @Override
    public void draw(Recipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        this.arrow.draw(guiGraphics, 70, 5);
        int minutes = BroodWombBlockEntity.REQUIRED_PROGRESS / 1200;
        Component chance = recipe.chances() == null
                ? Component.translatable("jei.antarchy.brood_womb.chance", recipe.poolSize())
                : Component.translatable("jei.antarchy.brood_womb.rarity",
                        Component.literal(percent(recipe.chances()[0])),
                        Component.literal(percent(recipe.chances()[1])).withStyle(ChatFormatting.GOLD),
                        Component.literal(percent(recipe.chances()[2])).withStyle(ChatFormatting.DARK_AQUA));
        Component time = Component.translatable("jei.antarchy.brood_womb.time", minutes, minutes / 2);
        guiGraphics.drawString(Minecraft.getInstance().font, chance, 6, 24, 0xFF404040, false);
        guiGraphics.drawString(Minecraft.getInstance().font, time, 6, 34, 0xFF404040, false);
    }

    private static String percent(float chance) {
        float value = chance * 100.0F;
        return value >= 10.0F ? Math.round(value) + "%" : String.format(Locale.ROOT, "%.1f%%", value);
    }
}
