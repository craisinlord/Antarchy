package com.craisinlord.antarchy.content.block.ultimatetrial;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

public class UltimateVaultBlockEntity extends BlockEntity {
    private static final Logger LOGGER = LogUtils.getLogger();
    private final UltimateVaultServerData serverData = new UltimateVaultServerData();
    private final UltimateVaultSharedData sharedData = new UltimateVaultSharedData();
    private final UltimateVaultClientData clientData = new UltimateVaultClientData();
    private UltimateVaultConfig config = UltimateVaultConfig.createDefault();

    public UltimateVaultBlockEntity(BlockPos pos, BlockState state) {
        super(UltimateTrialRegistry.VAULT_BLOCK_ENTITY.get(), pos, state);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return Util.make(new CompoundTag(), tag -> tag.put(UltimateVaultSharedData.TAG_NAME, encode(UltimateVaultSharedData.CODEC, this.sharedData)));
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put(UltimateVaultConfig.TAG_NAME, encode(UltimateVaultConfig.CODEC, this.config));
        tag.put(UltimateVaultSharedData.TAG_NAME, encode(UltimateVaultSharedData.CODEC, this.sharedData));
        tag.put(UltimateVaultServerData.TAG_NAME, encode(UltimateVaultServerData.CODEC, this.serverData));
    }

