package com.craisinlord.antarchy.content.block.ultimatetrial;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public enum UltimateVaultState implements StringRepresentable {
    INACTIVE("inactive", 6) {
        @Override
        protected void onEnter(ServerLevel level, BlockPos pos, UltimateVaultConfig config, UltimateVaultSharedData sharedData, boolean ominous) {
            sharedData.setDisplayItem(ItemStack.EMPTY);
            UltimateTrialEvents.send(level, UltimateTrialEvents.VAULT_DEACTIVATE, pos, ominous ? 1 : 0);
        }
    },
    ACTIVE("active", 12) {
        @Override
        protected void onEnter(ServerLevel level, BlockPos pos, UltimateVaultConfig config, UltimateVaultSharedData sharedData, boolean ominous) {
            if (!sharedData.hasDisplayItem()) {
                UltimateVaultBlockEntity.Server.cycleDisplayItemFromLootTable(level, this, config, sharedData, pos);
            }
            UltimateTrialEvents.send(level, UltimateTrialEvents.VAULT_ACTIVATE, pos, ominous ? 1 : 0);
        }
    },
    UNLOCKING("unlocking", 12) {
        @Override
        protected void onEnter(ServerLevel level, BlockPos pos, UltimateVaultConfig config, UltimateVaultSharedData sharedData, boolean ominous) {
            level.playSound(null, pos, UltimateTrialRegistry.VAULT_INSERT_ITEM.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    },
    EJECTING("ejecting", 12) {
        @Override
        protected void onEnter(ServerLevel level, BlockPos pos, UltimateVaultConfig config, UltimateVaultSharedData sharedData, boolean ominous) {
            level.playSound(null, pos, UltimateTrialRegistry.VAULT_OPEN_SHUTTER.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        }

        @Override
        protected void onExit(ServerLevel level, BlockPos pos, UltimateVaultConfig config, UltimateVaultSharedData sharedData) {
            level.playSound(null, pos, UltimateTrialRegistry.VAULT_CLOSE_SHUTTER.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    };

    private static final int UPDATE_CONNECTED_PLAYERS_TICK_RATE = 20;
    private static final int DELAY_BETWEEN_EJECTIONS_TICKS = 20;
    private static final int DELAY_AFTER_LAST_EJECTION_TICKS = 20;
    private static final int DELAY_BEFORE_FIRST_EJECTION_TICKS = 20;
    private final String stateName;
    private final int lightLevel;

    UltimateVaultState(String stateName, int lightLevel) {
        this.stateName = stateName;
        this.lightLevel = lightLevel;
    }

    @Override
    public String getSerializedName() {
        return this.stateName;
    }

    public int lightLevel() {
        return this.lightLevel;
    }

    public UltimateVaultState tickAndGetNext(ServerLevel level, BlockPos pos, UltimateVaultConfig config, UltimateVaultServerData serverData, UltimateVaultSharedData sharedData) {
        return switch (this) {
            case INACTIVE -> updateStateForConnectedPlayers(level, pos, config, serverData, sharedData, config.activationRange());
            case ACTIVE -> updateStateForConnectedPlayers(level, pos, config, serverData, sharedData, config.deactivationRange());
            case UNLOCKING -> {
                serverData.pauseStateUpdatingUntil(level.getGameTime() + DELAY_BEFORE_FIRST_EJECTION_TICKS);
                yield EJECTING;
            }
            case EJECTING -> {
                if (serverData.getItemsToEject().isEmpty()) {
                    serverData.markEjectionFinished();
                    yield updateStateForConnectedPlayers(level, pos, config, serverData, sharedData, config.deactivationRange());
                }
                float progress = serverData.ejectionProgress();
                this.ejectResultItem(level, pos, serverData.popNextItemToEject(), progress);
                sharedData.setDisplayItem(serverData.getNextItemToEject());
                boolean last = serverData.getItemsToEject().isEmpty();
                int delay = last ? DELAY_AFTER_LAST_EJECTION_TICKS : DELAY_BETWEEN_EJECTIONS_TICKS;
                serverData.pauseStateUpdatingUntil(level.getGameTime() + delay);
                yield EJECTING;
            }
        };
    }

    private static UltimateVaultState updateStateForConnectedPlayers(ServerLevel level, BlockPos pos, UltimateVaultConfig config,
                                                                     UltimateVaultServerData serverData, UltimateVaultSharedData sharedData, double range) {
        sharedData.updateConnectedPlayersWithinRange(level, pos, serverData, config, range);
        serverData.pauseStateUpdatingUntil(level.getGameTime() + UPDATE_CONNECTED_PLAYERS_TICK_RATE);
        return sharedData.hasConnectedPlayers() ? ACTIVE : INACTIVE;
    }

    public void onTransition(ServerLevel level, BlockPos pos, UltimateVaultState next, UltimateVaultConfig config, UltimateVaultSharedData sharedData, boolean ominous) {
        this.onExit(level, pos, config, sharedData);
        next.onEnter(level, pos, config, sharedData, ominous);
    }

    protected void onEnter(ServerLevel level, BlockPos pos, UltimateVaultConfig config, UltimateVaultSharedData sharedData, boolean ominous) {
    }

    protected void onExit(ServerLevel level, BlockPos pos, UltimateVaultConfig config, UltimateVaultSharedData sharedData) {
    }

    private void ejectResultItem(ServerLevel level, BlockPos pos, ItemStack stack, float progress) {
        DefaultDispenseItemBehavior.spawnItem(level, stack, 2, Direction.UP, Vec3.atBottomCenterOf(pos).relative(Direction.UP, 1.2D));
        UltimateTrialEvents.send(level, UltimateTrialEvents.VAULT_EJECT_ITEM, pos, 0);
        level.playSound(null, pos, UltimateTrialRegistry.VAULT_EJECT_ITEM.get(), SoundSource.BLOCKS, 1.0F, 0.8F + 0.4F * progress);
    }
}
