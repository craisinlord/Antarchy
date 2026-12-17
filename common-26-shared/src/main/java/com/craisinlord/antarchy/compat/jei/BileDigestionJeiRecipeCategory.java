package com.craisinlord.antarchy.compat.jei;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.recipe.BileDigestionRecipe;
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

public final class BileDigestionJeiRecipeCategory implements IRecipeCategory<BileDigestionRecipe> {
    public static final RecipeType<BileDigestionRecipe> TYPE = RecipeType.create(Antarchy.MODID, "bile_digestion", BileDigestionRecipe.class);

    private final IDrawable icon;
    private final IDrawableStatic arrow;

    public BileDigestionJeiRecipeCategory(IGuiHelper guiHelper, ItemStack bileIcon) {
        this.icon = guiHelper.createDrawableItemStack(bileIcon);
        this.arrow = guiHelper.getRecipeArrow();
    }

    @Override
    public RecipeType<BileDigestionRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.antarchy.bile_digestion");
    }

    @Override
    public int getWidth() {
        return 100;
    }

    @Override
    public int getHeight() {
        return 32;
    }

    @Override
    public IDrawable getIcon() {
        return this.icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, BileDigestionRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 6, 4)
                .setStandardSlotBackground()
                .addItemStacks(recipe.ingredient().items().map(ItemStack::new).toList());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 76, 4)
                .setOutputSlotBackground()
                .addItemStack(recipe.result());
    }

    @Override
    public void draw(BileDigestionRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphicsExtractor guiGraphics, double mouseX, double mouseY) {
        this.arrow.draw(guiGraphics, 36, 5);
        Component time = Component.translatable("jei.antarchy.bile_digestion.time", String.format("%.1f", recipe.time() / 20.0F));
        guiGraphics.text(Minecraft.getInstance().font, time, 6, 23, 0xFF404040, false);
    }
}
