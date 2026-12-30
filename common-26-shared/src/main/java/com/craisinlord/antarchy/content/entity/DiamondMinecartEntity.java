package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.config.AntarchySettings;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class DiamondMinecartEntity extends Minecart {
    private static final long INPUT_TIMEOUT_TICKS = 5L;
    private static final long COLLISION_COOLDOWN_TICKS = 10L;
    private static final EntityDataAccessor<Float> SYNCED_SPEED =
            SynchedEntityData.defineId(DiamondMinecartEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> SYNCED_FACING =
            SynchedEntityData.defineId(DiamondMinecartEntity.class, EntityDataSerializers.INT);

    private byte inputFlags = 0;
    private long lastInputGameTime = Long.MIN_VALUE;
    private float currentSpeed = 0.0F;
    private Direction facingDir = Direction.SOUTH;
    private BlockPos lastBlockPos = null;
    private boolean railWarningCooldown = false;
    private final Map<Integer, Long> collisionCooldowns = new HashMap<>();

    private final Item dropItem;

    private record RailPlan(RailShape currentShape, BlockPos nextPos, RailShape nextShape) {
    }

    public DiamondMinecartEntity(EntityType<? extends DiamondMinecartEntity> entityType, Level level, Item dropItem) {
        super(entityType, level);
        this.dropItem = dropItem;
    }

    public DiamondMinecartEntity(EntityType<? extends DiamondMinecartEntity> entityType, Level level,
                                 double x, double y, double z, Item dropItem) {
        super(entityType, level);
        this.setPos(x, y, z);
        this.dropItem = dropItem;
    }

    @Override
    protected Item getDropItem() {
        return this.dropItem;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(this.dropItem);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNCED_SPEED, 0.0F);
        builder.define(SYNCED_FACING, 2);
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putString("DiamondFacing", this.facingDir.getName());
        output.putFloat("DiamondSpeed", this.currentSpeed);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        input.getString("DiamondFacing").ifPresent(name -> {
            Direction direction = Direction.byName(name);
            if (direction != null && direction.getAxis() != Direction.Axis.Y) {
                this.facingDir = direction;
            }
        });
        this.currentSpeed = input.getFloatOr("DiamondSpeed", 0.0F);
    }

    @Override
    protected double getMaxSpeed(ServerLevel level) {
        return AntarchySettings.diamondMinecartEnabled()
                ? AntarchySettings.diamondMinecartMaxSpeed()
                : 0.4D;
    }

    public void onInputReceived(byte flags) {
        this.inputFlags = flags;
        this.lastInputGameTime = this.level().getGameTime();
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
            this.serverTick();
        }
    }

    private void serverTick() {
        if (!AntarchySettings.diamondMinecartEnabled()) {
            this.inputFlags = 0;
            this.lastInputGameTime = Long.MIN_VALUE;
            this.currentSpeed = 0.0F;
            this.collisionCooldowns.clear();
            this.entityData.set(SYNCED_SPEED, 0.0F);
            this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
            return;
        }

        if (this.level().getGameTime() - this.lastInputGameTime > INPUT_TIMEOUT_TICKS) {
            this.inputFlags = 0;
        }

        Player rider = this.getRidingPlayer();
        boolean hasRider = rider != null;

        if (!hasRider) {
            this.inputFlags = 0;
            this.lastInputGameTime = Long.MIN_VALUE;
        }

        if (this.lastBlockPos == null) {
            this.lastBlockPos = this.getRailPos();
        }

        if (hasRider) {
            float cruiseSpeed = (float) AntarchySettings.diamondMinecartCruiseSpeed();
            float maxSpeed = (float) AntarchySettings.diamondMinecartMaxSpeed();
            float accel = (float) AntarchySettings.diamondMinecartAcceleration();
            float decel = (float) AntarchySettings.diamondMinecartDeceleration();
            float coast = (float) AntarchySettings.diamondMinecartCoastDeceleration();

            cruiseSpeed = Math.max(0.0F, Math.min(cruiseSpeed, maxSpeed));

            boolean forward = (this.inputFlags & 0x01) != 0;
            boolean back = (this.inputFlags & 0x02) != 0;

            boolean braking = back && !forward;
            float targetSpeed = forward ? maxSpeed : braking ? 0.0F : cruiseSpeed;

            if (this.currentSpeed <= 0.0F && targetSpeed > 0.0F) {
                BlockPos startPos = this.getRailPos();
                this.currentSpeed = Math.min(accel, targetSpeed);
                this.planRoute(startPos, this.getStartEntry(startPos, rider), rider);
                this.lastBlockPos = startPos;
            } else if (braking) {
                this.currentSpeed = Math.max(this.currentSpeed - decel, 0.0F);
            } else if (this.currentSpeed < targetSpeed) {
                this.currentSpeed = Math.min(this.currentSpeed + accel, targetSpeed);
            } else if (this.currentSpeed > targetSpeed) {
                this.currentSpeed = Math.max(this.currentSpeed - coast, targetSpeed);
            }
        } else {
            float coast = (float) AntarchySettings.diamondMinecartCoastDeceleration();
            this.currentSpeed = Math.max(this.currentSpeed - coast, 0.0F);
            this.railWarningCooldown = false;
        }

        BlockPos currentPos = this.getRailPos();
        if (!currentPos.equals(this.lastBlockPos)) {
            this.planRoute(currentPos, this.facingDir, rider);
            this.lastBlockPos = currentPos;
        }

        this.entityData.set(SYNCED_SPEED, this.currentSpeed);
        this.entityData.set(SYNCED_FACING, facingDirectionIndex(this.facingDir));

        if (AntarchySettings.diamondMinecartMobDamageEnabled() && this.currentSpeed > 0.15F && hasRider && this.level() instanceof ServerLevel serverLevel) {
            this.applyMobCollisionDamage(serverLevel);
        }

        this.applyControlledVelocity();
    }

    private void applyControlledVelocity() {
        double speed = this.currentSpeed;
        this.setDeltaMovement(
                this.facingDir.getStepX() * speed,
                this.getDeltaMovement().y,
                this.facingDir.getStepZ() * speed
        );
    }

    private void planRoute(BlockPos pos, Direction entry, @Nullable Player rider) {
        boolean laysRails = rider != null && AntarchySettings.diamondMinecartPlacesRails();
        BlockState state = this.level().getBlockState(pos);
        if (laysRails && !BaseRailBlock.isRail(state) && canPlaceRailAt(pos)) {
            if (!this.layRail(pos, getStockShape(entry), rider)) {
                return;
            }
            state = this.level().getBlockState(pos);
        }

        if (!BaseRailBlock.isRail(state)) {
            this.facingDir = rider != null ? this.getSteeredFacing(rider, entry) : entry;
            return;
        }

        RailShape shape = shapeOf(state);
        Direction exit = getExit(shape, entry.getOpposite());
        boolean bendable = laysRails && state.getBlock() instanceof RailBlock && getRise(shape) == null;
        Direction heading = this.chooseHeading(pos, shape, entry, exit, bendable, rider);
        if (!laysRails) {
            this.facingDir = heading;
            return;
        }

        RailPlan plan = this.buildRailPlan(pos, shape, entry, heading, bendable);
        if (plan == null) {
            this.facingDir = heading;
            if (this.isWall(pos.relative(heading))) {
                this.currentSpeed = 0.0F;
            }
            return;
        }

        BlockState next = this.level().getBlockState(plan.nextPos());
        if (BaseRailBlock.isRail(next)) {
            if (!meets(shapeOf(next), plan.nextShape(), heading.getOpposite())) {
                this.setRailShapeAt(plan.nextPos(), plan.nextShape(), rider);
            }
        } else if (!this.layRail(plan.nextPos(), plan.nextShape(), rider)) {
            return;
        }
        this.setRailShapeAt(pos, plan.currentShape(), rider);
        this.facingDir = heading;
    }

    private Direction chooseHeading(BlockPos pos, RailShape shape, Direction entry, @Nullable Direction exit, boolean bendable, @Nullable Player rider) {
        if (!bendable) {
            return exit != null ? exit : entry;
        }
        if (this.isSteering()) {
            return this.getSteeredFacing(rider, entry);
        }
        if (exit != null && (exit != entry || this.leadsOn(pos, shape, exit))) {
            return exit;
        }
        Direction look = this.getSteeredFacing(rider, entry);
        return look == entry.getOpposite() ? entry : look;
    }

    @Nullable
    private RailPlan buildRailPlan(BlockPos pos, RailShape shape, Direction entry, Direction heading, boolean bendable) {
        BlockPos ahead = pos.relative(heading);
        Direction rise = getRise(shape);
        if (rise == heading) {
            return canPlaceRailAt(ahead.above()) ? new RailPlan(shape, ahead.above(), getStockShape(heading)) : null;
        }

        RailShape currentShape = shape;
        if (bendable && getExit(shape, entry.getOpposite()) != heading) {
            currentShape = heading == entry ? getStockShape(heading) : getTurnShape(entry, heading);
        }
        if (canPlaceRailAt(ahead)) {
            return new RailPlan(currentShape, ahead, getStockShape(heading));
        }
        if (bendable && heading == entry && canPlaceRailAt(ahead.above()) && this.hasRoomAbove(pos)) {
            return new RailPlan(getAscendingShape(heading), ahead.above(), getStockShape(heading));
        }
        if (!this.isWall(ahead) && canPlaceRailAt(ahead.below())) {
            return new RailPlan(currentShape, ahead.below(), getAscendingShape(heading.getOpposite()));
        }
        return null;
    }

    private Direction getStartEntry(BlockPos pos, Player rider) {
        Direction look = getLookFacing(rider, this.facingDir);
        BlockState state = this.level().getBlockState(pos);
        if (!BaseRailBlock.isRail(state)) {
            return look;
        }

        RailShape shape = shapeOf(state);
        Direction first = getFirstEnd(shape);
        Direction second = getExit(shape, first);
        if (look == first) {
            return second.getOpposite();
        }
        if (look == second) {
            return first.getOpposite();
        }

        boolean firstLeadsOn = this.leadsOn(pos, shape, first);
        boolean secondLeadsOn = this.leadsOn(pos, shape, second);
        if (firstLeadsOn != secondLeadsOn) {
            return (firstLeadsOn ? first : second).getOpposite();
        }
        if (!firstLeadsOn && AntarchySettings.diamondMinecartPlacesRails() && state.getBlock() instanceof RailBlock && getRise(shape) == null) {
            return look;
        }
        Vec3 view = Vec3.directionFromRotation(0.0F, rider.getYRot());
        double towardsFirst = view.x * first.getStepX() + view.z * first.getStepZ();
        double towardsSecond = view.x * second.getStepX() + view.z * second.getStepZ();
        return (towardsFirst > towardsSecond ? second : first).getOpposite();
    }

    private boolean leadsOn(BlockPos pos, RailShape shape, Direction exit) {
        BlockPos ahead = pos.relative(exit);
        if (getRise(shape) == exit) {
            return BaseRailBlock.isRail(this.level().getBlockState(ahead.above()));
        }
        return BaseRailBlock.isRail(this.level().getBlockState(ahead))
                || BaseRailBlock.isRail(this.level().getBlockState(ahead.below()));
    }

    private boolean isWall(BlockPos pos) {
        return !this.level().getBlockState(pos).getCollisionShape(this.level(), pos).isEmpty();
    }

    private boolean hasRoomAbove(BlockPos pos) {
        return !this.isWall(pos.above()) && !this.isWall(pos.above(2));
    }

    private BlockPos getRailPos() {
        BlockPos pos = this.blockPosition();
        return BaseRailBlock.isRail(this.level().getBlockState(pos.below())) ? pos.below() : pos;
    }

    private boolean layRail(BlockPos pos, RailShape shape, Player rider) {
        if (!this.mayBuildAt(pos, rider)) {
            this.currentSpeed = 0.0F;
            return false;
        }
        if (!consumeRailFromInventory(rider)) {
            this.currentSpeed = 0.0F;
            if (!this.railWarningCooldown) {
                rider.sendOverlayMessage(
                        Component.translatable("message.antarchy.diamond_minecart.out_of_rails")
                );
                this.railWarningCooldown = true;
            }
            return false;
        }

        this.railWarningCooldown = false;
        this.level().setBlock(pos, Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, shape), 3);
        this.setRailShapeAt(pos, shape, rider);
        return true;
    }

    private void setRailShapeAt(BlockPos pos, RailShape shape, Player rider) {
        BlockState state = this.level().getBlockState(pos);
        if (state.getBlock() instanceof RailBlock && state.getValue(RailBlock.SHAPE) != shape && this.mayBuildAt(pos, rider)) {
            this.level().setBlock(pos, state.setValue(RailBlock.SHAPE, shape), 3);
        }
    }

    private boolean mayBuildAt(BlockPos pos, Player rider) {
        return this.level().mayInteract(rider, pos) && rider.mayUseItemAt(pos, Direction.UP, new ItemStack(Items.RAIL));
    }

    private boolean isSteering() {
        return ((this.inputFlags & 0x04) != 0) != ((this.inputFlags & 0x08) != 0);
    }

    private static RailShape shapeOf(BlockState state) {
        return state.getValue(((BaseRailBlock) state.getBlock()).getShapeProperty());
    }

    private static boolean meets(RailShape existing, RailShape wanted, Direction side) {
        if (getRise(wanted) != null) {
            return existing == wanted;
        }
        return getExit(existing, side) != null && getRise(existing) != side;
    }

    private static Direction getFirstEnd(RailShape shape) {
        return switch (shape) {
            case EAST_WEST, ASCENDING_EAST, ASCENDING_WEST, NORTH_EAST, SOUTH_EAST -> Direction.EAST;
            case NORTH_WEST, SOUTH_WEST -> Direction.WEST;
            default -> Direction.NORTH;
        };
    }

    private static Direction getSecondEnd(RailShape shape) {
        return switch (shape) {
            case EAST_WEST, ASCENDING_EAST, ASCENDING_WEST -> Direction.WEST;
            case NORTH_EAST, NORTH_WEST -> Direction.NORTH;
            default -> Direction.SOUTH;
        };
    }

    @Nullable
    private static Direction getExit(RailShape shape, Direction side) {
        Direction first = getFirstEnd(shape);
        Direction second = getSecondEnd(shape);
        return side == first ? second : side == second ? first : null;
    }

    @Nullable
    private static Direction getRise(RailShape shape) {
        return switch (shape) {
            case ASCENDING_NORTH -> Direction.NORTH;
            case ASCENDING_SOUTH -> Direction.SOUTH;
            case ASCENDING_EAST -> Direction.EAST;
            case ASCENDING_WEST -> Direction.WEST;
            default -> null;
        };
    }

    private boolean consumeRailFromInventory(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(Items.RAIL)) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    public static RailShape getStockShape(Direction facing) {
        return (facing == Direction.NORTH || facing == Direction.SOUTH)
                ? RailShape.NORTH_SOUTH
                : RailShape.EAST_WEST;
    }

    public static RailShape getTurnShape(Direction oldFacing, Direction newFacing) {
        Direction entry = oldFacing.getOpposite();
        Direction exit = newFacing;

        boolean hasNorth = entry == Direction.NORTH || exit == Direction.NORTH;
        boolean hasEast = entry == Direction.EAST || exit == Direction.EAST;
        boolean hasSouth = entry == Direction.SOUTH || exit == Direction.SOUTH;
        boolean hasWest = entry == Direction.WEST || exit == Direction.WEST;

        if (hasNorth && hasEast) {
            return RailShape.NORTH_EAST;
        }
        if (hasNorth && hasWest) {
            return RailShape.NORTH_WEST;
        }
        if (hasSouth && hasEast) {
            return RailShape.SOUTH_EAST;
        }
        if (hasSouth && hasWest) {
            return RailShape.SOUTH_WEST;
        }
        return getStockShape(newFacing);
    }

    private static RailShape getAscendingShape(Direction facing) {
        return switch (facing) {
            case NORTH -> RailShape.ASCENDING_NORTH;
            case SOUTH -> RailShape.ASCENDING_SOUTH;
            case EAST -> RailShape.ASCENDING_EAST;
            case WEST -> RailShape.ASCENDING_WEST;
            default -> RailShape.NORTH_SOUTH;
        };
    }

    private boolean canPlaceRailAt(BlockPos pos) {
        if (this.level().isOutsideBuildHeight(pos)
                || !this.level().hasChunkAt(pos)
                || !this.level().getWorldBorder().isWithinBounds(pos)) {
            return false;
        }
        BlockState existing = this.level().getBlockState(pos);
        return BaseRailBlock.isRail(existing)
                || (existing.isAir() || existing.canBeReplaced()) && Blocks.RAIL.defaultBlockState().canSurvive(this.level(), pos);
    }

    private void applyMobCollisionDamage(ServerLevel serverLevel) {
        double maxDamage = AntarchySettings.diamondMinecartMaxMobDamage();
        double maxSpeed = AntarchySettings.diamondMinecartMaxSpeed();
        float damage = maxSpeed <= 0.0D ? 0.0F : (float) (maxDamage * (this.currentSpeed / maxSpeed));
        if (damage <= 0.0F) {
            return;
        }

        long gameTime = this.level().getGameTime();
        this.collisionCooldowns.entrySet().removeIf(entry -> entry.getValue() <= gameTime);
        Vec3 horizontalVelocity = new Vec3(this.getDeltaMovement().x, 0.0D, this.getDeltaMovement().z);
        double velocityLength = horizontalVelocity.length();
        if (velocityLength < 1.0E-4D) {
            return;
        }
        Vec3 movementDirection = horizontalVelocity.scale(1.0D / velocityLength);

        DamageSource source = this.level().damageSources().generic();
        AABB hitBox = this.getBoundingBox().inflate(0.2D, 0.0D, 0.2D);
        List<LivingEntity> nearby = this.level().getEntitiesOfClass(LivingEntity.class, hitBox,
                entity -> !(entity instanceof Player player && this.hasPassenger(player))
                        && !entity.isInvulnerable());

        for (LivingEntity mob : nearby) {
            if (this.collisionCooldowns.containsKey(mob.getId())) {
                continue;
            }

            double dx = mob.getX() - this.getX();
            double dz = mob.getZ() - this.getZ();
            double distance = Math.sqrt(dx * dx + dz * dz);
            if (distance > 1.0E-4D) {
                Vec3 toMob = new Vec3(dx / distance, 0.0D, dz / distance);
                if (movementDirection.dot(toMob) < -0.2D) {
                    continue;
                }
            }

            if (!mob.hurtServer(serverLevel, source, damage)) {
                continue;
            }
            this.collisionCooldowns.put(mob.getId(), gameTime + COLLISION_COOLDOWN_TICKS);
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len > 0.001D) {
                mob.setDeltaMovement(mob.getDeltaMovement().add(
                        dx / len * 0.5D,
                        0.3D,
                        dz / len * 0.5D
                ));
            }
        }
    }

    @Nullable
    private Player getRidingPlayer() {
        for (Entity passenger : this.getPassengers()) {
            if (passenger instanceof Player player) {
                return player;
            }
        }
        return null;
    }

    private static Direction getLookFacing(Player rider, Direction fallback) {
        Direction direction = Direction.fromYRot(rider.getYRot());
        return direction.getAxis() == Direction.Axis.Y ? fallback : direction;
    }

    private Direction getSteeredFacing(Player rider, Direction fallback) {
        boolean left = (this.inputFlags & 0x04) != 0;
        boolean right = (this.inputFlags & 0x08) != 0;
        if (left != right) {
            return left ? fallback.getCounterClockWise() : fallback.getClockWise();
        }
        if ((this.inputFlags & 0x01) != 0) {
            return getLookFacing(rider, fallback);
        }
        return fallback;
    }

    private static int facingDirectionIndex(Direction dir) {
        return switch (dir) {
            case NORTH -> 0;
            case EAST -> 1;
            case WEST -> 3;
            default -> 2;
        };
    }
}
