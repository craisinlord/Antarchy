package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.recipe.BileDigestionRecipe;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.RecipeHolder;

public record BileDigestionRecipesPayload(List<BileDigestionRecipe> recipes) implements CustomPacketPayload {
    public static final Type<BileDigestionRecipesPayload> TYPE = new Type<>(Antarchy.id("bile_digestion_recipes"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BileDigestionRecipesPayload> STREAM_CODEC =
            BileDigestionRecipe.STREAM_CODEC.apply(ByteBufCodecs.list())
                    .map(BileDigestionRecipesPayload::new, BileDigestionRecipesPayload::recipes);

    public static void send(ServerPlayer player) {
        List<BileDigestionRecipe> recipes = new ArrayList<>();
        for (RecipeHolder<?> holder : player.level().recipeAccess().getRecipes()) {
            if (holder.value() instanceof BileDigestionRecipe recipe) {
                recipes.add(recipe);
            }
        }
        AntarchyNetwork.sendToPlayer(player, new BileDigestionRecipesPayload(recipes));
    }

    @Override
    public Type<BileDigestionRecipesPayload> type() {
        return TYPE;
    }
}
