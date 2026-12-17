package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.block.ElythiaPalette;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

public final class KrakenRitualManager {
    private static final TagKey<Biome> ELYTHIA_OCEANS = TagKey.create(Registries.BIOME, Antarchy.id("is_elythia_ocean"));
    private static final double OCCUPIED_RANGE = 96.0D;

    private KrakenRitualManager() {
    }

    public static InteractionResult tryStart(Player player, Level level, InteractionHand hand, BlockPos pos) {
        if (!AntarchySettings.krakenRitualEnabled() || player.isSpectator()) {
            return InteractionResult.PASS;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(Items.INK_SAC) || !level.getBlockState(pos).is(ElythiaPalette.block("chiseled_tidestone"))) {
            return InteractionResult.PASS;
        }
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        String failure = failure(serverLevel, pos, stack, serverPlayer);
        if (failure != null) {
            fail(serverLevel, serverPlayer, failure);
            return InteractionResult.CONSUME;
        }
        int cost = AntarchySettings.krakenRitualInkCost();
        int spent = serverPlayer.getAbilities().instabuild ? 0 : cost;
        if (!serverPlayer.getAbilities().instabuild) {
            stack.shrink(cost);
        }
        if (!KrakenEntity.summon(serverLevel, pos.immutable(), spent, serverPlayer.getUUID(), AntarchySettings.krakenWhirlpoolEnabled())) {
            KrakenSummoning.refund(serverLevel, pos, spent);
        }
        return InteractionResult.CONSUME;
    }

    @Nullable
    private static String failure(ServerLevel level, BlockPos pos, ItemStack stack, ServerPlayer player) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return "peaceful";
        }
        if (!level.getBiome(pos).is(ELYTHIA_OCEANS)) {
            return "wrong_site";
        }
        if (!touchesWater(level, pos)) {
            return "no_water";
        }
        if (isOccupied(level, pos)) {
            return "occupied";
        }
        if (!player.getAbilities().instabuild && stack.getCount() < AntarchySettings.krakenRitualInkCost()) {
            return "ink";
        }
        return null;
    }

    private static boolean touchesWater(ServerLevel level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            if (level.getFluidState(pos.relative(direction)).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isOccupied(ServerLevel level, BlockPos pos) {
        AABB area = new AABB(pos).inflate(OCCUPIED_RANGE);
        return !level.getEntities(AntarchyObjects.KRAKEN.get(), area, kraken -> kraken.isAlive()).isEmpty();
    }

    private static void fail(ServerLevel level, ServerPlayer player, String key) {
        Component message = "ink".equals(key)
                ? Component.translatable("message.antarchy.kraken_ritual.ink", AntarchySettings.krakenRitualInkCost())
                : Component.translatable("message.antarchy.kraken_ritual." + key);
        player.displayClientMessage(message.copy().withStyle(ChatFormatting.DARK_AQUA), true);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SQUID_SQUIRT, SoundSource.PLAYERS, 1.0F, 0.6F);
    }
}
