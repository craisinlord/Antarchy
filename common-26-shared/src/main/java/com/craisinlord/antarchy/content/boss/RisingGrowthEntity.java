package com.craisinlord.antarchy.content.boss;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

public abstract class RisingGrowthEntity extends Entity {
    private static final EntityDataAccessor<Integer> RISEN = SynchedEntityData.defineId(RisingGrowthEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CRUMBLED = SynchedEntityData.defineId(RisingGrowthEntity.class, EntityDataSerializers.INT);
    private static final int BUILD_TICKS = 8;
    private static final int ORPHAN_CHECK_TICKS = 100;
    private static final int CRUMBLE_BREAK_EFFECTS = 10;
    protected static final int ROOT_DEPTH = 32;

    private final List<BlockPos> placed = new ArrayList<>();
    private final Set<BlockPos> owned = new HashSet<>();
    private final Map<BlockPos, BlockState> replaced = new HashMap<>();
    private final int riseTicks;
    private final int crumbleTicks;
    private int buildCursor;
    private List<Piece> shape;
    private int bottom = Integer.MAX_VALUE;

    protected RisingGrowthEntity(EntityType<? extends RisingGrowthEntity> type, Level level, int riseTicks, int crumbleTicks) {
        super(type, level);
        this.riseTicks = riseTicks;
        this.crumbleTicks = crumbleTicks;
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RISEN, 0);
        builder.define(CRUMBLED, -1);
    }

    public record Piece(BlockPos pos, BlockState state) {
    }

    protected abstract List<Piece> buildShape();

    protected abstract boolean madeOf(BlockState state);

    protected abstract boolean canReplace();

    protected abstract boolean orphaned(ServerLevel level);

    protected abstract void rising(ServerLevel level, int risen);

    protected abstract void crumbling(ServerLevel level, int crumbled);

    public abstract int height();

    protected final void placeAt(double x, double y, double z, double facing) {
        byte packed = (byte) Mth.floor((float) -Math.toDegrees(facing) * 256.0F / 360.0F);
        this.setPos(Mth.floor(x) + 0.5D, y, Mth.floor(z) + 0.5D);
        this.setYRot(packed * 360.0F / 256.0F);
        this.setXRot(0.0F);
    }

    protected final void waitFor(int ticks) {
        this.entityData.set(RISEN, -ticks);
    }

    public float risen(float partialTick) {
        float t = Math.clamp((this.entityData.get(RISEN) + partialTick) / this.riseTicks, 0.0F, 1.0F);
        float left = 1.0F - t;
        return 1.0F - left * left * left;
    }

    public boolean built() {
        return this.entityData.get(RISEN) >= this.riseTicks + BUILD_TICKS + 1;
    }

    public float crumbled(float partialTick) {
        int crumbled = this.entityData.get(CRUMBLED);
        if (crumbled < 0) {
            return 0.0F;
        }
        float t = Math.clamp((crumbled + partialTick) / this.crumbleTicks, 0.0F, 1.0F);
        return t * t;
    }

    public boolean standing() {
        return this.entityData.get(CRUMBLED) < 0;
    }

    public int bottom() {
        this.shape();
        return this.bottom;
    }

    public boolean owns(BlockPos pos) {
        return this.owned.contains(pos);
    }

    protected boolean startCrumbling() {
        if (!this.standing()) {
            return false;
        }
        this.entityData.set(CRUMBLED, 0);
        if (this.level() instanceof ServerLevel level) {
            this.takeAllBack(level);
        }
        return true;
    }

    public List<Piece> shape() {
        if (this.shape == null) {
            List<Piece> shape = new ArrayList<>(this.buildShape());
            shape.sort((a, b) -> Integer.compare(a.pos().getY(), b.pos().getY()));
            int baseY = Mth.floor(this.getY());
            this.bottom = shape.isEmpty() ? baseY : Math.min(baseY, shape.getFirst().pos().getY());
            this.shape = List.copyOf(shape);
        }
        return this.shape;
    }

    protected final void root(Map<BlockPos, BlockState> blocks, BlockState state, int baseY) {
        List<BlockPos> base = new ArrayList<>();
        for (BlockPos pos : blocks.keySet()) {
            if (pos.getY() == baseY) {
                base.add(pos);
            }
        }
        int lowest = Math.max(this.level().getMinY(), baseY - ROOT_DEPTH);
        for (BlockPos column : base) {
            for (BlockPos pos = column.below(); pos.getY() >= lowest && !this.ground(pos); pos = pos.below()) {
                blocks.putIfAbsent(pos, state);
            }
        }
    }

    protected final boolean ground(BlockPos pos) {
        Level level = this.level();
        if (!level.isLoaded(pos)) {
            return true;
        }
        BlockState state = level.getBlockState(pos);
        if (this.madeOf(state)) {
            return false;
        }
        return !state.canBeReplaced() || !state.getFluidState().isEmpty();
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        int risen = this.entityData.get(RISEN);
        if (risen <= this.riseTicks + BUILD_TICKS && this.standing()) {
            this.entityData.set(RISEN, risen + 1);
            if (risen >= 0 && risen <= this.riseTicks && risen % 2 == 0) {
                this.rising(level, risen);
            }
            if (risen >= this.riseTicks) {
                this.build(level, risen - this.riseTicks + 1);
            }
        }
        if (this.tickCount % ORPHAN_CHECK_TICKS == 0 && this.standing() && this.orphaned(level)) {
            this.crumble();
        }
        int crumbled = this.entityData.get(CRUMBLED);
        if (crumbled >= 0) {
            this.entityData.set(CRUMBLED, crumbled + 1);
            this.crumbling(level, crumbled);
            if (crumbled >= this.crumbleTicks) {
                this.discard();
            }
        }
    }

