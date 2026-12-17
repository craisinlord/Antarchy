package com.craisinlord.antarchy.content.command;

import com.craisinlord.antarchy.content.migration.DimensionResetManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.function.ToIntFunction;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.commands.Commands;

public final class DimensionResetCommand {
    private DimensionResetCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> toggle = Commands.literal("toggle");
        for (String dimension : DimensionResetManager.DIMENSIONS) {
            toggle.then(Commands.literal(dimension).executes(context -> manage(context.getSource(), source -> DimensionResetManager.toggle(source, dimension))));
        }
        dispatcher.register(
                Commands.literal(DimensionResetManager.COMMAND)
                        .executes(context -> manage(context.getSource(), DimensionResetManager::status))
                        .then(Commands.literal("status").executes(context -> manage(context.getSource(), DimensionResetManager::status)))
                        .then(toggle)
                        .then(Commands.literal("confirm").executes(context -> manage(context.getSource(), DimensionResetManager::confirm)))
                        .then(Commands.literal("cancel").executes(context -> manage(context.getSource(), DimensionResetManager::cancel)))
                        .then(Commands.literal("dismiss").executes(context -> manage(context.getSource(), DimensionResetManager::dismiss)))
        );
    }

    private static int manage(CommandSourceStack source, ToIntFunction<CommandSourceStack> command) {
        if (!DimensionResetManager.canManage(source)) {
            source.sendFailure(Component.literal("Only a gamemaster or the single-player owner can manage Antarchy dimension resets."));
            return 0;
        }
        return command.applyAsInt(source);
    }
}
