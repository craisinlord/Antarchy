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
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class BroodWombJeiRecipeCategory implements IRecipeCategory<BroodWombJeiRecipeCategory.Recipe> {
    public static final RecipeType<Recipe> TYPE = RecipeType.create(Antarchy.MODID, "brood_womb", Recipe.class);

    private final IDrawable icon;
    private final IDrawableStatic arrow;

    public record Recipe(ItemStack fossil, ItemStack egg, int poolSize) {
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
                .addItemStack(recipe.fossil());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 148, 4)
                .setOutputSlotBackground()
                .addItemStack(recipe.egg());
    }

    @Override
    public void draw(Recipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphicsExtractor guiGraphics, double mouseX, double mouseY) {
        this.arrow.draw(guiGraphics, 70, 5);
        int minutes = BroodWombBlockEntity.REQUIRED_PROGRESS / 1200;
        Component chance = Component.translatable("jei.antarchy.brood_womb.chance", recipe.poolSize());
        Component time = Component.translatable("jei.antarchy.brood_womb.time", minutes, minutes / 2);
        guiGraphics.text(Minecraft.getInstance().font, chance, 6, 24, 0xFF404040, false);
        guiGraphics.text(Minecraft.getInstance().font, time, 6, 34, 0xFF404040, false);
    }
}
