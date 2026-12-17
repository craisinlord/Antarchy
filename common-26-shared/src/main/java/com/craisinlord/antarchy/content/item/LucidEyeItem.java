package com.craisinlord.antarchy.content.item;

import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageFinder;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisUndersideManager;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

public class LucidEyeItem extends Item {
    private static final int DUNGEON_SEARCH_RADIUS_CHUNKS = 100;

    public LucidEyeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!ThoraxisUndersideManager.isThoraxis(level)) {
            if (!level.isClientSide()) {
                player.sendOverlayMessage(Component.translatable("message.antarchy.lucid_eye.not_thoraxis")
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            return InteractionResult.FAIL;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.CONSUME;
        }

        BlockPos target = findTarget(serverLevel, player);
        if (target == null) {
            player.sendOverlayMessage(Component.translatable("message.antarchy.lucid_eye.nothing_found")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            return InteractionResult.FAIL;
        }

        EyeOfEnder eye = new EyeOfEnder(level, player.getX(), player.getY(0.5D), player.getZ());
        eye.setItem(stack);
        eye.signalTo(Vec3.atLowerCornerOf(target));
        level.gameEvent(GameEvent.PROJECTILE_SHOOT, eye.position(), GameEvent.Context.of(player));
        level.addFreshEntity(eye);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_EYE_LAUNCH,
                SoundSource.NEUTRAL, 0.5F, 0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
        stack.consume(1, player);
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResult.SUCCESS_SERVER;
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
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.antarchy.lucid_eye").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.antarchy.lucid_eye.detail").withStyle(ChatFormatting.DARK_GRAY));
        super.appendHoverText(stack, context, display, tooltip, flag);
    }
}