    public void crumble() {
        this.startCrumbling();
    }

    private void build(ServerLevel level, int step) {
        List<Piece> shape = this.shape();
        int until = Math.min(shape.size(), Mth.ceil(shape.size() * (step / (float) BUILD_TICKS)));
        if (this.buildCursor >= until) {
            return;
        }
        boolean griefing = this.canReplace();
        AABB span = null;
        for (int i = this.buildCursor; i < until; i++) {
            AABB block = new AABB(shape.get(i).pos());
            span = span == null ? block : span.minmax(block);
        }
        List<LivingEntity> inside = level.getEntitiesOfClass(LivingEntity.class, span);
        for (; this.buildCursor < until; this.buildCursor++) {
            Piece piece = shape.get(this.buildCursor);
            BlockPos pos = piece.pos();
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState there = level.getBlockState(pos);
            boolean air = there.isAir();
            if (!air && (!griefing || !there.canBeReplaced() || !there.getFluidState().isEmpty())) {
                continue;
            }
            if (blocked(inside, pos) || !piece.state().canSurvive(level, pos)) {
                continue;
            }
            BlockPos kept = pos.immutable();
            if (!air && !there.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
                this.replaced.put(kept, there);
            }
            level.setBlock(pos, piece.state(), Block.UPDATE_ALL);
            this.placed.add(kept);
            this.owned.add(kept);
        }
    }

    private static boolean blocked(List<LivingEntity> inside, BlockPos pos) {
        if (inside.isEmpty()) {
            return false;
        }
        AABB block = new AABB(pos);
        for (LivingEntity entity : inside) {
            if (entity.getBoundingBox().intersects(block)) {
                return true;
            }
        }
        return false;
    }

    private void takeAllBack(ServerLevel level) {
        this.buildCursor = Integer.MAX_VALUE;
        int every = Math.max(4, this.placed.size() / CRUMBLE_BREAK_EFFECTS);
        for (int i = this.placed.size() - 1; i >= 0; i--) {
            BlockPos pos = this.placed.get(i);
            BlockState there = level.getBlockState(pos);
            if (this.madeOf(there)) {
                if (i % every == 0) {
                    level.levelEvent(2001, pos, Block.getId(there));
                }
                BlockState original = this.replaced.get(pos);
                if (original == null || !original.canSurvive(level, pos)) {
                    original = Blocks.AIR.defaultBlockState();
                }
                level.setBlock(pos, original, Block.UPDATE_ALL);
            }
        }
        this.placed.clear();
        this.owned.clear();
        this.replaced.clear();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!reason.shouldSave() && this.level() instanceof ServerLevel level) {
            this.takeAllBack(level);
        }
        super.remove(reason);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.entityData.set(RISEN, input.getIntOr("Risen", this.riseTicks + 1));
        if (input.getBooleanOr("Crumbling", false)) {
            this.entityData.set(CRUMBLED, 0);
        }
        this.placed.clear();
        this.owned.clear();
        this.replaced.clear();
        for (long packed : input.read("Placed", Codec.LONG.listOf()).orElse(List.of())) {
            BlockPos pos = BlockPos.of(packed);
            this.placed.add(pos);
            this.owned.add(pos);
        }
        for (ValueInput entry : input.childrenListOrEmpty("Replaced")) {
            BlockPos pos = BlockPos.of(entry.getLongOr("Pos", 0L));
            if (this.owned.contains(pos)) {
                CompoundTag state = entry.read("State", CompoundTag.CODEC).orElseGet(CompoundTag::new);
                this.replaced.put(pos, NbtUtils.readBlockState(this.level().holderLookup(Registries.BLOCK), state));
            }
        }
        if (input.getInt("BuildCursor").isPresent()) {
            this.buildCursor = input.getIntOr("BuildCursor", 0);
        } else if (this.entityData.get(RISEN) > this.riseTicks) {
            this.buildCursor = Integer.MAX_VALUE;
            this.entityData.set(RISEN, this.riseTicks + BUILD_TICKS + 1);
        } else {
            this.buildCursor = 0;
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("Risen", this.entityData.get(RISEN));
        output.putBoolean("Crumbling", !this.standing());
        output.store("Placed", Codec.LONG.listOf(), this.placed.stream().map(BlockPos::asLong).toList());
        ValueOutput.ValueOutputList replaced = output.childrenList("Replaced");
        this.replaced.forEach((pos, state) -> {
            ValueOutput entry = replaced.addChild();
            entry.putLong("Pos", pos.asLong());
            entry.store("State", CompoundTag.CODEC, NbtUtils.writeBlockState(state));
        });
        output.putInt("BuildCursor", this.buildCursor);
    }
}
