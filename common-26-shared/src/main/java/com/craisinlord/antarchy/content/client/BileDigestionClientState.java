package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.content.recipe.BileDigestionRecipe;
import java.util.List;

public final class BileDigestionClientState {
    private static volatile List<BileDigestionRecipe> recipes = List.of();

    private BileDigestionClientState() {
    }

    public static void update(List<BileDigestionRecipe> synced) {
        recipes = List.copyOf(synced);
    }

    public static List<BileDigestionRecipe> recipes() {
        return recipes;
    }
}
