package com.craisinlord.antarchy.content.entity.hercules;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.boss.BossSyncTags;
import com.craisinlord.antarchy.content.entity.HerculesBeetleEntity;
import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.anthology.boss.MotionPath;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityInLevelCallback;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class HerculesRockEntity extends Entity {
    private static final EntityDataAccessor<String> BODY = SynchedEntityData.defineId(HerculesRockEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> ANGLE = SynchedEntityData.defineId(HerculesRockEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> CHIPS = SynchedEntityData.defineId(HerculesRockEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> JOLT = SynchedEntityData.defineId(HerculesRockEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<String> STATE = SynchedEntityData.defineId(HerculesRockEntity.class, EntityDataSerializers.STRING);

    public static final double SLAB_HALF_WIDTH = 2.0D;
    public static final double SLAB_HALF_THICKNESS = 0.5D;
    public static final double SLAB_SUNK = 0.55D;
    public static final double LEDGE_HALF_WIDTH = 2.5D;
    public static final double LEDGE_DEPTH = 3.0D;
    public static final double LEDGE_TILT = 0.52D;
    private static final double LEDGE_JOLT = 0.42D;
    private static final double LEDGE_RISE_TICKS = 4.4D;
    private static final int SOLID_DELAY = 4;
    private static final double BLEND_OUT_TICKS = 5.0D;
    private static final double VIEW_DISTANCE_SQR = 128.0D * 128.0D;
    private static final int[] CHIP_ORDER = {10, 8, 3, 9, 0, 7};
    private static final int CHIPS_PER_BLOW = 2;
    private static final int LOOSE_LIFETIME = 600;
    private static final int PLACED_LIFETIME = 3600;

    private static final List<HerculesRockEntity> SERVER_SOLIDS = new CopyOnWriteArrayList<>();
    private static final List<HerculesRockEntity> CLIENT_SOLIDS = new CopyOnWriteArrayList<>();

    @Nullable
    private HerculesBeetleEntity owner;
    private HerculesRockShape shape = HerculesRockShape.SLAB;
    private BlockState[] blocks = new BlockState[0];
    private Stance pose = Stance.HELD;
    private boolean placing;
    private long poseStart;
    @Nullable
    private MotionPath path;
    private float spin;
    private Vec3 grabbedFrom = Vec3.ZERO;
    private int grabTicks;
    private List<AABB> boxes = List.of();
    private Vec3 heldAt = Vec3.ZERO;
    private final Quaternionf heldTurn = new Quaternionf();
    private double heldSeen = -100.0D;

    public HerculesRockEntity(EntityType<? extends HerculesRockEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    static HerculesRockEntity create(ServerLevel level, HerculesBeetleEntity owner, HerculesRockShape shape, BlockState[] blocks, Vec3 at, double angle) {
        HerculesRockEntity rock = new HerculesRockEntity(AntarchyObjects.HERCULES_ROCK.get(), level);
        rock.owner = owner;
        rock.setPos(at);
        rock.entityData.set(ANGLE, (float) angle);
        CompoundTag body = new CompoundTag();
        body.putInt("Shape", shape.ordinal());
        int[] ids = new int[shape.cells().size()];
        for (int i = 0; i < ids.length; i++) {
            ids[i] = Block.getId(blocks[i % blocks.length]);
        }
        body.putIntArray("Blocks", ids);
        rock.entityData.set(BODY, BossSyncTags.encode(body));
        rock.readBody();
        return rock;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(BODY, "");
        builder.define(ANGLE, 0.0F);
        builder.define(CHIPS, 0);
        builder.define(JOLT, 0L);
        builder.define(STATE, "");
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (!this.level().isClientSide()) {
            return;
        }
        if (BODY.equals(key)) {
            this.readBody();
        } else if (STATE.equals(key)) {
            this.readState();
        }
    }

    private void readBody() {
        CompoundTag body = BossSyncTags.decode(this.entityData.get(BODY));
        this.shape = HerculesRockShape.byId(body.getIntOr("Shape", 0));
        int[] ids = body.getIntArray("Blocks").orElse(new int[0]);
        this.blocks = new BlockState[ids.length];
        for (int i = 0; i < ids.length; i++) {
            this.blocks[i] = Block.stateById(ids[i]);
        }
    }

    private void readState() {
        CompoundTag tag = BossSyncTags.decode(this.entityData.get(STATE));
        this.pose = Stance.byId(tag.getIntOr("Stance", 0));
        this.poseStart = tag.getLongOr("Start", 0L);
        this.spin = tag.getFloatOr("Spin", 0.0F);
        this.path = tag.contains("Path") ? MotionPath.load(tag.getCompoundOrEmpty("Path")) : null;
        this.grabbedFrom = new Vec3(tag.getDoubleOr("FromX", 0.0D), tag.getDoubleOr("FromY", 0.0D), tag.getDoubleOr("FromZ", 0.0D));
        this.grabTicks = tag.getIntOr("Grab", 0);
        if (this.pose.placed) {
            this.place(this.grabbedFrom);
            this.setOldPosAndRot();
        } else if (this.path != null) {
            this.place(this.path.at(BossClock.now(this.level())));
            this.setOldPosAndRot();
        }
        this.boxes = List.of();
    }

    private void pose(Stance pose, long start, @Nullable MotionPath path, float spin, Vec3 from, int grabTicks) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Stance", pose.ordinal());
        tag.putLong("Start", start);
        tag.putFloat("Spin", spin);
        if (path != null) {
            tag.put("Path", path.save());
        }
        tag.putDouble("FromX", from.x);
        tag.putDouble("FromY", from.y);
        tag.putDouble("FromZ", from.z);
        tag.putInt("Grab", grabTicks);
        this.entityData.set(STATE, BossSyncTags.encode(tag));
        this.readState();
    }

    void stand(Vec3 ground, double angle) {
        this.entityData.set(ANGLE, (float) angle);
        this.pose(Stance.STANDING, this.level().getGameTime(), null, 0.0F, ground.add(0.0D, 1.5D - SLAB_SUNK, 0.0D), 0);
    }

    void lie(Vec3 edge, double angle) {
        this.entityData.set(ANGLE, (float) angle);
        this.pose(Stance.LEDGE, this.level().getGameTime(), null, 0.0F, edge.add(HerculesFight.direction(angle).scale(LEDGE_DEPTH)), 0);
    }

    void hold(int blendTicks) {
        this.pose(Stance.HELD, this.level().getGameTime(), null, 0.0F, this.position(), blendTicks);
    }

    void fly(MotionPath path, float turns) {
        this.pose(Stance.FLYING, this.level().getGameTime(), path, turns, this.position(), 0);
    }

    void turn(double angle) {
        this.entityData.set(ANGLE, (float) angle);
    }

    void jolt() {
        this.entityData.set(JOLT, this.level().getGameTime());
    }

    void chip() {
        this.entityData.set(CHIPS, this.entityData.get(CHIPS) + 1);
    }

    public HerculesRockShape shape() {
        return this.shape;
    }

    public Stance stance() {
        return this.pose;
    }

    public long poseStart() {
        return this.poseStart;
    }

    public int grabTicks() {
        return this.grabTicks;
    }

    public Vec3 grabbedFrom() {
        return this.grabbedFrom;
    }

    public double angle() {
        return this.entityData.get(ANGLE);
    }

    int age() {
        return (int) (this.level().getGameTime() - this.poseStart);
    }

    public BlockState block(int cell) {
        int lost = this.entityData.get(CHIPS) * CHIPS_PER_BLOW;
        for (int i = 0; i < lost && i < CHIP_ORDER.length; i++) {
            if (CHIP_ORDER[i] == cell) {
                return Blocks.AIR.defaultBlockState();
            }
        }
        return cell < this.blocks.length ? this.blocks[cell] : Blocks.AIR.defaultBlockState();
    }

    public Vec3 base() {
        return switch (this.pose) {
            case STANDING -> this.position().add(0.0D, SLAB_SUNK - 1.5D, 0.0D);
            case LEDGE -> this.position().subtract(HerculesFight.direction(this.angle()).scale(LEDGE_DEPTH * 0.5D));
            default -> this.position();
        };
    }

    public Vec3 placeAt(double time) {
        return this.path != null ? this.path.at(time) : this.grabbedFrom;
    }

    public Quaternionf turnAt(double time) {
        Quaternionf turn = new Quaternionf().rotationY(this.entityData.get(ANGLE));
        double sinceJolt = time - this.entityData.get(JOLT);
        if (this.pose == Stance.LEDGE) {
            double rise = Math.clamp((time - this.poseStart) / LEDGE_RISE_TICKS, 0.0D, 1.0D);
            double tilt = LEDGE_TILT * rise * (2.0D - rise);
            if (this.entityData.get(JOLT) != 0L) {
                double jerk = Math.clamp(sinceJolt / 3.0D, 0.0D, 1.0D);
                tilt += LEDGE_JOLT * jerk * (2.0D - jerk);
            }
            return turn.rotateX((float) tilt);
        }
        if (this.pose == Stance.STANDING) {
            double lean = -0.06D;
            if (this.entityData.get(JOLT) != 0L && sinceJolt >= 0.0D && sinceJolt < 14.0D) {
                lean += Math.sin(sinceJolt * 1.4D) * 0.09D * (1.0D - sinceJolt / 14.0D);
            }
            return turn.rotateX((float) lean);
        }
        if (this.pose == Stance.FLYING && this.path != null) {
            double length = Math.max(1.0D, this.path.endTime() - this.path.startTime());
            double fraction = Math.clamp((time - this.path.startTime()) / length, 0.0D, 1.0D);
            return turn.rotateX((float) (fraction * this.spin * Math.PI * 2.0D));
        }
        return turn;
    }

    public void sawHeldAt(Vec3 at, Quaternionf turn, double time) {
        this.heldAt = at;
        this.heldTurn.set(turn);
        this.heldSeen = time;
    }

    public Vec3 heldAt() {
        return this.heldAt;
    }

    public Quaternionf heldTurn() {
        return this.heldTurn;
    }

    public double releaseBlend(double time) {
        if (this.pose != Stance.FLYING || this.heldSeen < this.poseStart - 8.0D) {
            return 1.0D;
        }
        return Math.clamp((time - this.poseStart) / BLEND_OUT_TICKS, 0.0D, 1.0D);
    }

    @Override
    public void tick() {
        this.setOldPosAndRot();
        if (this.path != null) {
            this.place(this.path.at(BossClock.now(this.level())));
        }
        if (this.level() instanceof ServerLevel) {
            int limit = this.pose.placed ? PLACED_LIFETIME : LOOSE_LIFETIME;
            long since = this.poseStart == 0L ? this.tickCount : this.age();
            if (this.owner == null || this.owner.isRemoved() || !this.owner.isAlive() || this.owner.level() != this.level() || since > limit) {
                this.crumble();
                return;
            }
            if (this.pose == Stance.HELD) {
                this.setPos(this.owner.position().add(0.0D, 3.0D, 0.0D));
            }
        }
        this.updateSolids();
    }

    private void updateSolids() {
        List<HerculesRockEntity> solids = this.level().isClientSide() ? CLIENT_SOLIDS : SERVER_SOLIDS;
        boolean solid = this.pose.placed && BossClock.now(this.level()) >= this.poseStart + SOLID_DELAY;
        if (!solid) {
            solids.remove(this);
            this.boxes = List.of();
            return;
        }
        if (this.boxes.isEmpty()) {
            this.boxes = this.buildBoxes();
        }
        if (!solids.contains(this)) {
            solids.add(this);
        }
    }

    @Override
    public void onClientRemoval() {
        super.onClientRemoval();
        this.forget();
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        this.forget();
    }

    @Override
    public void setLevelCallback(EntityInLevelCallback callback) {
        super.setLevelCallback(new EntityInLevelCallback() {
            @Override
            public void onMove() {
                callback.onMove();
            }

            @Override
            public void onRemove(RemovalReason reason) {
                HerculesRockEntity.this.forget();
                callback.onRemove(reason);
            }
        });
    }

    private void forget() {
        SERVER_SOLIDS.remove(this);
        CLIENT_SOLIDS.remove(this);
    }

    private List<AABB> buildBoxes() {
        List<AABB> built = new ArrayList<>();
        double sin = Math.sin(this.angle());
        double cos = Math.cos(this.angle());
        if (this.pose == Stance.STANDING) {
            double half = 0.25D * (Math.abs(sin) + Math.abs(cos));
            double top = this.getY() + 1.5D;
            for (int across = 0; across < 8; across++) {
                double side = -1.75D + across * 0.5D;
                for (int deep = -1; deep <= 1; deep += 2) {
                    double along = deep * 0.25D;
                    double x = this.getX() + cos * side + sin * along;
                    double z = this.getZ() - sin * side + cos * along;
                    built.add(new AABB(x - half, this.getY() - 1.5D, z - half, x + half, across >= 6 ? top - 1.0D : top, z + half));
                }
            }
            return built;
        }
        for (int row = 0; row < 3; row++) {
            double back = 0.5D + row;
            double top = this.getY() + back * Math.tan(LEDGE_TILT);
            for (int side = -2; side <= 2; side++) {
                double x = this.getX() + cos * side - sin * back;
                double z = this.getZ() - sin * side - cos * back;
                built.add(new AABB(x - 0.5D, this.getY() - 1.0D, z - 0.5D, x + 0.5D, top, z + 0.5D));
            }
        }
        return built;
    }

    public static List<VoxelShape> solidsNear(Entity mover, AABB area, List<VoxelShape> found) {
        List<HerculesRockEntity> solids = mover.level().isClientSide() ? CLIENT_SOLIDS : SERVER_SOLIDS;
        if (solids.isEmpty() || mover instanceof HerculesBeetleEntity || mover instanceof HerculesRockEntity) {
            return found;
        }
        List<VoxelShape> combined = null;
        AABB reach = area.inflate(1.0E-7D);
        for (HerculesRockEntity rock : solids) {
            if (rock.isRemoved() || rock.level() != mover.level()) {
                if (rock.isRemoved() || mover.level().isClientSide() || rock.level().getServer() != mover.level().getServer()) {
                    solids.remove(rock);
                }
                continue;
            }
            for (AABB box : rock.boxes) {
                if (box.intersects(reach)) {
                    if (combined == null) {
                        combined = new ArrayList<>(found);
                    }
                    combined.add(Shapes.create(box));
                }
            }
        }
        return combined == null ? found : combined;
    }

    public static boolean supports(Entity entity) {
        for (HerculesRockEntity rock : entity.level().isClientSide() ? CLIENT_SOLIDS : SERVER_SOLIDS) {
            if (!rock.isRemoved() && rock.level() == entity.level()) {
                AABB feet = entity.getBoundingBox().inflate(0.07D).expandTowards(0.0D, -0.55D, 0.0D);
                for (AABB box : rock.boxes) {
                    if (box.intersects(feet)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    void crumble() {
        if (this.level() instanceof ServerLevel level && !this.isRemoved()) {
            Quaternionf turn = this.turnAt(level.getGameTime());
            int step = Math.max(1, this.shape.cells().size() / 14);
            for (int i = 0; i < this.shape.cells().size(); i += step) {
                BlockState state = this.block(i);
                if (state.isAir()) {
                    continue;
                }
                Vec3 cell = this.shape.cells().get(i).add(0.5D, 0.5D, 0.5D).scale(this.shape.scale());
                Vector3f spot = turn.transform(new Vector3f((float) cell.x, (float) cell.y, (float) cell.z));
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                        this.getX() + spot.x, this.getY() + spot.y, this.getZ() + spot.z, 6, 0.4D, 0.35D, 0.4D, 0.12D);
            }
            SoundEvent sound = BlockSounds.breaking(level, this.block(0).isAir() ? Blocks.STONE.defaultBlockState() : this.block(0));
            level.playSound(null, this.getX(), this.getY(), this.getZ(), sound, SoundSource.HOSTILE, 2.2F, 0.6F);
        }
        this.discard();
    }

    @Override
    public void setPos(double x, double y, double z) {
        if (this.placing || this.pose == null || this.pose == Stance.HELD || !this.level().isClientSide()) {
            super.setPos(x, y, z);
        }
    }

    private void place(Vec3 spot) {
        this.placing = true;
        this.setPos(spot);
        this.placing = false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < VIEW_DISTANCE_SQR;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel serverLevel, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }

    public enum Stance {
        HELD(false),
        FLYING(false),
        STANDING(true),
        LEDGE(true);

        private static final Stance[] VALUES = values();
        final boolean placed;

        Stance(boolean placed) {
            this.placed = placed;
        }

        static Stance byId(int id) {
            return VALUES[Math.floorMod(id, VALUES.length)];
        }
    }
}
