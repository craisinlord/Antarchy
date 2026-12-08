package com.craisinlord.antarchy.content.block.entity;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.block.Fossils;
import com.craisinlord.antarchy.content.fossil.FossilPools;
import com.craisinlord.antarchy.content.fossil.FossilRarity;
import com.craisinlord.antarchy.content.fossil.FossilType;
import com.craisinlord.antarchy.content.horde.CavarynHordeManager;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class BroodWombBlockEntity extends BlockEntity implements GeoBlockEntity, WorldlyContainer {
    public static final int REQUIRED_PROGRESS = 20 * 60 * 10;
    public static final int FOOD_PER_EGG = 8;
    public static final int MAX_FOOD = 16;
    private static final int PROGRESS_PER_FOOD = REQUIRED_PROGRESS / FOOD_PER_EGG;
    private static final int SLOT_FOSSIL = 0;
    private static final int SLOT_FOOD = 1;
    private static final int SLOT_EGG = 2;
    private static final int[] TOP_AND_SIDE_SLOTS = {SLOT_FOSSIL, SLOT_FOOD};
    private static final int[] BOTTOM_SLOTS = {SLOT_EGG};
    private static final int SYNC_INTERVAL = 40;
    private static final int HORDE_ATTENTION_INTERVAL = 20 * 30;
    private static final double HORDE_RADIUS = 48.0D;
    private static final float HORDE_HUNT_PRESSURE = 0.5F;
    private static final int HIT_COOLDOWN = 40;
    private static final int HIT_SETBACK = REQUIRED_PROGRESS / 20;
    private static final RawAnimation GROWING_ANIM = RawAnimation.begin().thenLoop("brood_womb_growing");
    private static final RawAnimation READY_ANIM = RawAnimation.begin().thenLoop("brood_womb_ready");

    private final AnimatableInstanceCache animatableCache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    private FossilType fossil;
    private FossilRarity fossilRarity = FossilRarity.COMMON;
    @Nullable
    private ResourceLocation mob;
    private int progress;
    private int food;
    private int fedProgress;
    private boolean ready;
    private int tickCounter;
    private int hitCooldown;
    private int lastSignal = -1;
    @Nullable
    private Entity displayEntity;
    @Nullable
    private ResourceLocation displayEntityFor;

    public BroodWombBlockEntity(BlockPos pos, BlockState state) {
        super(AntarchyObjects.BROOD_WOMB_BLOCK_ENTITY.get(), pos, state);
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

    public float progressFraction() {
        return Math.min(1.0F, this.progress / (float) REQUIRED_PROGRESS);
    }

    @Nullable
    public ResourceLocation mob() {
        return this.mob;
    }

    public void setPregrown(FossilType type, FossilRarity rarity, int progress, int food) {
        this.fossil = type;
        this.fossilRarity = rarity;
        this.mob = null;
        this.ready = false;
        this.progress = Math.max(0, Math.min(REQUIRED_PROGRESS - 1, progress));
        this.food = Math.max(0, Math.min(MAX_FOOD, food));
        this.fedProgress = 0;
        this.setChanged();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BroodWombBlockEntity womb) {
        if (level instanceof ServerLevel serverLevel) {
            womb.tickServer(serverLevel, pos);
        }
    }

    private void tickServer(ServerLevel level, BlockPos pos) {
        this.tickCounter++;
        if (this.hitCooldown > 0) {
            this.hitCooldown--;
        }
        if (this.tickCounter % 10 == 0) {
            this.eatNearbyItems(level, pos);
        }
        if (this.fossil != null && this.mob == null && !this.pickMob(level)) {
            return;
        }
        if (this.phase() == Phase.GROWING) {
            boolean cavaryn = CavarynHordeManager.isCavaryn(level);
            int speed = cavaryn ? 2 : 1;
            if (this.fedProgress <= 0 && this.food > 0) {
                this.food--;
                this.fedProgress += PROGRESS_PER_FOOD;
                this.setChanged();
            }
            if (this.fedProgress > 0) {
                this.progress += speed;
                this.fedProgress -= speed;
                level.blockEntityChanged(pos);
                if (this.progress >= REQUIRED_PROGRESS) {
                    this.becomeReady(level, pos);
                }
            }
            if (cavaryn && this.phase() == Phase.GROWING) {
                this.tickHorde(level, pos);
            }
        }
        if (this.tickCounter % SYNC_INTERVAL == 0 && this.phase() == Phase.GROWING) {
            this.sync();
        }
        this.updateSignal(level, pos);
    }

    private void eatNearbyItems(ServerLevel level, BlockPos pos) {
        AABB mouth = new AABB(pos).expandTowards(0.0D, 1.0D, 0.0D).inflate(0.35D, 0.0D, 0.35D);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, mouth, ItemEntity::isAlive)) {
            ItemStack stack = item.getItem();
            FossilType type = FossilType.of(stack);
            if (type != null && this.phase() == Phase.EMPTY) {
                this.load(type, FossilRarity.of(stack));
                stack.shrink(1);
                level.playSound(null, pos, SoundEvents.HONEY_BLOCK_PLACE, SoundSource.BLOCKS, 1.0F, 0.6F);
                this.pickMob(level);
            } else if (stack.is(AntarchyTags.Items.BROOD_WOMB_FOOD) && this.food < MAX_FOOD) {
                int eaten = Math.min(stack.getCount(), MAX_FOOD - this.food);
                this.food += eaten;
                stack.shrink(eaten);
                level.playSound(null, pos, SoundEvents.GENERIC_EAT, SoundSource.BLOCKS, 0.8F, 0.6F);
                this.setChangedAndSync();
            }
            if (stack.isEmpty()) {
                item.discard();
            }
        }
    }

    private void tickHorde(ServerLevel level, BlockPos pos) {
        if (this.tickCounter % HORDE_ATTENTION_INTERVAL == 0) {
            CavarynHordeManager.addAttentionNear(level, pos, HORDE_RADIUS, 1);
        }
        if (this.tickCounter % 20 != 0 || CavarynHordeManager.pressureNear(level, pos, HORDE_RADIUS) < HORDE_HUNT_PRESSURE) {
            return;
        }
        Vec3 center = Vec3.atBottomCenterOf(pos);
        List<Monster> hunters = level.getEntitiesOfClass(Monster.class, new AABB(pos).inflate(24.0D), Monster::isAlive);
        for (Monster hunter : hunters) {
            double distanceSqr = hunter.distanceToSqr(center.x, center.y + 0.5D, center.z);
            if (distanceSqr <= 2.5D * 2.5D) {
                if (this.hitCooldown <= 0) {
                    this.hitCooldown = HIT_COOLDOWN;
                    hunter.swing(InteractionHand.MAIN_HAND);
                    this.takeHit(level, pos);
                    if (this.phase() != Phase.GROWING) {
                        return;
                    }
                }
            } else if (hunter.getTarget() == null && hunter.getNavigation().isDone()) {
                hunter.getNavigation().moveTo(center.x, center.y, center.z, 1.0D);
            }
        }
    }

    private void takeHit(ServerLevel level, BlockPos pos) {
        this.progress = Math.max(0, this.progress - HIT_SETBACK);
        level.playSound(null, pos, SoundEvents.SLIME_HURT, SoundSource.BLOCKS, 1.0F, 0.6F);
        level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, pos.getX() + 0.5D, pos.getY() + 1.2D, pos.getZ() + 0.5D, 4, 0.3D, 0.4D, 0.3D, 0.1D);
        if (this.progress <= 0 && this.fossil != null) {
            ItemStack fossilStack = this.fossilStack();
            this.reset();
            this.spawnItem(level, pos, fossilStack);
            level.playSound(null, pos, SoundEvents.SLIME_DEATH, SoundSource.BLOCKS, 1.0F, 0.6F);
        }
        this.setChangedAndSync();
    }

    private boolean pickMob(ServerLevel level) {
        EntityType<?> picked = this.fossil == null ? null : FossilPools.pick(this.fossil, this.fossilRarity, level, level.random);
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

    public void setPregrownMob(FossilType type, FossilRarity rarity, ResourceLocation mob, int progress, int food) {
        this.setPregrown(type, rarity, progress, food);
        this.mob = mob;
        this.setChanged();
    }

    private void becomeReady(ServerLevel level, BlockPos pos) {
        this.progress = REQUIRED_PROGRESS;
        this.fedProgress = 0;
        this.ready = true;
        this.fossil = null;
        level.playSound(null, pos, SoundEvents.SNIFFER_EGG_HATCH, SoundSource.BLOCKS, 1.0F, 0.7F);
        this.setChangedAndSync();
    }

    private void reset() {
        this.fossil = null;
        this.mob = null;
        this.ready = false;
        this.progress = 0;
        this.fedProgress = 0;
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
        return switch (this.phase()) {
            case EMPTY -> 0;
            case READY -> 15;
            case GROWING -> 1 + Math.min(13, (int) (this.progressFraction() * 14.0F));
        };
    }

    public ItemInteractionResult useItem(Player player, InteractionHand hand, ItemStack stack) {
        Level level = this.level;
        if (level == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.getItem() instanceof ShearsItem) {
            Phase phase = this.phase();
            if (phase == Phase.EMPTY) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (!level.isClientSide) {
                if (phase == Phase.READY) {
                    this.split((ServerLevel) level);
                } else {
                    this.abort((ServerLevel) level, player);
                }
                stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        FossilType type = FossilType.of(stack);
        if (type != null) {
            if (this.phase() != Phase.EMPTY) {
                if (!level.isClientSide) {
                    player.displayClientMessage(Component.translatable("block.antarchy.brood_womb.occupied"), true);
                }
                return ItemInteractionResult.CONSUME;
            }
            if (!level.isClientSide) {
                this.load(type, FossilRarity.of(stack));
                stack.consume(1, player);
                level.playSound(null, this.worldPosition, SoundEvents.HONEY_BLOCK_PLACE, SoundSource.BLOCKS, 1.0F, 0.6F);
                this.pickMob((ServerLevel) level);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.is(AntarchyTags.Items.BROOD_WOMB_FOOD)) {
            if (this.food >= MAX_FOOD) {
                if (!level.isClientSide) {
                    player.displayClientMessage(Component.translatable("block.antarchy.brood_womb.full"), true);
                }
                return ItemInteractionResult.CONSUME;
            }
            if (!level.isClientSide) {
                this.food++;
                stack.consume(1, player);
                level.playSound(null, this.worldPosition, SoundEvents.GENERIC_EAT, SoundSource.BLOCKS, 0.8F, 0.6F);
                this.setChangedAndSync();
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private ItemStack fossilStack() {
        return this.fossil == null ? ItemStack.EMPTY : this.fossil.stack(this.fossilRarity);
    }

    private void load(FossilType type, FossilRarity rarity) {
        this.fossil = type;
        this.fossilRarity = rarity;
        this.mob = null;
        this.ready = false;
        this.progress = 0;
        this.fedProgress = 0;
        this.setChangedAndSync();
    }

    public boolean shearReady() {
        if (this.phase() != Phase.READY || !(this.level instanceof ServerLevel serverLevel)) {
            return false;
        }
        this.split(serverLevel);
        return true;
    }

    private void split(ServerLevel level) {
        ItemStack egg = Fossils.spawnEggStack(this.mob);
        this.reset();
        this.spawnItem(level, this.worldPosition, egg);
        level.playSound(null, this.worldPosition, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 1.0F, 0.8F);
        level.playSound(null, this.worldPosition, SoundEvents.HONEY_BLOCK_BREAK, SoundSource.BLOCKS, 1.0F, 0.6F);
        this.setChangedAndSync();
    }

    private void abort(ServerLevel level, Player player) {
        ItemStack fossilStack = this.fossil == null ? ItemStack.EMPTY : this.fossilStack();
        this.reset();
        if (!fossilStack.isEmpty() && !player.addItem(fossilStack)) {
            this.spawnItem(level, this.worldPosition, fossilStack);
        }
        level.playSound(null, this.worldPosition, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 1.0F, 1.1F);
        level.playSound(null, this.worldPosition, SoundEvents.SLIME_DEATH, SoundSource.BLOCKS, 0.7F, 0.8F);
        this.setChangedAndSync();
    }

    private void spawnItem(Level level, BlockPos pos, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        ItemEntity item = new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 0.6D, pos.getZ() + 0.5D, stack);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    public void dropContents(Level level, BlockPos pos) {
        if (level.isClientSide) {
            return;
        }
        if (this.phase() == Phase.READY) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), Fossils.spawnEggStack(this.mob));
        } else if (this.fossil != null) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), this.fossilStack());
        }
        this.reset();
    }

    public Component statusMessage() {
        Component foodLine = Component.translatable("block.antarchy.brood_womb.food", this.food, MAX_FOOD);
        return switch (this.phase()) {
            case EMPTY -> Component.translatable("block.antarchy.brood_womb.status.empty", foodLine);
            case READY -> Component.translatable("block.antarchy.brood_womb.status.ready");
            case GROWING -> {
                int percent = (int) (this.progressFraction() * 100.0F);
                int speed = this.level != null && CavarynHordeManager.isCavaryn(this.level) ? 2 : 1;
                int fedTicks = (this.fedProgress + this.food * PROGRESS_PER_FOOD) / speed;
                if (fedTicks <= 0) {
                    yield Component.translatable("block.antarchy.brood_womb.status.hungry", percent);
                }
                int minutes = Math.max(1, (fedTicks + 1199) / 1200);
                yield Component.translatable("block.antarchy.brood_womb.status.growing", percent, minutes);
            }
        };
    }

    @Nullable
    public Entity displayEntity(Level level) {
        if (this.mob == null || this.phase() == Phase.EMPTY) {
            this.displayEntity = null;
            this.displayEntityFor = null;
            return null;
        }
        if (this.displayEntity == null || !this.mob.equals(this.displayEntityFor)) {
            this.displayEntityFor = this.mob;
            this.displayEntity = BuiltInRegistries.ENTITY_TYPE.getOptional(this.mob).map(type -> (Entity) type.create(level)).orElse(null);
        }
        return this.displayEntity;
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
            this.level.playSound(null, this.worldPosition, SoundEvents.HONEY_BLOCK_BREAK, SoundSource.BLOCKS, 0.8F, 0.6F);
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
        if (stack.isEmpty()) {
            return;
        }
        if (slot == SLOT_FOSSIL) {
            FossilType type = FossilType.of(stack);
            if (type != null && this.phase() == Phase.EMPTY) {
                this.load(type, FossilRarity.of(stack));
            }
        } else if (slot == SLOT_FOOD) {
            if (stack.is(AntarchyTags.Items.BROOD_WOMB_FOOD)) {
                this.food = Math.min(MAX_FOOD, this.food + stack.getCount());
                this.setChangedAndSync();
            }
        } else if (slot == SLOT_EGG && stack.getItem() instanceof SpawnEggItem egg) {
            this.fossil = null;
            this.mob = BuiltInRegistries.ENTITY_TYPE.getKey(egg.getType(stack));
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
        return switch (slot) {
            case SLOT_FOSSIL -> FossilType.of(stack) != null && this.phase() == Phase.EMPTY;
            case SLOT_FOOD -> stack.is(AntarchyTags.Items.BROOD_WOMB_FOOD) && this.food < MAX_FOOD;
            default -> false;
        };
    }

    @Override
    public boolean stillValid(Player player) {
        return false;
    }

    @Override
    public void clearContent() {
        this.reset();
        this.setChanged();
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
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
        controllers.add(new AnimationController<>(this, "main_controller", state -> switch (this.phase()) {
            case GROWING -> state.setAndContinue(GROWING_ANIM);
            case READY -> state.setAndContinue(READY_ANIM);
            case EMPTY -> PlayState.STOP;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animatableCache;
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.fossil = FossilType.byName(tag.getString("Fossil"));
        this.fossilRarity = FossilRarity.CODEC.byName(tag.getString("FossilRarity"), FossilRarity.COMMON);
        this.mob = tag.contains("Mob") ? ResourceLocation.tryParse(tag.getString("Mob")) : null;
        this.progress = tag.getInt("Progress");
        this.food = tag.getInt("Food");
        this.fedProgress = tag.getInt("FedProgress");
        this.ready = tag.getBoolean("Ready");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (this.fossil != null) {
            tag.putString("Fossil", this.fossil.serializedName());
            tag.putString("FossilRarity", this.fossilRarity.getSerializedName());
        }
        if (this.mob != null) {
            tag.putString("Mob", this.mob.toString());
        }
        tag.putInt("Progress", this.progress);
        tag.putInt("Food", this.food);
        tag.putInt("FedProgress", this.fedProgress);
        tag.putBoolean("Ready", this.ready);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
