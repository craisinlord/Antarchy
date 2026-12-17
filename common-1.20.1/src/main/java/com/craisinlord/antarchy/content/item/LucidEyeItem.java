package com.craisinlord.antarchy.content.item;

import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageFinder;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisUndersideManager;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jetbrains.annotations.Nullable;

public class LucidEyeItem extends Item {
    private static final int DUNGEON_SEARCH_RADIUS_CHUNKS = 100;

    public LucidEyeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!ThoraxisUndersideManager.isThoraxis(level)) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.antarchy.lucid_eye.not_thoraxis")
                        .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResultHolder.consume(stack);
        }

        BlockPos target = findTarget(serverLevel, player);
        if (target == null) {
            player.displayClientMessage(Component.translatable("message.antarchy.lucid_eye.nothing_found")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return InteractionResultHolder.fail(stack);
        }

        EyeOfEnder eye = new EyeOfEnder(level, player.getX(), player.getY(0.5D), player.getZ());
        eye.setItem(stack);
        eye.signalTo(target);
        level.gameEvent(GameEvent.PROJECTILE_SHOOT, eye.position(), GameEvent.Context.of(player));
        level.addFreshEntity(eye);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_EYE_LAUNCH,
                SoundSource.NEUTRAL, 0.5F, 0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
        level.levelEvent(null, 1003, player.blockPosition(), 0);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        player.swing(hand, true);
        return InteractionResultHolder.success(stack);
    }

    private static BlockPos findTarget(ServerLevel level, Player player) {
        if (ThoraxisUndersideManager.isInUnderside(player)) {
            QueenCageFinder.NearestSite site = QueenCageFinder.findNearestSite(level, player.getBlockX(), player.getBlockZ());
            return site == null ? null : site.marker().getSpawnPos();
        }
        return level.findNearestMapStructure(AntarchyTags.Structures.ULTIMATE_DUNGEONS, player.blockPosition(),
                DUNGEON_SEARCH_RADIUS_CHUNKS, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.antarchy.lucid_eye").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.antarchy.lucid_eye.detail").withStyle(ChatFormatting.DARK_GRAY));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
