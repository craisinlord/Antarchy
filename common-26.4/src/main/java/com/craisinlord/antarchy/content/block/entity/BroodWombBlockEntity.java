package com.craisinlord.antarchy.content.block.entity;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.advancement.AntarchyAdvancements;
import com.craisinlord.antarchy.content.block.BroodWombBlock;
import com.craisinlord.antarchy.content.block.Fossils;
import com.craisinlord.antarchy.content.brood.BroodBirth;
import com.craisinlord.antarchy.content.brood.BroodEncounterController;
import com.craisinlord.antarchy.content.brood.BroodEncounterManager;
import com.craisinlord.antarchy.content.brood.BroodEncounterProfile;
import com.craisinlord.antarchy.content.brood.BroodEncounterState;
import com.craisinlord.antarchy.content.brood.BroodVfx;
import com.craisinlord.antarchy.content.fossil.FossilPools;
import com.craisinlord.antarchy.content.fossil.FossilType;
import com.craisinlord.antarchy.content.horde.CavarynHordeManager;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;
import com.craisinlord.antarchy.content.util.BlockSounds;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

public class BroodWombBlockEntity extends BlockEntity implements GeoBlockEntity, WorldlyContainer {
    public static final int REQUIRED_PROGRESS = 20 * 60 * 10;
    private static final int SLOT_FOSSIL = 0;
    private static final int SLOT_FOOD = 1;
    private static final int SLOT_EGG = 2;
    private static final int[] TOP_AND_SIDE_SLOTS = {SLOT_FOSSIL};
    private static final int[] BOTTOM_SLOTS = {SLOT_EGG};
    private static final int SYNC_INTERVAL = 40;
    private static final String REWARD_TAG = "antarchy_womb_reward";
    private static final String REACTION_CONTROLLER = "reaction_controller";
    private static final RawAnimation SEALED_ANIM = RawAnimation.begin().thenLoop("brood_womb_sealed");
    private static final RawAnimation DEFENDING_ANIM = RawAnimation.begin().thenLoop("brood_womb_defending");
    private static final RawAnimation GROWING_ANIM = RawAnimation.begin().thenLoop("brood_womb_growing");
    private static final RawAnimation READY_ANIM = RawAnimation.begin().thenLoop("brood_womb_ready");

    @Nullable
    private BroodEncounterController encounter;

    public BroodEncounterController encounter() {
        return this.encounter;
    }

    private final AnimatableInstanceCache animatableCache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    private FossilType fossil;
    @Nullable
    private Identifier mob;
    private int progress;
    private boolean ready;
    private int tickCounter;
    private long nextEncounterWarning;
    private int lastSignal = -1;
    private float renderedProgress;
    private double lastRenderTime = -1;
    @Nullable
    private UUID incubator;

    public BroodWombBlockEntity(BlockPos pos, BlockState state) {
        super(AntarchyObjects.BROOD_WOMB_BLOCK_ENTITY.get(), pos, state);
    }

    public boolean hostile() {
        return this.encounter != null && this.encounter.state().hostile();
    }

    public boolean idle() {
        return this.phase() == Phase.EMPTY;
    }

    public int eggs() {
        return this.hostile() ? this.encounter.state().visibleEggs() : 0;
    }

    @Nullable
    public BroodBirth birth(float partialTick) {
        if (this.level == null || !this.hostile() || this.encounter.state().queuedPosition() == null) {
            return null;
        }
        var state = this.encounter.state();
        return BroodBirth.of(this.worldPosition, this.getBlockState().getValue(BroodWombBlock.FACING), state.queuedPosition(),
                state.nextBirth(), this.level.getGameTime() + (double) partialTick, state.queuedSlot() < 0 ? this.eggs() : 0);
    }

    @Nullable
    public Identifier unborn() {
        return this.hostile() ? this.encounter.state().queuedType() : null;
    }

    public void stir(ServerLevel level) {
        this.flinch();
        level.playSound(null, this.worldPosition, AntarchySoundEvents.BROOD_WOMB_WARNING.get(), SoundSource.BLOCKS, 0.6F, 0.8F);
    }

    public void warnEncounter(ServerLevel level) {
        if (!this.hostile() || level.getGameTime() < this.nextEncounterWarning) {
            return;
        }
        this.nextEncounterWarning = level.getGameTime() + 30;
        level.playSound(null, this.worldPosition, AntarchySoundEvents.BROOD_WOMB_WARNING.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
        level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, this.worldPosition.getX() + 0.5,
                this.worldPosition.getY() + 1.0, this.worldPosition.getZ() + 0.5, 3, 0.3, 0.5, 0.3, 0);
    }

