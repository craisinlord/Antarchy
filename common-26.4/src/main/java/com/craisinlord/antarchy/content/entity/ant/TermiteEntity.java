package com.craisinlord.antarchy.content.entity.ant;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.sounds.BlockSoundSet;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyGameRules;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.geckolib.animatable.GeoEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class TermiteEntity extends BaseAntEntity implements GeoEntity {
    private static final Map<Block, Boolean> STRIPPED_WOOD = new ConcurrentHashMap<>();
    private static final int WOOD_BITE_ANIMATION_TICKS = 8;
    private static final int WOOD_BITE_COOLDOWN_TICKS = 20 * 3;
    private static final int WOOD_SEARCH_INTERVAL_TICKS = 20;
    private static final int WOOD_REPATH_INTERVAL_TICKS = 6;
    private static final int WOOD_SEARCH_RADIUS_HORIZONTAL = 12;
    private static final int WOOD_SEARCH_RADIUS_VERTICAL = 4;
    private static final int LIGHT_FLEE_SEARCH_RADIUS = 6;
    private static final int LIGHT_FLEE_SEARCH_INTERVAL_TICKS = 10;
    private static final Vec3i[] IMMEDIATE_WOOD_OFFSETS = {
        new Vec3i(0, 1, 0),
        new Vec3i(0, 0, -1),
        new Vec3i(0, 0, 1),
        new Vec3i(1, 0, 0),
        new Vec3i(-1, 0, 0),
        new Vec3i(0, 1, -1),
        new Vec3i(0, 1, 1),
        new Vec3i(1, 1, 0),
        new Vec3i(-1, 1, 0),
    };
    @Nullable
    private BlockPos targetWoodPos;
    private int nextWoodBiteTick;
    private int nextWoodSearchTick;
    private int nextWoodRepathTick;
    private int nextLightFleeSearchTick;
    private int nextLightFleeRetryTick;
    @Nullable
    private BlockPos reachCheckedWoodPos;
    private boolean reachCheckedWoodResult;
    private int nextWoodReachCheckTick;

    public TermiteEntity(EntityType<? extends BaseAntEntity> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && this.targetWoodPos != null && !this.isValidWoodTarget(this.targetWoodPos)) {
            this.targetWoodPos = null;
        }
    }

    @Override
    protected ResourceKey<Level> destinationDimension() {
        return AntarchySettings.termiteDestinationDimension();
    }

    @Override
    protected TagKey<Item> activationItemsTag() {
        return AntarchyTags.Items.TERMITE_ACTIVATION_ITEMS;
    }

    @Override
    protected TagKey<Item> breedingFoodsTag() {
        return AntarchyTags.Items.TERMITE_BREEDING_FOODS;
    }

    @Override
    protected boolean requiresActivationReagent() {
        return AntarchySettings.termiteRequiresReagent();
    }

    @Override
    protected String activationMessageKey() {
        return "message.antarchy.termite_activated";
    }

    @Override
    protected String needsReagentMessageKey() {
        return "message.antarchy.termite_needs_reagent";
    }

    @Override
    protected double configuredMaxHealth() {
        return AntarchySettings.termiteHealth();
    }

    @Override
    protected boolean canForageGroundFood() {
        return false;
    }

    @Override
    protected boolean canMarch() {
        return false;
    }

    @Override
    protected boolean shouldUseBiteAnimation() {
        return true;
    }

    @Override
    protected boolean handlePriorityForaging() {
        if (this.isBlockLit(this.blockPosition())) {
            this.targetWoodPos = null;
            this.fleeBlockLight();
            return true;
        }

        if (!(this.level() instanceof ServerLevel serverLevel)
                || !serverLevel.getGameRules().get(GameRules.MOB_GRIEFING)
                || !serverLevel.getGameRules().get(AntarchyGameRules.RULE_DO_TERMITE_GREIFING)) {
            this.targetWoodPos = null;
            return false;
        }

        if (this.tryEatNearbyWood()) {
            this.targetWoodPos = null;
            return true;
        }

        BlockPos targetPos = this.getCurrentWoodTarget();
        if (targetPos == null) {
            return false;
        }

        Vec3 moveTarget = this.getWoodApproachTarget(targetPos);
        if (moveTarget == null) {
            this.targetWoodPos = null;
            return false;
        }

        if (this.tickCount >= this.nextWoodRepathTick) {
            boolean moving = this.getNavigation().moveTo(moveTarget.x, moveTarget.y, moveTarget.z, 1.22D);
            this.nextWoodRepathTick = this.tickCount + (moving ? WOOD_REPATH_INTERVAL_TICKS : WOOD_SEARCH_INTERVAL_TICKS);
        }
        return true;
    }

    private void fleeBlockLight() {
        if (this.tickCount < this.nextLightFleeRetryTick) {
            return;
        }
        if (this.tickCount < this.nextLightFleeSearchTick && !this.getNavigation().isDone()) {
            return;
        }
        this.nextLightFleeSearchTick = this.tickCount + LIGHT_FLEE_SEARCH_INTERVAL_TICKS;

        BlockPos origin = this.blockPosition();
        BlockPos bestPos = null;
        int bestLight = this.level().getBrightness(LightLayer.BLOCK, origin);
        double bestDistance = -1.0D;
        BlockPos.MutableBlockPos candidate = new BlockPos.MutableBlockPos();
        for (int dx = -LIGHT_FLEE_SEARCH_RADIUS; dx <= LIGHT_FLEE_SEARCH_RADIUS; dx++) {
            for (int dz = -LIGHT_FLEE_SEARCH_RADIUS; dz <= LIGHT_FLEE_SEARCH_RADIUS; dz++) {
                if (dx * dx + dz * dz > LIGHT_FLEE_SEARCH_RADIUS * LIGHT_FLEE_SEARCH_RADIUS) {
                    continue;
                }
                for (int dy = -2; dy <= 2; dy++) {
                    candidate.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    if (!this.isWalkableStandPos(candidate)) {
                        continue;
                    }
                    int light = this.level().getBrightness(LightLayer.BLOCK, candidate);
                    double distance = candidate.distSqr(origin);
                    if (light > bestLight || (light == bestLight && distance <= bestDistance)) {
                        continue;
                    }
                    bestPos = candidate.immutable();
                    bestLight = light;
                    bestDistance = distance;
                }
            }
        }

        if (bestPos == null || bestPos.equals(origin)) {
            this.failLightFlee();
            return;
        }
        Path path = this.getNavigation().createPath(bestPos, 0);
        if (path == null || !path.canReach() || !this.getNavigation().moveTo(path, 1.2D)) {
            this.failLightFlee();
        }
    }

    private void failLightFlee() {
        this.getNavigation().stop();
        this.nextLightFleeRetryTick = this.tickCount + LIGHT_FLEE_SEARCH_INTERVAL_TICKS;
    }

    private boolean tryEatNearbyWood() {
        if (this.tickCount < this.nextWoodBiteTick) {
            return false;
        }

        BlockPos basePos = this.blockPosition();
        for (Vec3i offset : IMMEDIATE_WOOD_OFFSETS) {
            BlockPos targetPos = basePos.offset(offset);
            BlockState targetState = this.level().getBlockState(targetPos);
            if (!this.isTermiteEdible(targetState) || this.isBlockLit(targetPos)) {
                continue;
            }

            if (this.tryStripWood(targetPos, targetState)) {
                return true;
            }

            if (targetState.is(AntarchyTags.Blocks.TERMITE_FOODS) || this.isStrippedWoodState(targetState)) {
                BlockSoundSet soundType = targetState.getSounds(this.level());
                this.triggerBiteAnimation(WOOD_BITE_ANIMATION_TICKS);
                this.nextWoodBiteTick = this.tickCount + WOOD_BITE_COOLDOWN_TICKS;
                this.level().destroyBlock(targetPos, false, this);
                this.level().playSound(null, targetPos, soundType.breakSound().map(Holder::value).orElse(null), this.getSoundSource(), 0.7F, 1.1F);
                this.playSound(AntarchySoundEvents.ANT_BITE.get(), 0.35F, 0.95F + this.random.nextFloat() * 0.1F);
                return true;
            }
        }

        return false;
    }

    @Nullable
    private BlockPos getCurrentWoodTarget() {
        if (this.targetWoodPos != null && this.isValidWoodTarget(this.targetWoodPos) && this.canReachWoodTarget(this.targetWoodPos)) {
            return this.targetWoodPos;
        }

        if (this.tickCount < this.nextWoodSearchTick) {
            return null;
        }

        this.nextWoodSearchTick = this.tickCount + WOOD_SEARCH_INTERVAL_TICKS;
        BlockPos foundPos = this.findClosestWoodTarget();
        if (foundPos != null && !foundPos.equals(this.targetWoodPos)) {
            this.nextWoodRepathTick = 0;
        }
        this.targetWoodPos = foundPos;
        return this.targetWoodPos;
    }

    @Nullable
    private BlockPos findClosestWoodTarget() {
        BlockPos origin = this.blockPosition();
        int ox = origin.getX();
        int oy = origin.getY();
        int oz = origin.getZ();
        BlockPos bestPos = null;
        double bestDistSq = Double.MAX_VALUE;
        BlockPos.MutableBlockPos candidate = new BlockPos.MutableBlockPos();

        for (int r = 0; r <= WOOD_SEARCH_RADIUS_HORIZONTAL; r++) {
            if (bestPos != null && bestDistSq <= (double)(r * r)) {
                break;
            }
            for (int dy = -WOOD_SEARCH_RADIUS_VERTICAL; dy <= WOOD_SEARCH_RADIUS_VERTICAL + 2; dy++) {
                if (r == 0) {
                    candidate.set(ox, oy + dy, oz);
                    if (this.isValidWoodTarget(candidate)) {
                        double d = candidate.distSqr(origin);
                        if (d < bestDistSq) { bestDistSq = d; bestPos = candidate.immutable(); }
                    }
                    continue;
                }
                for (int dx = -r; dx <= r; dx++) {
                    candidate.set(ox + dx, oy + dy, oz - r);
                    if (this.isValidWoodTarget(candidate)) {
                        double d = candidate.distSqr(origin);
                        if (d < bestDistSq) { bestDistSq = d; bestPos = candidate.immutable(); }
                    }
                    candidate.set(ox + dx, oy + dy, oz + r);
                    if (this.isValidWoodTarget(candidate)) {
                        double d = candidate.distSqr(origin);
                        if (d < bestDistSq) { bestDistSq = d; bestPos = candidate.immutable(); }
                    }
                }
                for (int dz = -r + 1; dz <= r - 1; dz++) {
                    candidate.set(ox - r, oy + dy, oz + dz);
                    if (this.isValidWoodTarget(candidate)) {
                        double d = candidate.distSqr(origin);
                        if (d < bestDistSq) { bestDistSq = d; bestPos = candidate.immutable(); }
                    }
                    candidate.set(ox + r, oy + dy, oz + dz);
                    if (this.isValidWoodTarget(candidate)) {
                        double d = candidate.distSqr(origin);
                        if (d < bestDistSq) { bestDistSq = d; bestPos = candidate.immutable(); }
                    }
                }
            }
        }

        return bestPos;
    }

    private boolean isValidWoodTarget(BlockPos targetPos) {
        return this.isTermiteEdible(this.level().getBlockState(targetPos)) && !this.isBlockLit(targetPos);
    }

    private boolean isBlockLit(BlockPos pos) {
        return AntarchySettings.termitesFearBlockLight()
                && this.level().getBrightness(LightLayer.BLOCK, pos) > 0;
    }

    private boolean isTermiteEdible(BlockState state) {
        return !state.isAir() && (state.is(AntarchyTags.Blocks.TERMITE_FOODS) || this.isStrippedWoodState(state));
    }

    private boolean tryStripWood(BlockPos targetPos, BlockState targetState) {
        BlockState strippedState = this.getStrippedState(targetState);
        if (strippedState == null) {
            return false;
        }

        BlockSoundSet soundType = targetState.getSounds(this.level());
        this.triggerBiteAnimation(WOOD_BITE_ANIMATION_TICKS);
        this.nextWoodBiteTick = this.tickCount + WOOD_BITE_COOLDOWN_TICKS;
        this.level().setBlock(targetPos, strippedState, Block.UPDATE_ALL_IMMEDIATE);
        this.level().playSound(null, targetPos, soundType.breakSound().map(Holder::value).orElse(null), this.getSoundSource(), 0.6F, 1.2F);
        this.playSound(AntarchySoundEvents.ANT_BITE.get(), 0.35F, 0.95F + this.random.nextFloat() * 0.1F);
        return true;
    }

    @Nullable
    private BlockState getStrippedState(BlockState state) {
        Identifier blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (blockId == null || this.isStrippedWoodState(state) || !this.isStripTargetState(state, blockId.getPath())) {
            return null;
        }

        String path = blockId.getPath();
        if (path.startsWith("mossy_")) {
            path = path.substring("mossy_".length());
        }

        Identifier strippedId = Identifier.fromNamespaceAndPath(blockId.getNamespace(), "stripped_" + path);
        Block strippedBlock = BuiltInRegistries.BLOCK.getOptional(strippedId).orElse(null);
        if (strippedBlock == null) {
            return null;
        }

        BlockState strippedState = strippedBlock.defaultBlockState();
        if (state.hasProperty(RotatedPillarBlock.AXIS) && strippedState.hasProperty(RotatedPillarBlock.AXIS)) {
            strippedState = strippedState.setValue(RotatedPillarBlock.AXIS, state.getValue(RotatedPillarBlock.AXIS));
        }
        return strippedState;
    }

    private boolean isStripTargetState(BlockState state, String path) {
        return state.is(BlockTags.LOGS) || path.endsWith("_wood");
    }

    private boolean isStrippedWoodState(BlockState state) {
        return STRIPPED_WOOD.computeIfAbsent(state.getBlock(), TermiteEntity::isStrippedWood);
    }

    private static boolean isStrippedWood(Block block) {
        Identifier blockId = BuiltInRegistries.BLOCK.getKey(block);
        if (blockId == null) {
            return false;
        }

        String path = blockId.getPath();
        return path.startsWith("stripped_") && (path.endsWith("_log") || path.endsWith("_wood") || path.endsWith("_stem") || path.endsWith("_hyphae"));
    }

    private boolean canReachWoodTarget(BlockPos targetPos) {
        if (targetPos.equals(this.reachCheckedWoodPos) && this.tickCount < this.nextWoodReachCheckTick) {
            return this.reachCheckedWoodResult;
        }

        BlockPos approachPos = this.getWoodApproachBlockPos(targetPos);
        Path path = approachPos == null ? null : this.getNavigation().createPath(approachPos, 0);
        this.reachCheckedWoodPos = targetPos;
        this.reachCheckedWoodResult = path != null && path.canReach();
        this.nextWoodReachCheckTick = this.tickCount + WOOD_SEARCH_INTERVAL_TICKS;
        return this.reachCheckedWoodResult;
    }

    @Nullable
    private BlockPos getWoodApproachBlockPos(BlockPos targetPos) {
        BlockPos belowTarget = targetPos.below();
        if (this.isWalkableStandPos(belowTarget)) {
            return belowTarget;
        }

        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos sidePos = targetPos.relative(direction);
            if (this.isWalkableStandPos(sidePos)) {
                return sidePos;
            }

            BlockPos belowSidePos = sidePos.below();
            if (this.isWalkableStandPos(belowSidePos)) {
                return belowSidePos;
            }
        }

        return null;
    }

    @Nullable
    private Vec3 getWoodApproachTarget(BlockPos targetPos) {
        BlockPos approachPos = this.getWoodApproachBlockPos(targetPos);
        return approachPos == null ? null : Vec3.atBottomCenterOf(approachPos);
    }

    private boolean isWalkableStandPos(BlockPos pos) {
        if (!this.level().getBlockState(pos).isAir() || !this.level().getBlockState(pos.above()).isAir()) {
            return false;
        }
        BlockPos floor = pos.below();
        return this.level().getBlockState(floor).isFaceSturdy(this.level(), floor, Direction.UP);
    }
}
