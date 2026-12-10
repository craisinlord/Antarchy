package com.craisinlord.antarchy.content.command;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.time.LocalDate;

public final class AntarchyVoteReminder {
    private static final String HIDDEN_TAG = "antarchy_moty_2026_hidden";
    private static final LocalDate LAST_ACTIVE_DATE = LocalDate.of(2026, 12, 17);
    private static final String VOTE_URL = "https://overwolfdevs.typeform.com/to/J0rNJZs2?utm_source=cf_site&utm_medium=cta&utm_campaign=moty2026";
    private static final String HIDE_COMMAND = "/antarchy vote hide";

    private AntarchyVoteReminder() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("antarchy")
                .then(Commands.literal("vote")
                        .then(Commands.literal("hide").executes(context -> {
                            Entity entity = context.getSource().getEntity();
                            if (entity instanceof Player player) {
                                player.addTag(HIDDEN_TAG);
                                return 1;
                            }
                            return 0;
                        }))));
    }

    public static void onPlayerLogin(ServerPlayer player, boolean boogalooInstalled) {
        if (player.level().isClientSide() || player.getTags().contains(HIDDEN_TAG)
                || LocalDate.now().isAfter(LAST_ACTIVE_DATE)) {
            return;
        }

        player.sendSystemMessage(message(boogalooInstalled));
    }

    private static Component message(boolean boogalooInstalled) {
        String opening = boogalooInstalled
                ? "Enjoying Integrated Boogaloo and Antarchy?"
                : "Enjoying Antarchy?";
        return Component.literal("[Antarchy] ")
                .withStyle(ChatFormatting.DARK_PURPLE)
                .append(Component.literal(opening + " Vote for Antarchy for Mod of the Year! ")
                        .withStyle(ChatFormatting.GRAY))
                .append(Component.literal("[Vote now]")
                        .withStyle(Style.EMPTY.withColor(ChatFormatting.AQUA).withUnderlined(true)
                                .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, VOTE_URL))))
                .append(Component.literal(" "))
                .append(Component.literal("[Hide]")
                        .withStyle(Style.EMPTY.withColor(ChatFormatting.DARK_GRAY).withUnderlined(true)
                                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, HIDE_COMMAND))));
    }
}
