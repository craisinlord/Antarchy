package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.antarchy.content.AntarchyObjects;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class AntzillaRibEntity extends Entity {
    private static final EntityDataAccessor<Integer> RISEN = SynchedEntityData.defineId(AntzillaRibEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CRUMBLED = SynchedEntityData.defineId(AntzillaRibEntity.class, EntityDataSerializers.INT);
    public static final int RISE_TICKS = 40;
    public static final int CRUMBLE_TICKS = 30;
    private static final int LAYERS = 15;
    private static final int CROWN = 4;
    private static final double CURL = 5.0D;
    private static final double BASE_RADIUS = 1.7D;
    private static final double TIP_RADIUS = 0.45D;
    private static final float BACK_SPIKES = 0.45F;
    private static final double ORPHAN_RANGE = 64.0D;
    private static final int ORPHAN_CHECK_TICKS = 100;

    private final List<BlockPos> placed = new ArrayList<>();
    private final Set<BlockPos> owned = new HashSet<>();
    private List<Piece> shape;

    public AntzillaRibEntity(EntityType<? extends AntzillaRibEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    static AntzillaRibEntity rise(Level level, Vec3 at, double facing) {
        AntzillaRibEntity rib = new AntzillaRibEntity(AntarchyObjects.ANTZILLA_RIB.get(), level);
        byte packed = (byte) Mth.floor((float) -Math.toDegrees(facing) * 256.0F / 360.0F);
        rib.moveTo(Mth.floor(at.x) + 0.5D, at.y, Mth.floor(at.z) + 0.5D, packed * 360.0F / 256.0F, 0.0F);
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
        float t = Mth.clamp((this.entityData.get(RISEN) + partialTick) / RISE_TICKS, 0.0F, 1.0F);
        float left = 1.0F - t;
        return 1.0F - left * left * left;
    }

    public boolean built() {
        return this.entityData.get(RISEN) >= RISE_TICKS + 1;
    }

    public float crumbled(float partialTick) {
        int crumbled = this.entityData.get(CRUMBLED);
        if (crumbled < 0) {
            return 0.0F;
        }
        float t = Mth.clamp((crumbled + partialTick) / CRUMBLE_TICKS, 0.0F, 1.0F);
        return t * t;
    }

    public boolean standing() {
        return this.entityData.get(CRUMBLED) < 0;
    }

    public int height() {
        return LAYERS + CROWN + 1;
    }

    boolean owns(BlockPos pos) {
        return this.owned.contains(pos);
    }

    void crumble() {
        if (!this.standing()) {
            return;
        }
        this.entityData.set(CRUMBLED, 0);
        this.playSound(SoundEvents.BONE_BLOCK_BREAK, 3.0F, 0.6F);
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
            BlockPos foot = BlockPos.containing(baseX + 0.5D + Math.sin(angle) * distance, baseY, baseZ + 0.5D + Math.cos(angle) * distance);
            if (!blocks.containsKey(foot)) {
                spike(blocks, foot, 1 + random.nextInt(3));
            }
        }
        List<Piece> shape = new ArrayList<>();
        blocks.forEach((pos, state) -> shape.add(new Piece(pos, state)));
        shape.sort((a, b) -> Integer.compare(a.pos().getY(), b.pos().getY()));
        return Collections.unmodifiableList(shape);
    }

    private static void spike(Map<BlockPos, BlockState> blocks, BlockPos bottom, int length) {
        for (int i = 0; i < length; i++) {
            BlockPos pos = bottom.above(i);
            if (blocks.containsKey(pos)) {
                return;
            }
            int fromTop = length - 1 - i;
            DripstoneThickness thickness = fromTop == 0 ? DripstoneThickness.TIP
                    : fromTop == 1 ? DripstoneThickness.FRUSTUM
                    : i == 0 ? DripstoneThickness.BASE : DripstoneThickness.MIDDLE;
            blocks.put(pos, AntarchyObjects.CHITIN_SPIKE.get().defaultBlockState()
                    .setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.UP)
                    .setValue(PointedDripstoneBlock.THICKNESS, thickness));
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        int risen = this.entityData.get(RISEN);
        if (risen <= RISE_TICKS && this.standing()) {
            this.entityData.set(RISEN, risen + 1);
            if (risen % 2 == 0) {
                this.burst(level, risen);
            }
            if (risen == RISE_TICKS) {
                this.build(level);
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
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BONE_BLOCK_PLACE, SoundSource.HOSTILE, 3.0F, 0.4F + risen * 0.01F);
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 2.5F, 0.5F);
        }
    }

    private void dust(ServerLevel level, int count) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, AntarchyObjects.CHITIN_BLOCK.get().defaultBlockState()),
                this.getX(), this.getY() + 1.0D, this.getZ(), count, 1.2D, 1.0D, 1.2D, 0.05D);
    }

    private void build(ServerLevel level) {
        for (Piece piece : this.shape()) {
            BlockPos pos = piece.pos();
            BlockState there = level.getBlockState(pos);
            if (!level.isLoaded(pos) || (!there.isAir() && !(there.canBeReplaced() && there.getFluidState().isEmpty()))) {
                continue;
            }
            if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(pos)).isEmpty() || !piece.state().canSurvive(level, pos)) {
                continue;
            }
            level.setBlock(pos, piece.state(), Block.UPDATE_ALL);
            BlockPos kept = pos.immutable();
            this.placed.add(kept);
            this.owned.add(kept);
        }
    }

    private void takeAllBack(ServerLevel level) {
        for (int i = this.placed.size() - 1; i >= 0; i--) {
            BlockPos pos = this.placed.get(i);
            BlockState there = level.getBlockState(pos);
            if (there.is(AntarchyObjects.CHITIN_BLOCK.get()) || there.is(AntarchyObjects.CHITIN_SPIKE.get())) {
                if (i % 4 == 0) {
                    level.levelEvent(2001, pos, Block.getId(there));
                }
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        this.placed.clear();
        this.owned.clear();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!reason.shouldSave() && this.level() instanceof ServerLevel level) {
            this.takeAllBack(level);
        }
        super.remove(reason);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(CURL + 3.0D, 0.0D, CURL + 3.0D).expandTowards(0.0D, this.height(), 0.0D);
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
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(RISEN, tag.contains("Risen") ? tag.getInt("Risen") : RISE_TICKS + 1);
        if (tag.getBoolean("Crumbling")) {
            this.entityData.set(CRUMBLED, 0);
        }
        this.placed.clear();
        this.owned.clear();
        for (long packed : tag.getLongArray("Placed")) {
            BlockPos pos = BlockPos.of(packed);
            this.placed.add(pos);
            this.owned.add(pos);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Risen", this.entityData.get(RISEN));
        tag.putBoolean("Crumbling", !this.standing());
        tag.putLongArray("Placed", this.placed.stream().mapToLong(BlockPos::asLong).toArray());
    }
}