    private static <T> Tag encode(Codec<T> codec, T value) {
        return codec.encodeStart(NbtOps.INSTANCE, value).getOrThrow(false, LOGGER::error);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains(UltimateVaultServerData.TAG_NAME)) {
            UltimateVaultServerData.CODEC.parse(NbtOps.INSTANCE, tag.get(UltimateVaultServerData.TAG_NAME)).resultOrPartial(LOGGER::error).ifPresent(this.serverData::set);
        }
        if (tag.contains(UltimateVaultConfig.TAG_NAME)) {
            UltimateVaultConfig.CODEC.parse(NbtOps.INSTANCE, tag.get(UltimateVaultConfig.TAG_NAME)).resultOrPartial(LOGGER::error).ifPresent(parsed -> this.config = parsed);
        }
        if (tag.contains(UltimateVaultSharedData.TAG_NAME)) {
            UltimateVaultSharedData.CODEC.parse(NbtOps.INSTANCE, tag.get(UltimateVaultSharedData.TAG_NAME)).resultOrPartial(LOGGER::error).ifPresent(this.sharedData::set);
        }
    }

    @Nullable
    public UltimateVaultServerData getServerData() {
        return this.level != null && !this.level.isClientSide ? this.serverData : null;
    }

    public UltimateVaultSharedData getSharedData() {
        return this.sharedData;
    }

    public UltimateVaultClientData getClientData() {
        return this.clientData;
    }

    public UltimateVaultConfig getConfig() {
        return this.config;
    }

    public static final class Client {
        private static final int PARTICLE_TICK_RATE = 20;
        private static final float IDLE_PARTICLE_CHANCE = 0.5F;
        private static final float AMBIENT_SOUND_CHANCE = 0.02F;
        private static final int ACTIVATION_PARTICLE_COUNT = 20;
        private static final int DEACTIVATION_PARTICLE_COUNT = 20;

        private Client() {
        }

        public static void tick(Level level, BlockPos pos, BlockState state, UltimateVaultClientData clientData, UltimateVaultSharedData sharedData) {
            clientData.updateDisplayItemSpin();
            if (level.getGameTime() % PARTICLE_TICK_RATE == 0L) {
                emitConnectionParticlesForNearbyPlayers(level, pos, state, sharedData);
            }
            emitIdleParticles(level, pos, sharedData, state.getValue(UltimateVaultBlock.OMINOUS) ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.SMALL_FLAME);
            playIdleSounds(level, pos, sharedData);
        }

        public static void emitActivationParticles(Level level, BlockPos pos, BlockState state, UltimateVaultSharedData sharedData, ParticleOptions particle) {
            emitConnectionParticlesForNearbyPlayers(level, pos, state, sharedData);
            RandomSource random = level.random;
            for (int i = 0; i < ACTIVATION_PARTICLE_COUNT; i++) {
                Vec3 vec = randomPosInsideCage(pos, random);
                level.addParticle(ParticleTypes.SMOKE, vec.x(), vec.y(), vec.z(), 0.0D, 0.0D, 0.0D);
                level.addParticle(particle, vec.x(), vec.y(), vec.z(), 0.0D, 0.0D, 0.0D);
            }
        }

        public static void emitDeactivationParticles(Level level, BlockPos pos, ParticleOptions particle) {
            RandomSource random = level.random;
            for (int i = 0; i < DEACTIVATION_PARTICLE_COUNT; i++) {
                Vec3 vec = randomPosCenterOfCage(pos, random);
                Vec3 speed = new Vec3(random.nextGaussian() * 0.02D, random.nextGaussian() * 0.02D, random.nextGaussian() * 0.02D);
                level.addParticle(particle, vec.x(), vec.y(), vec.z(), speed.x(), speed.y(), speed.z());
            }
        }

        private static void emitIdleParticles(Level level, BlockPos pos, UltimateVaultSharedData sharedData, ParticleOptions particle) {
            RandomSource random = level.getRandom();
            if (random.nextFloat() <= IDLE_PARTICLE_CHANCE) {
                Vec3 vec = randomPosInsideCage(pos, random);
                level.addParticle(ParticleTypes.SMOKE, vec.x(), vec.y(), vec.z(), 0.0D, 0.0D, 0.0D);
                if (shouldDisplayActiveEffects(sharedData)) {
                    level.addParticle(particle, vec.x(), vec.y(), vec.z(), 0.0D, 0.0D, 0.0D);
                }
            }
        }

        private static void emitConnectionParticlesForPlayer(Level level, Vec3 keyhole, Player player) {
            RandomSource random = level.random;
            Vec3 toPlayer = keyhole.vectorTo(player.position().add(0.0D, player.getBbHeight() / 2.0F, 0.0D));
            int count = Mth.nextInt(random, 2, 5);
            for (int i = 0; i < count; i++) {
                Vec3 offset = UltimateTrialSpawnerState.offsetRandom(toPlayer, random, 1.0F);
                level.addParticle(UltimateTrialRegistry.VAULT_CONNECTION.get(), keyhole.x(), keyhole.y(), keyhole.z(), offset.x(), offset.y(), offset.z());
            }
        }

        private static void emitConnectionParticlesForNearbyPlayers(Level level, BlockPos pos, BlockState state, UltimateVaultSharedData sharedData) {
            Set<UUID> players = sharedData.getConnectedPlayers();
            if (players.isEmpty()) {
                return;
            }
            Vec3 keyhole = keyholePos(pos, state.getValue(UltimateVaultBlock.FACING));
            for (UUID uuid : players) {
                Player player = level.getPlayerByUUID(uuid);
                if (player != null && isWithinConnectionRange(pos, sharedData, player)) {
                    emitConnectionParticlesForPlayer(level, keyhole, player);
                }
            }
        }

        private static boolean isWithinConnectionRange(BlockPos pos, UltimateVaultSharedData sharedData, Player player) {
            return player.blockPosition().distSqr(pos) <= Mth.square(sharedData.connectedParticlesRange());
        }

        private static void playIdleSounds(Level level, BlockPos pos, UltimateVaultSharedData sharedData) {
            if (shouldDisplayActiveEffects(sharedData)) {
                RandomSource random = level.getRandom();
                if (random.nextFloat() <= AMBIENT_SOUND_CHANCE) {
                    level.playLocalSound(pos, UltimateTrialRegistry.VAULT_AMBIENT.get(), SoundSource.BLOCKS, random.nextFloat() * 0.25F + 0.75F, random.nextFloat() + 0.5F, false);
                }
            }
        }

        public static boolean shouldDisplayActiveEffects(UltimateVaultSharedData sharedData) {
            return sharedData.hasDisplayItem();
        }

        private static Vec3 randomPosCenterOfCage(BlockPos pos, RandomSource random) {
            return Vec3.atLowerCornerOf(pos).add(Mth.nextDouble(random, 0.4D, 0.6D), Mth.nextDouble(random, 0.4D, 0.6D), Mth.nextDouble(random, 0.4D, 0.6D));
        }

        private static Vec3 randomPosInsideCage(BlockPos pos, RandomSource random) {
            return Vec3.atLowerCornerOf(pos).add(Mth.nextDouble(random, 0.1D, 0.9D), Mth.nextDouble(random, 0.25D, 0.75D), Mth.nextDouble(random, 0.1D, 0.9D));
        }

        private static Vec3 keyholePos(BlockPos pos, Direction facing) {
            return Vec3.atBottomCenterOf(pos).add(facing.getStepX() * 0.5D, 1.75D, facing.getStepZ() * 0.5D);
        }
    }

    public static final class Server {
        private static final int UNLOCKING_DELAY_TICKS = 14;
        private static final int DISPLAY_CYCLE_TICK_RATE = 20;
        private static final int INSERT_FAIL_SOUND_BUFFER_TICKS = 15;

        private Server() {
        }

        public static void tick(ServerLevel level, BlockPos pos, BlockState state, UltimateVaultConfig config, UltimateVaultServerData serverData, UltimateVaultSharedData sharedData) {
            UltimateVaultState vaultState = state.getValue(UltimateVaultBlock.STATE);
            if (shouldCycleDisplayItem(level.getGameTime(), vaultState)) {
                cycleDisplayItemFromLootTable(level, vaultState, config, sharedData, pos);
            }
            BlockState newState = state;
            if (level.getGameTime() >= serverData.stateUpdatingResumesAt()) {
                newState = state.setValue(UltimateVaultBlock.STATE, vaultState.tickAndGetNext(level, pos, config, serverData, sharedData));
                if (!state.equals(newState)) {
                    setVaultState(level, pos, state, newState, config, sharedData);
                }
            }
            if (serverData.isDirty || sharedData.isDirty) {
                BlockEntity.setChanged(level, pos, state);
                if (sharedData.isDirty) {
                    level.sendBlockUpdated(pos, state, newState, 2);
                }
                serverData.isDirty = false;
                sharedData.isDirty = false;
            }
        }

        public static void tryInsertKey(ServerLevel level, BlockPos pos, BlockState state, UltimateVaultConfig config, UltimateVaultServerData serverData,
                                        UltimateVaultSharedData sharedData, Player player, ItemStack stack) {
            UltimateVaultState vaultState = state.getValue(UltimateVaultBlock.STATE);
            if (!canEjectReward(config, vaultState)) {
                return;
            }
            if (!isValidToInsert(config, stack)) {
                playInsertFailSound(level, serverData, pos, UltimateTrialRegistry.VAULT_INSERT_ITEM_FAIL.get());
            } else if (serverData.hasRewardedPlayer(player)) {
                playInsertFailSound(level, serverData, pos, UltimateTrialRegistry.VAULT_REJECT_REWARDED_PLAYER.get());
            } else {
                List<ItemStack> items = resolveItemsToEject(level, config, pos, player);
                if (!items.isEmpty()) {
                    player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(config.keyItem().getCount());
                    }
                    unlock(level, state, pos, config, serverData, sharedData, items);
                    serverData.addToRewardedPlayers(player);
                    sharedData.updateConnectedPlayersWithinRange(level, pos, serverData, config, config.deactivationRange());
                }
            }
        }

        static void setVaultState(ServerLevel level, BlockPos pos, BlockState oldState, BlockState newState, UltimateVaultConfig config, UltimateVaultSharedData sharedData) {
            UltimateVaultState from = oldState.getValue(UltimateVaultBlock.STATE);
            UltimateVaultState to = newState.getValue(UltimateVaultBlock.STATE);
            level.setBlock(pos, newState, 3);
            from.onTransition(level, pos, to, config, sharedData, newState.getValue(UltimateVaultBlock.OMINOUS));
        }

        static void cycleDisplayItemFromLootTable(ServerLevel level, UltimateVaultState vaultState, UltimateVaultConfig config, UltimateVaultSharedData sharedData, BlockPos pos) {
            if (!canEjectReward(config, vaultState)) {
                sharedData.setDisplayItem(ItemStack.EMPTY);
            } else {
                ItemStack stack = getRandomDisplayItemFromLootTable(level, pos, config.overrideLootTableToDisplay().orElse(config.lootTable()));
                sharedData.setDisplayItem(stack);
            }
        }

        private static ItemStack getRandomDisplayItemFromLootTable(ServerLevel level, BlockPos pos, ResourceLocation lootTableId) {
            LootTable lootTable = level.getServer().getLootData().getLootTable(lootTableId);
            LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos)).create(LootContextParamSets.CHEST);
            List<ItemStack> items = lootTable.getRandomItems(params, level.getRandom().nextLong());
            return items.isEmpty() ? ItemStack.EMPTY : Util.getRandom(items, level.getRandom());
        }

        private static void unlock(ServerLevel level, BlockState state, BlockPos pos, UltimateVaultConfig config, UltimateVaultServerData serverData,
                                   UltimateVaultSharedData sharedData, List<ItemStack> items) {
            serverData.setItemsToEject(items);
            sharedData.setDisplayItem(serverData.getNextItemToEject());
            serverData.pauseStateUpdatingUntil(level.getGameTime() + UNLOCKING_DELAY_TICKS);
            setVaultState(level, pos, state, state.setValue(UltimateVaultBlock.STATE, UltimateVaultState.UNLOCKING), config, sharedData);
        }

        private static List<ItemStack> resolveItemsToEject(ServerLevel level, UltimateVaultConfig config, BlockPos pos, Player player) {
            LootTable lootTable = level.getServer().getLootData().getLootTable(config.lootTable());
            LootParams params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                    .withLuck(player.getLuck())
                    .withParameter(LootContextParams.THIS_ENTITY, player)
                    .create(LootContextParamSets.CHEST);
            return lootTable.getRandomItems(params);
        }

        private static boolean canEjectReward(UltimateVaultConfig config, UltimateVaultState vaultState) {
            return !config.lootTable().equals(BuiltInLootTables.EMPTY) && !config.keyItem().isEmpty() && vaultState != UltimateVaultState.INACTIVE;
        }

        private static boolean isValidToInsert(UltimateVaultConfig config, ItemStack stack) {
            return ItemStack.isSameItemSameTags(stack, config.keyItem()) && stack.getCount() >= config.keyItem().getCount();
        }

        private static boolean shouldCycleDisplayItem(long gameTime, UltimateVaultState vaultState) {
            return gameTime % DISPLAY_CYCLE_TICK_RATE == 0L && vaultState == UltimateVaultState.ACTIVE;
        }

        private static void playInsertFailSound(ServerLevel level, UltimateVaultServerData serverData, BlockPos pos, SoundEvent sound) {
            if (level.getGameTime() >= serverData.getLastInsertFailTimestamp() + INSERT_FAIL_SOUND_BUFFER_TICKS) {
                level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
                serverData.setLastInsertFailTimestamp(level.getGameTime());
            }
        }
    }
}
