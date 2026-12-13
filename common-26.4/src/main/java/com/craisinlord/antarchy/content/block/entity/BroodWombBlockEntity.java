package com.craisinlord.antarchy.content.block.entity;

import com.craisinlord.antarchy.content.util.BlockSounds;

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
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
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

    @Nullable
    private com.craisinlord.antarchy.content.brood.BroodEncounterController encounter;

    public com.craisinlord.antarchy.content.brood.BroodEncounterController encounter() {
        return this.encounter;
    }

    private final AnimatableInstanceCache animatableCache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    private FossilType fossil;
    private FossilRarity fossilRarity = FossilRarity.COMMON;
    @Nullable
    private Identifier mob;
    private int progress;
    private int food;
    private int fedProgress;
    private boolean ready;
    private int tickCounter;
    private int hitCooldown;
    private long nextEncounterWarning;
    private int lastSignal = -1;
    private float renderedProgress;
    private double lastRenderTime = -1;
    @Nullable
    private java.util.UUID incubator;
    private long alarmedUntil;
    private long huntUntil;

    public BroodWombBlockEntity(BlockPos pos, BlockState state) {
        super(AntarchyObjects.BROOD_WOMB_BLOCK_ENTITY.get(), pos, state);
        this.createDefaultEncounter(state);
    }

    private void createDefaultEncounter(BlockState state) {
        String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        if (path.equals("waking_womb") || path.equals("elder_brood_womb")) {
            this.encounter = new com.craisinlord.antarchy.content.brood.BroodEncounterController(this,
                    com.craisinlord.antarchy.content.brood.BroodEncounterProfile.standard(path.equals("elder_brood_womb")),
                    new com.craisinlord.antarchy.content.brood.BroodEncounterState());
        }
    }

    public void warnEncounter(ServerLevel level) {
        if (this.encounter == null || level.getGameTime() < this.nextEncounterWarning) {
            return;
        }
        this.nextEncounterWarning = level.getGameTime() + 30;
        level.playSound(null, this.worldPosition, com.craisinlord.antarchy.content.AntarchySoundEvents.BROOD_WOMB_WARNING.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
        level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, this.worldPosition.getX() + 0.5,
                this.worldPosition.getY() + 1.0, this.worldPosition.getZ() + 0.5, 3, 0.3, 0.5, 0.3, 0);
    }

    public void extractEncounter(ServerLevel level, boolean creative) {
        com.craisinlord.antarchy.content.brood.BroodEncounterManager.get(level).unregister(this.worldPosition);
        if (this.encounter == null) {
            return;
        }
        if (creative) {
            this.cancelEncounter(level);
            return;
        }
        var state = this.encounter.state();
        if (state.phase() == com.craisinlord.antarchy.content.brood.BroodEncounterState.Phase.EXTRACTED
                || state.phase() == com.craisinlord.antarchy.content.brood.BroodEncounterState.Phase.CLEARED) {
            return;
        }
        if (state.phase() == com.craisinlord.antarchy.content.brood.BroodEncounterState.Phase.COOLDOWN) {
            state.phase(com.craisinlord.antarchy.content.brood.BroodEncounterState.Phase.EXTRACTED);
            this.setChanged();
            Containers.dropItemStack(level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5,
                    this.worldPosition.getZ() + 0.5, new ItemStack(AntarchyObjects.BROOD_WOMB.get()));
            return;
        }
        state.phase(com.craisinlord.antarchy.content.brood.BroodEncounterState.Phase.EXTRACTED);
        this.setChanged();
        if (!creative) {
            level.playSound(null, this.worldPosition, com.craisinlord.antarchy.content.AntarchySoundEvents.BROOD_WOMB_RUPTURE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            com.craisinlord.antarchy.content.brood.BroodEncounterManager.get(level)
                    .rupture(state.id(), this.worldPosition, this.encounter.profile());
            Containers.dropItemStack(level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5,
                    this.worldPosition.getZ() + 0.5, new ItemStack(AntarchyObjects.BROOD_WOMB.get()));
            this.encounter.attention(level, 25);
            this.encounter.finish(level, false);
        }
    }

    public void cancelEncounter(ServerLevel level) {
        var manager = com.craisinlord.antarchy.content.brood.BroodEncounterManager.get(level);
        manager.unregister(this.worldPosition);
        if (this.encounter == null || this.encounter.state().phase()
                == com.craisinlord.antarchy.content.brood.BroodEncounterState.Phase.EXTRACTED) {
            return;
        }
        java.util.Set<java.util.UUID> owned = new java.util.HashSet<>(this.encounter.state().required().keySet());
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
        this.encounter.state().phase(com.craisinlord.antarchy.content.brood.BroodEncounterState.Phase.EXTRACTED);
        this.setChanged();
    }

    public void completeEncounter(ServerLevel level) {
        if (this.encounter == null || !this.encounter.state().claimReward()) {
            return;
        }
        var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                this.encounter.profile().reward());
        var table = level.getServer().reloadableRegistries().getLootTable(key);
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.EMPTY);
        int rolls = Math.max(1, this.encounter.state().fighters().size());
        java.util.List<ItemStack> rewards = new java.util.ArrayList<>();
        for (int i = 0; i < rolls; i++) {
            rewards.addAll(table.getRandomItems(params));
        }
        this.encounter.finish(level, true);
        level.playSound(null, this.worldPosition, com.craisinlord.antarchy.content.AntarchySoundEvents.BROOD_WOMB_CLEARED.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        this.encounter.cooldown(level);
        this.setChanged();
        for (ItemStack stack : rewards) {
            Containers.dropItemStack(level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5,
                    this.worldPosition.getZ() + 0.5, stack);
        }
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
        double now = this.level == null ? 0 : this.level.getGameTime() + partialTick;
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
        if (this.encounter != null) {
            return this.encounter.charge();
        }
        return Math.min(1.0F, this.progress / (float) REQUIRED_PROGRESS);
    }

    @Nullable
    public Identifier mob() {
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
        if (this.encounter != null) {
            this.encounter.tick(level);
            this.updateSignal(level, pos);
            return;
        }
        if (this.ready && this.mob != null) {
            this.releaseEgg(level);
            this.updateSignal(level, pos);
            return;
        }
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
                level.playSound(null, pos, BlockSounds.vanilla("block.honey_block.place"), SoundSource.BLOCKS, 1.0F, 0.6F);
                this.pickMob(level);
            } else if (com.craisinlord.antarchy.content.brood.BroodFood.accepts(stack) && this.food < MAX_FOOD) {
                int eaten = Math.min(stack.getCount(), MAX_FOOD - this.food);
                this.food += eaten;
                stack.shrink(eaten);
                level.playSound(null, pos, SoundEvents.GENERIC_EAT.value(), SoundSource.BLOCKS, 0.8F, 0.6F);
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
        if (this.tickCounter % 20 != 0 || level.getGameTime() >= this.huntUntil && CavarynHordeManager.pressureNear(level, pos, HORDE_RADIUS) < HORDE_HUNT_PRESSURE) {
            return;
        }
        Vec3 center = Vec3.atBottomCenterOf(pos);
        List<Monster> hunters = level.getEntitiesOfClass(Monster.class, new AABB(pos).inflate(24.0D), Monster::isAlive);
        for (Monster hunter : hunters) {
            double distanceSqr = hunter.distanceToSqr(center.x, center.y + 0.5D, center.z);
            if (distanceSqr <= 2.5D * 2.5D) {
                if (this.hitCooldown <= 0) {
                    this.hitCooldown = HIT_COOLDOWN;
                    com.craisinlord.antarchy.content.brood.BroodPlatform.animateHunter(hunter);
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
        EntityType<?> picked = this.fossil == null ? null : FossilPools.pick(this.fossil, this.fossilRarity, level, level.getRandom());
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

    public void setPregrownMob(FossilType type, FossilRarity rarity, Identifier mob, int progress, int food) {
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
        this.releaseEgg(level);
    }

    private void reset() {
        this.incubator = null;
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
        if (this.encounter != null) {
            return (int) (this.encounter.charge() * 15);
        }
        return switch (this.phase()) {
            case EMPTY -> 0;
            case READY -> 15;
            case GROWING -> 1 + Math.min(13, (int) (this.progressFraction() * 14.0F));
        };
    }

    public InteractionResult useItem(Player player, InteractionHand hand, ItemStack stack) {
        if (this.encounter != null) {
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
                this.load(type, FossilRarity.of(stack));
                this.incubator = player.getUUID();
                stack.consume(1, player);
                level.playSound(null, this.worldPosition, BlockSounds.vanilla("block.honey_block.place"), SoundSource.BLOCKS, 1.0F, 0.6F);
                this.pickMob((ServerLevel) level);
            }
            return InteractionResult.SUCCESS;
        }
        if (com.craisinlord.antarchy.content.brood.BroodFood.accepts(stack)) {
            if (this.food >= MAX_FOOD) {
                if (!level.isClientSide()) {
                    this.reject();
                }
                return InteractionResult.CONSUME;
            }
            if (!level.isClientSide()) {
                this.food++;
                stack.consume(1, player);
                level.playSound(null, this.worldPosition, SoundEvents.GENERIC_EAT.value(), SoundSource.BLOCKS, 0.8F, 0.6F);
                this.setChangedAndSync();
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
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

    private void releaseEgg(ServerLevel level) {
        ItemStack egg = Fossils.spawnEggStack(this.mob);
        var owner = this.incubator;
        this.reset();
        this.spawnItem(level, this.worldPosition, egg);
        level.playSound(null, this.worldPosition, com.craisinlord.antarchy.content.AntarchySoundEvents.BROOD_WOMB_RUPTURE.get(),
                SoundSource.BLOCKS, 0.7F, 1.1F);
        if (owner != null && !egg.isEmpty()) {
            var player = level.getServer().getPlayerList().getPlayer(owner);
            if (player != null && !player.isCreative() && !player.isSpectator()) {
                com.craisinlord.antarchy.content.advancement.AntarchyAdvancements.award(player,
                        com.craisinlord.antarchy.Antarchy.id("born_again"));
            }
        }
        this.setChangedAndSync();
    }

    private void spawnItem(Level level, BlockPos pos, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        ItemEntity item = new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 0.6D, pos.getZ() + 0.5D, stack);
        var facing = this.getBlockState().getValue(com.craisinlord.antarchy.content.block.BroodWombBlock.FACING);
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

    public boolean listening() {
        if (this.encounter != null) {
            return this.encounter.state().phase() == com.craisinlord.antarchy.content.brood.BroodEncounterState.Phase.SEALED
                    || this.encounter.active();
        }
        return this.phase() == Phase.GROWING;
    }

    public boolean hear(ServerLevel level, BlockPos antenna) {
        long now = level.getGameTime();
        if (this.encounter != null || this.phase() != Phase.GROWING || now < this.alarmedUntil) {
            return false;
        }
        this.alarmedUntil = now + 200;
        this.huntUntil = now + 600;
        Vec3 from = Vec3.atCenterOf(antenna);
        Vec3 to = Vec3.atCenterOf(this.worldPosition).add(0, 0.5, 0);
        for (int i = 0; i <= 12; i++) {
            Vec3 at = from.lerp(to, i / 12.0);
            level.sendParticles(net.minecraft.core.particles.DustParticleOptions.REDSTONE, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
        level.playSound(null, this.worldPosition, com.craisinlord.antarchy.content.AntarchySoundEvents.BROOD_WOMB_WARNING.get(), SoundSource.BLOCKS, 0.6F, 1.2F);
        CavarynHordeManager.addAttentionNear(level, this.worldPosition, HORDE_RADIUS, 1);
        return true;
    }

    public boolean hungry() {
        return this.phase() == Phase.GROWING && this.fedProgress <= 0 && this.food <= 0;
    }

    public void poke() {
        if (this.level == null) {
            return;
        }
        switch (this.phase()) {
            case EMPTY -> this.level.playSound(null, this.worldPosition, BlockSounds.vanilla("block.honey_block.hit"), SoundSource.BLOCKS, 0.8F, 0.5F);
            case READY -> this.level.playSound(null, this.worldPosition, com.craisinlord.antarchy.content.AntarchySoundEvents.BROOD_WOMB_THRESHOLD.get(), SoundSource.BLOCKS, 0.6F, 1.2F);
            case GROWING -> {
                if (this.hungry()) {
                    this.level.playSound(null, this.worldPosition, com.craisinlord.antarchy.content.AntarchySoundEvents.BROOD_WOMB_GULP.get(), SoundSource.BLOCKS, 0.6F, 0.55F);
                } else {
                    this.level.playSound(null, this.worldPosition, SoundEvents.WARDEN_HEARTBEAT, SoundSource.BLOCKS, 0.7F, 1.4F);
                }
            }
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
        if (this.encounter != null) {
            return;
        }
        if (stack.isEmpty()) {
            return;
        }
        if (slot == SLOT_FOSSIL) {
            FossilType type = FossilType.of(stack);
            if (type != null && this.phase() == Phase.EMPTY) {
                this.load(type, FossilRarity.of(stack));
            }
        } else if (slot == SLOT_FOOD) {
            if (com.craisinlord.antarchy.content.brood.BroodFood.accepts(stack)) {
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
        if (this.encounter != null) {
            return false;
        }
        return switch (slot) {
            case SLOT_FOSSIL -> FossilType.of(stack) != null && this.phase() == Phase.EMPTY;
            case SLOT_FOOD -> com.craisinlord.antarchy.content.brood.BroodFood.accepts(stack) && this.food < MAX_FOOD;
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
        if (this.encounter != null) {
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
            if (this.encounter != null) {
                return switch (this.encounter.state().phase()) {
                    case SEALED -> state.setAndContinue(RawAnimation.begin().thenLoop("brood_womb_dormant"));
                    case RUPTURING, FINISHER -> state.setAndContinue(READY_ANIM);
                    case WAKING, DEFENDERS -> state.setAndContinue(GROWING_ANIM);
                    default -> PlayState.STOP;
                };
            }
            return switch (this.phase()) {
            case GROWING -> state.setAndContinue(this.hungry() ? RawAnimation.begin().thenLoop("brood_womb_dormant") : GROWING_ANIM);
            case READY -> state.setAndContinue(READY_ANIM);
            case EMPTY -> PlayState.STOP;
            };
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animatableCache;
    }

    @Override
    protected void loadAdditional(net.minecraft.world.level.storage.ValueInput input) {
        super.loadAdditional(input);
        CompoundTag tag = input.read("BroodData", CompoundTag.CODEC).orElseGet(CompoundTag::new);
        input.read("BroodProfile", CompoundTag.CODEC).ifPresent(profile -> tag.put("BroodProfile", profile));
        this.encounter = null;
        this.createDefaultEncounter(this.getBlockState());
        if (tag.contains("BroodProfile")) {
            var profile = com.craisinlord.antarchy.content.brood.BroodEncounterProfile.load(tag.getCompound("BroodProfile").orElseThrow());
            var state = tag.contains("BroodEncounter")
                    ? com.craisinlord.antarchy.content.brood.BroodEncounterState.load(tag.getCompound("BroodEncounter").orElseThrow())
                    : new com.craisinlord.antarchy.content.brood.BroodEncounterState();
            this.encounter = new com.craisinlord.antarchy.content.brood.BroodEncounterController(this, profile, state);
        }
        this.incubator = tag.read("Incubator", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
        this.fossil = FossilType.byName(tag.getStringOr("Fossil", ""));
        this.fossilRarity = FossilRarity.CODEC.byName(tag.getStringOr("FossilRarity", ""), FossilRarity.COMMON);
        this.mob = tag.contains("Mob") ? Identifier.tryParse(tag.getStringOr("Mob", "")) : null;
        this.progress = tag.getIntOr("Progress", 0);
        this.food = tag.getIntOr("Food", 0);
        this.fedProgress = tag.getIntOr("FedProgress", 0);
        this.ready = tag.getBooleanOr("Ready", false);
        this.alarmedUntil = tag.getLongOr("AlarmedUntil", 0L);
        this.huntUntil = tag.getLongOr("HuntUntil", 0L);
    }

    @Override
    protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tag = new CompoundTag();
        if (this.encounter != null) {
            tag.put("BroodProfile", this.encounter.profile().save());
            tag.put("BroodEncounter", this.encounter.state().save());
        }
        if (this.fossil != null) {
            tag.putString("Fossil", this.fossil.serializedName());
            tag.putString("FossilRarity", this.fossilRarity.getSerializedName());
        }
        if (this.mob != null) {
            tag.putString("Mob", this.mob.toString());
        }
        if (this.incubator != null) { tag.store("Incubator", net.minecraft.core.UUIDUtil.CODEC, this.incubator); }
        tag.putInt("Progress", this.progress);
        tag.putInt("Food", this.food);
        tag.putInt("FedProgress", this.fedProgress);
        tag.putBoolean("Ready", this.ready);
        tag.putLong("AlarmedUntil", this.alarmedUntil);
        tag.putLong("HuntUntil", this.huntUntil);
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
