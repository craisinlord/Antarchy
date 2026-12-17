package com.craisinlord.antarchy.content.command;

import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageBuilder;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageFinder;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageLayout;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisUndersideManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

public final class QueenCageCommand {
    private static final PermissionCheck GAMEMASTERS = new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER);
    private static final double QUEEN_SEARCH = 160.0D;

    private QueenCageCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("antarchy")
                .then(Commands.literal("queen_cage")
                        .requires(Commands.hasPermission(GAMEMASTERS))
                        .then(Commands.literal("build").executes(QueenCageCommand::build))
                        .then(Commands.literal("reset-fight").executes(QueenCageCommand::resetFight))));
    }

    private static int build(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        if (!ThoraxisUndersideManager.isThoraxis(level)) {
            source.sendFailure(Component.literal("The Queen cage can only be built in Thoraxis."));
            return 0;
        }
        QueenCageLayout cage = QueenCageLayout.custom(Mth.floor(source.getPosition().x), Mth.floor(source.getPosition().z));
        if (!QueenCageBuilder.build(level, cage)) {
            source.sendFailure(Component.literal("The Queen cage templates are missing."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Built a Queen cage centred on " + cage.centerX() + ", " + cage.centerZ() + "."), true);
        return 1;
    }

    private static int resetFight(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        if (!ThoraxisUndersideManager.isThoraxis(level)) {
            source.sendFailure(Component.literal("The Queen cage can only be reset in Thoraxis."));
            return 0;
        }
        int x = Mth.floor(source.getPosition().x);
        int z = Mth.floor(source.getPosition().z);
        QueenCageLayout containing = QueenCageLayout.containing(level, source.getPosition().x, source.getPosition().y, source.getPosition().z);
        QueenCageLayout cage = containing == null ? QueenCageFinder.nearestKnown(level, x, z) : containing;
        if (cage == null || QueenCageFinder.distanceSquared(x, z, cage) > QUEEN_SEARCH * QUEEN_SEARCH) {
            source.sendFailure(Component.literal("No Queen cage nearby."));
            return 0;
        }
        BlockPos center = cage.center();
        List<QueenEntity> queens = level.getEntitiesOfClass(QueenEntity.class, new AABB(center).inflate(QueenCageLayout.CAGE_HALF),
                queen -> queen.isAlive() && cage.inCage(queen.getX(), queen.getY(), queen.getZ()));
        for (QueenEntity queen : queens) {
            queen.resetFight();
        }
        int count = queens.size();
        source.sendSuccess(() -> Component.literal("Reset " + count + " Queen fight(s) at the cage."), true);
        return count;
    }
}
