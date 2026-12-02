package com.craisinlord.antarchy.content.block.ultimatetrial;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;

public class UltimateTrialSpawnerBlockEntity extends BlockEntity implements UltimateTrialSpawner.StateAccessor {
    private static final Logger LOGGER = LogUtils.getLogger();
    private UltimateTrialSpawner trialSpawner;

    public UltimateTrialSpawnerBlockEntity(BlockPos pos, BlockState state) {
        super(UltimateTrialRegistry.TRIAL_SPAWNER_BLOCK_ENTITY.get(), pos, state);
        this.trialSpawner = new UltimateTrialSpawner(this, UltimatePlayerDetector.NO_CREATIVE_PLAYERS);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains(UltimateTrialSpawner.NORMAL_CONFIG_TAG_NAME)) {
            CompoundTag merged = tag.getCompound(UltimateTrialSpawner.NORMAL_CONFIG_TAG_NAME).copy();
            tag.put(UltimateTrialSpawner.OMINOUS_CONFIG_TAG_NAME, merged.merge(tag.getCompound(UltimateTrialSpawner.OMINOUS_CONFIG_TAG_NAME)));
        }
        this.trialSpawner.codec().parse(NbtOps.INSTANCE, tag).resultOrPartial(LOGGER::error).ifPresent(spawner -> this.trialSpawner = spawner);
        if (this.level != null) {
            this.markUpdated();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        this.trialSpawner.codec().encodeStart(NbtOps.INSTANCE, this.trialSpawner)
                .get()
                .ifLeft(encoded -> tag.merge((CompoundTag) encoded))
                .ifRight(error -> LOGGER.warn("Failed to encode TrialSpawner {}", error.message()));
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return this.trialSpawner.getData().getUpdateTag(this.getBlockState().getValue(UltimateTrialSpawnerBlock.STATE));
    }

    @Override
    public boolean onlyOpCanSetNbt() {
        return true;
    }

    public void setEntityId(EntityType<?> type, RandomSource random) {
        this.trialSpawner.getData().setEntityId(this.trialSpawner, random, type);
        this.setChanged();
    }

    public UltimateTrialSpawner getTrialSpawner() {
        return this.trialSpawner;
    }

    @Override
    public UltimateTrialSpawnerState getState() {
        return !this.getBlockState().hasProperty(UltimateTrialSpawnerBlock.STATE)
                ? UltimateTrialSpawnerState.INACTIVE
                : this.getBlockState().getValue(UltimateTrialSpawnerBlock.STATE);
    }

    @Override
    public void setState(Level level, UltimateTrialSpawnerState state) {
        this.setChanged();
        level.setBlockAndUpdate(this.worldPosition, this.getBlockState().setValue(UltimateTrialSpawnerBlock.STATE, state));
    }

    @Override
    public void markUpdated() {
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        }
    }
}
