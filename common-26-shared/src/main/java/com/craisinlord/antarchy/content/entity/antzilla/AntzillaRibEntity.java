package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.antarchy.content.AntarchyObjects;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class AntzillaRibEntity extends Entity {
    private static final EntityDataAccessor<Integer> RISEN = SynchedEntityData.defineId(AntzillaRibEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CRUMBLED = SynchedEntityData.defineId(AntzillaRibEntity.class, EntityDataSerializers.INT);
    public static final int RISE_TICKS = 40;
    public static final int CRUMBLE_TICKS = 30;
    private static final int BUILD_TICKS = 8;
    private static final int LAYERS = 15;
    private static final int CROWN = 4;
    private static final double CURL = 5.0D;
    private static final double BASE_RADIUS = 1.7D;
    private static final double TIP_RADIUS = 0.45D;
    private static final float BACK_SPIKES = 0.45F;
    private static final double ORPHAN_RANGE = 64.0D;
    private static final int ORPHAN_CHECK_TICKS = 100;
    private static final int CRUMBLE_BREAK_EFFECTS = 10;
    private static final int ROOT_DEPTH = 32;
    private static final int SPIKE_CLIMB = 4;

    private final List<BlockPos> placed = new ArrayList<>();
    private final Set<BlockPos> owned = new HashSet<>();
    private final Map<BlockPos, BlockState> replaced = new HashMap<>();
    private int buildCursor;
    private List<Piece> shape;
    private int bottom = Integer.MAX_VALUE;

    public AntzillaRibEntity(EntityType<? extends AntzillaRibEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    static AntzillaRibEntity rise(Level level, Vec3 at, double facing) {
        AntzillaRibEntity rib = new AntzillaRibEntity(AntarchyObjects.ANTZILLA_RIB.get(), level);
        byte packed = (byte) Mth.floor((float) -Math.toDegrees(facing) * 256.0F / 360.0F);
        rib.setPos(Mth.floor(at.x) + 0.5D, at.y, Mth.floor(at.z) + 0.5D);
        rib.setYRot(packed * 360.0F / 256.0F);
        rib.setXRot(0.0F);
        return rib;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RISEN, 0);
        builder.define(CRUMBLED, -1);
    }

    public record Piece(BlockPos pos, BlockState state) {
    }

    public float risen(float partialTick) {
        float t = Math.clamp((this.entityData.get(RISEN) + partialTick) / RISE_TICKS, 0.0F, 1.0F);
        float left = 1.0F - t;
        return 1.0F - left * left * left;
    }

    public boolean built() {
        return this.entityData.get(RISEN) >= RISE_TICKS + BUILD_TICKS + 1;
    }

    public float crumbled(float partialTick) {
        int crumbled = this.entityData.get(CRUMBLED);
        if (crumbled < 0) {
            return 0.0F;
        }
        float t = Math.clamp((crumbled + partialTick) / CRUMBLE_TICKS, 0.0F, 1.0F);
        return t * t;
    }

    public boolean standing() {
        return this.entityData.get(CRUMBLED) < 0;
    }

    public int height() {
        return LAYERS + CROWN + 1;
    }

    public int bottom() {
        this.shape();
        return this.bottom;
    }

    boolean owns(BlockPos pos) {
        return this.owned.contains(pos);
    }

    void crumble() {
        if (!this.standing()) {
            return;
        }
        this.entityData.set(CRUMBLED, 0);
        this.playSound(AntzillaSounds.RIB_CRUMBLE.get(), 3.0F, 0.9F + this.random.nextFloat() * 0.2F);
        if (this.level() instanceof ServerLevel level) {
            this.takeAllBack(level);
        }
    }

    public List<Piece> shape() {
        if (this.shape == null) {
            this.shape = this.buildShape();
        }
        return this.shape;
    }

    private List<Piece> buildShape() {
        RandomSource random = RandomSource.create(this.getUUID().getLeastSignificantBits());
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        BlockState chitin = AntarchyObjects.CHITIN_BLOCK.get().defaultBlockState();
        double facing = -Math.toRadians(this.getYRot());
        double aheadX = Math.sin(facing);
        double aheadZ = Math.cos(facing);
        int baseX = Mth.floor(this.getX());
        int baseY = Mth.floor(this.getY());
        int baseZ = Mth.floor(this.getZ());
        double wobble = (random.nextDouble() - 0.5D) * 0.8D;
        BlockPos top = null;
        for (int layer = 0; layer < LAYERS; layer++) {
            double t = layer / (double) (LAYERS - 1);
            double lean = CURL * t * t;
            double sideways = wobble * Math.sin(t * Math.PI);
            double radius = Mth.lerp(t, BASE_RADIUS, TIP_RADIUS);
            double cx = baseX + 0.5D + aheadX * lean - aheadZ * sideways;
            double cz = baseZ + 0.5D + aheadZ * lean + aheadX * sideways;
            int y = baseY + layer;
            int reach = Mth.ceil(radius);
            for (int x = Mth.floor(cx) - reach; x <= Mth.floor(cx) + reach; x++) {
                for (int z = Mth.floor(cz) - reach; z <= Mth.floor(cz) + reach; z++) {
                    double dx = x + 0.5D - cx;
                    double dz = z + 0.5D - cz;
                    if (dx * dx + dz * dz <= radius * radius + 0.2D) {
                        blocks.put(new BlockPos(x, y, z), chitin);
                    }
                }
            }
            top = BlockPos.containing(cx, y, cz);
            blocks.put(top, chitin);
        }
        this.root(blocks, chitin, baseY);
        List<BlockPos> ledges = new ArrayList<>();
        for (BlockPos pos : blocks.keySet()) {
            if (pos.getY() < top.getY() - 1 && !blocks.containsKey(pos.above())) {
                ledges.add(pos);
            }
        }
        for (BlockPos ledge : ledges) {
            if (random.nextFloat() < BACK_SPIKES) {
                spike(blocks, ledge.above(), 1 + random.nextInt(2));
            }
        }
        spike(blocks, top.above(), CROWN);
        int ring = 3 + random.nextInt(3);
        for (int i = 0; i < ring; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = 2.6D + random.nextDouble() * 1.8D;
            BlockPos foot = this.surface(BlockPos.containing(baseX + 0.5D + Math.sin(angle) * distance, baseY, baseZ + 0.5D + Math.cos(angle) * distance));
            if (foot != null && !blocks.containsKey(foot)) {
                spike(blocks, foot, 1 + random.nextInt(3));
            }
        }
        List<Piece> shape = new ArrayList<>();
        blocks.forEach((pos, state) -> shape.add(new Piece(pos, state)));
        shape.sort((a, b) -> Integer.compare(a.pos().getY(), b.pos().getY()));
        this.bottom = shape.isEmpty() ? baseY : Math.min(baseY, shape.getFirst().pos().getY());
        return Collections.unmodifiableList(shape);
    }

    private void root(Map<BlockPos, BlockState> blocks, BlockState chitin, int baseY) {
        List<BlockPos> base = new ArrayList<>();
        for (BlockPos pos : blocks.keySet()) {
            if (pos.getY() == baseY) {
                base.add(pos);
            }
        }
        int lowest = Math.max(this.level().getMinY(), baseY - ROOT_DEPTH);
        for (BlockPos column : base) {
            for (BlockPos pos = column.below(); pos.getY() >= lowest && !this.ground(pos); pos = pos.below()) {
                blocks.putIfAbsent(pos, chitin);
            }
        }
    }

    private BlockPos surface(BlockPos start) {
        BlockPos pos = start;
        for (int climb = 0; this.ground(pos); climb++) {
            if (climb >= SPIKE_CLIMB) {
                return null;
            }
            pos = pos.above();
        }
        int lowest = Math.max(this.level().getMinY(), start.getY() - ROOT_DEPTH);
        while (!this.ground(pos.below())) {
            pos = pos.below();
            if (pos.getY() <= lowest) {
                return null;
            }
        }
        return pos;
    }

    private boolean ground(BlockPos pos) {
        Level level = this.level();
        if (!level.isLoaded(pos)) {
            return true;
        }
        BlockState state = level.getBlockState(pos);
        if (state.is(AntarchyObjects.CHITIN_BLOCK.get()) || state.is(AntarchyObjects.CHITIN_SPIKE.get())) {
            return false;
        }
        return !state.canBeReplaced() || !state.getFluidState().isEmpty();
    }

    private static void spike(Map<BlockPos, BlockState> blocks, BlockPos bottom, int length) {
        for (int i = 0; i < length; i++) {
            BlockPos pos = bottom.above(i);
            if (blocks.containsKey(pos)) {
                return;
            }
            int fromTop = length - 1 - i;
            String thickness = fromTop == 0 ? "tip" : fromTop == 1 ? "frustum" : i == 0 ? "base" : "middle";
            blocks.put(pos, AntarchyObjects.CHITIN_SPIKE.get().defaultBlockState()
                    .setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.UP)
                    .setValue(PointedDripstoneBlock.THICKNESS, dripstoneThickness(thickness)));
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends Comparable<T>> T dripstoneThickness(String name) {
        Property<T> property = (Property<T>) PointedDripstoneBlock.THICKNESS;
        return property.getPossibleValues().stream().filter(value -> property.getName(value).equals(name)).findFirst().orElseThrow();
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        int risen = this.entityData.get(RISEN);
        if (risen <= RISE_TICKS + BUILD_TICKS && this.standing()) {
            this.entityData.set(RISEN, risen + 1);
            if (risen <= RISE_TICKS && risen % 2 == 0) {
                this.burst(level, risen);
            }
            if (risen >= RISE_TICKS) {
                this.build(level, risen - RISE_TICKS + 1);
            }
        }
        if (this.tickCount % ORPHAN_CHECK_TICKS == 0 && this.standing() && level.getEntitiesOfClass(AntzillaEntity.class,
                this.getBoundingBox().inflate(ORPHAN_RANGE)).isEmpty()) {
            this.crumble();
        }
        int crumbled = this.entityData.get(CRUMBLED);
        if (crumbled >= 0) {
            this.entityData.set(CRUMBLED, crumbled + 1);
            if (crumbled % 3 == 0) {
                this.dust(level, 10);
            }
            if (crumbled >= CRUMBLE_TICKS) {
                this.discard();
            }
        }
    }

    private void burst(ServerLevel level, int risen) {
        BlockState ground = level.getBlockState(this.blockPosition().below());
        if (ground.isAir()) {
            ground = Blocks.DIRT.defaultBlockState();
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), this.getX(), this.getY() + 0.2D, this.getZ(),
                14, 1.8D, 0.2D, 1.8D, 0.15D);
        this.dust(level, 4);
        if (risen % 8 == 0) {
            level.playSound(null, this.getX(), this.getY(), this.getZ(), AntzillaSounds.RIB_RISE.get(), SoundSource.HOSTILE, 3.0F,
                    0.9F + risen * 0.004F);
        }
    }

    private void dust(ServerLevel level, int count) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, AntarchyObjects.CHITIN_BLOCK.get().defaultBlockState()),
                this.getX(), this.getY() + 1.0D, this.getZ(), count, 1.2D, 1.0D, 1.2D, 0.05D);
    }

    private void build(ServerLevel level, int step) {
        List<Piece> shape = this.shape();
        int until = Math.min(shape.size(), Mth.ceil(shape.size() * (step / (float) BUILD_TICKS)));
        if (this.buildCursor >= until) {
            return;
        }
        boolean griefing = AntzillaEntity.canBuildArena();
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
            if (there.is(AntarchyObjects.CHITIN_BLOCK.get()) || there.is(AntarchyObjects.CHITIN_SPIKE.get())) {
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
        this.entityData.set(RISEN, input.getIntOr("Risen", RISE_TICKS + 1));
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
        } else if (this.entityData.get(RISEN) > RISE_TICKS) {
            this.buildCursor = Integer.MAX_VALUE;
            this.entityData.set(RISEN, RISE_TICKS + BUILD_TICKS + 1);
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