    public void cancelEncounter(ServerLevel level) {
        var manager = BroodEncounterManager.get(level);
        manager.unregister(this.worldPosition);
        if (this.encounter == null || this.encounter.state().phase()
                == BroodEncounterState.Phase.EXTRACTED) {
            return;
        }
        Set<UUID> owned = new HashSet<>(this.encounter.state().required().keySet());
        owned.addAll(this.encounter.state().bonus());
        for (var id : owned) {
            var entity = level.getEntity(id);
            if (entity != null) {
                entity.discard();
                manager.forget(id);
            } else {
                manager.retire(id);
            }
        }
        this.encounter.state().phase(BroodEncounterState.Phase.EXTRACTED);
        this.setChanged();
    }

    public void completeEncounter(ServerLevel level) {
        if (this.encounter == null || !this.encounter.state().claimReward()) {
            return;
        }
        var key = ResourceKey.create(Registries.LOOT_TABLE,
                this.encounter.profile().reward());
        var table = level.getServer().reloadableRegistries().getLootTable(key);
        var params = new LootParams.Builder(level)
                .create(LootContextParamSets.EMPTY);
        int rolls = Math.max(1, this.encounter.state().fighters().size());
        List<ItemStack> rewards = new ArrayList<>();
        for (int i = 0; i < rolls; i++) {
            rewards.addAll(table.getRandomItems(params));
        }
        for (int eaten = this.encounter.state().foodConsumed(); eaten > 0; eaten--) {
            rewards.add(new ItemStack(BuiltInRegistries.ITEM.getValue(
                    Antarchy.id(level.getRandom().nextBoolean() ? "raw_uranium" : "raw_titanium"))));
        }
        BroodVfx.reward(level, this.worldPosition,
                this.getBlockState().getValue(BroodWombBlock.FACING));
        this.encounter.finish(level);
        level.playSound(null, this.worldPosition, AntarchySoundEvents.BROOD_WOMB_CLEARED.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        this.encounter.cooldown(level);
        this.setChanged();
        for (ItemStack stack : rewards) {
            this.dropReward(level, stack);
        }
    }

    private void dropReward(ServerLevel level, ItemStack stack) {
        ItemEntity item = new ItemEntity(level, this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 0.5D,
                this.worldPosition.getZ() + 0.5D, stack, level.getRandom().triangle(0.0D, 0.11D),
                0.2D, level.getRandom().triangle(0.0D, 0.11D));
        item.addTag(REWARD_TAG);
        level.addFreshEntity(item);
    }

    public static boolean isReward(ItemEntity item) {
        return item.entityTags().contains(REWARD_TAG);
    }

    public enum Phase {
        EMPTY,
        GROWING,
        READY
    }

    public Phase phase() {
        if (this.ready && this.mob != null) {
            return Phase.READY;
        }
        return this.fossil != null ? Phase.GROWING : Phase.EMPTY;
    }

    public float renderedProgress(float partialTick) {
        double now = this.level == null ? 0 : this.level.getGameTime() + (double) partialTick;
        float target = this.progressFraction();
        if (this.lastRenderTime < 0) {
            this.renderedProgress = target;
        } else {
            double elapsed = Math.clamp(now - this.lastRenderTime, 0, 10);
            this.renderedProgress += (target - this.renderedProgress) * (float) (1 - Math.exp(-elapsed / 4));
        }
        this.lastRenderTime = now;
        return this.renderedProgress;
    }

    public float progressFraction() {
        if (this.hostile()) {
            return this.encounter.charge();
        }
        return Math.min(1.0F, this.progress / (float) REQUIRED_PROGRESS);
    }

    @Nullable
    public Identifier mob() {
        return this.mob;
    }

    public void arm(BroodEncounterProfile profile) {
        this.encounter = new BroodEncounterController(this, profile, new BroodEncounterState());
        this.setChanged();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BroodWombBlockEntity womb) {
        if (level instanceof ServerLevel serverLevel) {
            womb.tickServer(serverLevel, pos);
        }
    }

    private void tickServer(ServerLevel level, BlockPos pos) {
        this.tickCounter++;
        if (this.encounter != null) {
            this.encounter.tick(level);
        }
        if (this.hostile()) {
            this.updateSignal(level, pos);
            return;
        }
        if (this.ready && this.mob != null) {
            this.releaseEgg(level);
            this.updateSignal(level, pos);
            return;
        }
        if (this.tickCounter % 10 == 0 && this.phase() == Phase.EMPTY) {
            this.eatNearbyItems(level, pos);
        }
        if (this.fossil != null && this.mob == null && !this.pickMob(level)) {
            return;
        }
        if (this.phase() == Phase.GROWING) {
            int speed = CavarynHordeManager.isCavaryn(level) ? 2 : 1;
            this.progress += speed;
            level.blockEntityChanged(pos);
            if (this.progress >= REQUIRED_PROGRESS) {
                this.becomeReady(level, pos);
            }
        }
        if (this.tickCounter % SYNC_INTERVAL == 0 && this.phase() == Phase.GROWING) {
            this.sync();
        }
        this.updateSignal(level, pos);
    }

    private void eatNearbyItems(ServerLevel level, BlockPos pos) {
        AABB mouth = new AABB(pos).expandTowards(0.0D, 1.0D, 0.0D).inflate(0.35D, 0.0D, 0.35D);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, mouth, item -> item.isAlive() && !isReward(item))) {
            ItemStack stack = item.getItem();
            FossilType type = FossilType.of(stack);
            if (type != null && this.phase() == Phase.EMPTY) {
                this.load(type);
                stack.shrink(1);
                level.playSound(null, pos, BlockSounds.vanilla("block.honey_block.place"), SoundSource.BLOCKS, 1.0F, 0.6F);
                this.pickMob(level);
            }
            if (stack.isEmpty()) {
                item.discard();
            }
        }
    }

    private boolean pickMob(ServerLevel level) {
        EntityType<?> picked = this.fossil == null ? null : FossilPools.pick(this.fossil, level, level.getRandom());
        if (picked == null) {
            if (this.fossil != null) {
                ItemStack fossilStack = this.fossilStack();
                this.reset();
                this.spawnItem(level, this.worldPosition, fossilStack);
                this.setChangedAndSync();
            }
            return false;
        }
        this.mob = BuiltInRegistries.ENTITY_TYPE.getKey(picked);
        this.setChangedAndSync();
        return true;
    }

    private void becomeReady(ServerLevel level, BlockPos pos) {
        this.progress = REQUIRED_PROGRESS;
        this.ready = true;
        this.fossil = null;
        level.playSound(null, pos, SoundEvents.SNIFFER_EGG_HATCH, SoundSource.BLOCKS, 1.0F, 0.7F);
        this.releaseEgg(level);
    }

    private void reset() {
        this.incubator = null;
        this.fossil = null;
        this.mob = null;
        this.ready = false;
        this.progress = 0;
    }

    private void updateSignal(Level level, BlockPos pos) {
        int signal = this.comparatorSignal();
        if (signal != this.lastSignal) {
            this.lastSignal = signal;
            Block block = this.getBlockState().getBlock();
            level.updateNeighbourForOutputSignal(pos, block);
            level.updateNeighbourForOutputSignal(pos.above(), block);
        }
    }

    public int comparatorSignal() {
        if (this.hostile()) {
            return (int) (this.encounter.charge() * 15);
        }
        return switch (this.phase()) {
            case EMPTY -> 0;
            case READY -> 15;
            case GROWING -> 1 + Math.min(13, (int) (this.progressFraction() * 14.0F));
        };
    }

    public InteractionResult useItem(Player player, InteractionHand hand, ItemStack stack) {
        if (this.hostile()) {
            if (this.level instanceof ServerLevel serverLevel) {
                this.encounter.wake(serverLevel);
            }
            return InteractionResult.SUCCESS;
        }
        Level level = this.level;
        if (level == null) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        FossilType type = FossilType.of(stack);
        if (type != null) {
            if (this.phase() != Phase.EMPTY) {
                if (!level.isClientSide()) {
                    this.reject();
                }
                return InteractionResult.CONSUME;
            }
            if (!level.isClientSide()) {
                this.load(type);
                this.incubator = player.getUUID();
                stack.consume(1, player);
                level.playSound(null, this.worldPosition, BlockSounds.vanilla("block.honey_block.place"), SoundSource.BLOCKS, 1.0F, 0.6F);
                this.pickMob((ServerLevel) level);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    private ItemStack fossilStack() {
        return this.fossil == null ? ItemStack.EMPTY : this.fossil.stack();
    }

    private void load(FossilType type) {
        this.fossil = type;
        this.mob = null;
        this.ready = false;
        this.progress = 0;
        this.setChangedAndSync();
    }

    private void releaseEgg(ServerLevel level) {
        ItemStack egg = Fossils.spawnEggStack(this.mob);
        var owner = this.incubator;
        this.reset();
        this.spawnItem(level, this.worldPosition, egg);
        level.playSound(null, this.worldPosition, AntarchySoundEvents.BROOD_WOMB_RUPTURE.get(),
                SoundSource.BLOCKS, 0.7F, 1.1F);
        if (owner != null && !egg.isEmpty()) {
            var player = level.getServer().getPlayerList().getPlayer(owner);
            if (player != null && !player.isCreative() && !player.isSpectator()) {
                AntarchyAdvancements.award(player,
                        Antarchy.id("born_again"));
            }
        }
        this.setChangedAndSync();
    }

    private void spawnItem(Level level, BlockPos pos, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        ItemEntity item = new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 0.6D, pos.getZ() + 0.5D, stack);
        var facing = this.getBlockState().getValue(BroodWombBlock.FACING);
        item.setPos(pos.getX() + 0.5 + facing.getStepX() * 0.9, pos.getY() + 0.8,
                pos.getZ() + 0.5 + facing.getStepZ() * 0.9);
        item.setDeltaMovement(facing.getStepX() * 0.12, 0.15, facing.getStepZ() * 0.12);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    public void dropContents(Level level, BlockPos pos) {
        if (level.isClientSide()) {
            return;
        }
        if (this.phase() == Phase.READY) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), Fossils.spawnEggStack(this.mob));
        } else if (this.fossil != null) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), this.fossilStack());
        }
        this.reset();
    }

    public void animateWake() {
        this.triggerAnim(REACTION_CONTROLLER, "wake");
    }

    public void flinch() {
        this.triggerAnim(REACTION_CONTROLLER, "flinch");
    }

    public void animateWaveCleared() {
        this.triggerAnim(REACTION_CONTROLLER, "wave");
    }

    public void animateReward() {
        this.triggerAnim(REACTION_CONTROLLER, "reward");
    }

    public void poke() {
        if (this.level == null) {
            return;
        }
        switch (this.phase()) {
            case EMPTY -> this.level.playSound(null, this.worldPosition, BlockSounds.vanilla("block.honey_block.hit"), SoundSource.BLOCKS, 0.8F, 0.5F);
            case READY -> this.level.playSound(null, this.worldPosition, AntarchySoundEvents.BROOD_WOMB_THRESHOLD.get(), SoundSource.BLOCKS, 0.6F, 1.2F);
            case GROWING -> this.level.playSound(null, this.worldPosition, SoundEvents.WARDEN_HEARTBEAT, SoundSource.BLOCKS, 0.7F, 1.4F);
        }
    }

    private void reject() {
        if (this.level != null) {
            this.level.playSound(null, this.worldPosition, SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.BLOCKS, 0.8F, 0.5F);
        }
    }

    private void sync() {
        if (this.level != null) {
            BlockState state = this.getBlockState();
            this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    private void setChangedAndSync() {
        this.setChanged();
        this.sync();
    }

    @Override
    public int getContainerSize() {
        return 3;
    }

    @Override
    public boolean isEmpty() {
        return this.phase() == Phase.EMPTY;
    }

    @Override
    public ItemStack getItem(int slot) {
        return switch (slot) {
            case SLOT_FOSSIL -> this.fossil != null ? this.fossilStack() : ItemStack.EMPTY;
            case SLOT_EGG -> this.phase() == Phase.READY ? Fossils.spawnEggStack(this.mob) : ItemStack.EMPTY;
            default -> ItemStack.EMPTY;
        };
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (slot != SLOT_EGG || amount <= 0 || this.phase() != Phase.READY) {
            return ItemStack.EMPTY;
        }
        ItemStack egg = Fossils.spawnEggStack(this.mob);
        this.reset();
        if (this.level != null) {
            this.level.playSound(null, this.worldPosition, BlockSounds.vanilla("block.honey_block.break"), SoundSource.BLOCKS, 0.8F, 0.6F);
        }
        this.setChangedAndSync();
        return egg;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return this.removeItem(slot, 1);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (this.hostile()) {
            return;
        }
        if (stack.isEmpty()) {
            if (slot == SLOT_FOSSIL && this.fossil != null || slot == SLOT_EGG && this.phase() == Phase.READY) {
                this.reset();
                this.setChangedAndSync();
            }
            return;
        }
        if (slot == SLOT_FOSSIL) {
            FossilType type = FossilType.of(stack);
            if (type != null && this.phase() == Phase.EMPTY) {
                this.load(type);
            }
        } else if (slot == SLOT_EGG && stack.getItem() instanceof SpawnEggItem egg) {
            this.fossil = null;
            this.mob = BuiltInRegistries.ENTITY_TYPE.getKey(TypedEntityData.getType(stack));
            this.ready = true;
            this.progress = REQUIRED_PROGRESS;
            this.setChangedAndSync();
        }
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (this.hostile()) {
            return false;
        }
        return switch (slot) {
            case SLOT_FOSSIL -> FossilType.of(stack) != null && this.phase() == Phase.EMPTY;
            default -> false;
        };
    }

    @Override
    public boolean stillValid(Player player) {
        return false;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (this.level instanceof ServerLevel serverLevel) {
            this.cancelEncounter(serverLevel);
            this.dropContents(serverLevel, pos);
        }
    }

    @Override
    public void clearContent() {
        this.reset();
        this.setChanged();
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        if (this.hostile()) {
            return new int[0];
        }
        return side == Direction.DOWN ? BOTTOM_SLOTS : TOP_AND_SIDE_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction direction) {
        return direction != Direction.DOWN && this.canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return slot == SLOT_EGG && direction == Direction.DOWN && this.phase() == Phase.READY;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<BroodWombBlockEntity>("main_controller", state -> {
            if (this.hostile()) {
                return switch (this.encounter.state().phase()) {
                    case SEALED -> state.setAndContinue(SEALED_ANIM);
                    case WAKING, DEFENDERS, RUPTURING, FINISHER -> state.setAndContinue(DEFENDING_ANIM);
                    default -> PlayState.STOP;
                };
            }
            return switch (this.phase()) {
            case GROWING -> state.setAndContinue(GROWING_ANIM);
            case READY -> state.setAndContinue(READY_ANIM);
            case EMPTY -> PlayState.STOP;
            };
        }));
        controllers.add(new AnimationController<BroodWombBlockEntity>(REACTION_CONTROLLER, 0, state -> PlayState.STOP)
                .triggerableAnim("wake", RawAnimation.begin().thenPlay("brood_womb_wake"))
                .triggerableAnim("flinch", RawAnimation.begin().thenPlay("brood_womb_flinch"))
                .triggerableAnim("wave", RawAnimation.begin().thenPlay("brood_womb_wave"))
                .triggerableAnim("reward", RawAnimation.begin().thenPlay("brood_womb_reward")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animatableCache;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        CompoundTag tag = input.read("BroodData", CompoundTag.CODEC).orElseGet(CompoundTag::new);
        input.read("BroodProfile", CompoundTag.CODEC).ifPresent(profile -> tag.put("BroodProfile", profile));
        this.encounter = null;
        if (tag.contains("BroodProfile")) {
            var profile = BroodEncounterProfile.load(tag.getCompound("BroodProfile").orElseThrow());
            var state = tag.contains("BroodEncounter")
                    ? BroodEncounterState.load(tag.getCompound("BroodEncounter").orElseThrow())
                    : new BroodEncounterState();
            this.encounter = new BroodEncounterController(this, profile, state);
        }
        this.incubator = tag.read("Incubator", UUIDUtil.CODEC).orElse(null);
        this.fossil = FossilType.byName(tag.getStringOr("Fossil", ""));
        this.mob = tag.contains("Mob") ? Identifier.tryParse(tag.getStringOr("Mob", "")) : null;
        this.progress = tag.getIntOr("Progress", 0);
        this.ready = tag.getBooleanOr("Ready", false);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tag = new CompoundTag();
        if (this.encounter != null) {
            tag.put("BroodProfile", this.encounter.profile().save());
            tag.put("BroodEncounter", this.encounter.state().save());
        }
        if (this.fossil != null) {
            tag.putString("Fossil", this.fossil.serializedName());
        }
        if (this.mob != null) {
            tag.putString("Mob", this.mob.toString());
        }
        if (this.incubator != null) { tag.store("Incubator", UUIDUtil.CODEC, this.incubator); }
        tag.putInt("Progress", this.progress);
        tag.putBoolean("Ready", this.ready);
        output.store("BroodData", CompoundTag.CODEC, tag);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return this.saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
