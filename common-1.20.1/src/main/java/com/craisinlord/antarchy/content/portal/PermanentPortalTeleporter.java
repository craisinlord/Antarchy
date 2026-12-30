package com.craisinlord.antarchy.content.portal;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.entity.ant.AntTeleportHelper;
import com.craisinlord.antarchy.content.worldgen.elythia.ElythiaArrival;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class PermanentPortalTeleporter {
    static final int SEARCH_RADIUS = 24;
    private static final int VERTICAL_SEARCH = 24;
    static final int EXISTING_PORTAL_SEARCH_RADIUS = 128;
    private static final int BORDER_MARGIN = SEARCH_RADIUS + 8;
    private static final int ELYTHIA_MIN_ARRIVAL_Y = ElythiaArrival.MIN_ARRIVAL_Y;
    private static final ResourceKey<Level> ELYTHIA = ResourceKey.create(
            Registries.DIMENSION,
            Antarchy.id("elythia")
    );

    private PermanentPortalTeleporter() {
    }

    public record Transition(ServerLevel newLevel, Vec3 pos, float yRot, float xRot, boolean playPortalSound) {
    }

    public static void teleport(Entity entity, PermanentPortalType type) {
        if (!(entity.level() instanceof ServerLevel sourceLevel) || !entity.isAlive()) {
            return;
        }

        entity.setPortalCooldown();
        Transition transition = createTransition(sourceLevel, entity, entity.blockPosition(), type);
        if (transition == null) {
            return;
        }
        List<Mob> companions = entity instanceof ServerPlayer player && transition.newLevel() != sourceLevel
                ? AntTeleportHelper.collectCompanions(player)
                : List.of();
        Entity movedEntity = moveEntity(entity, transition);
        if (movedEntity != null) {
            movedEntity.setPortalCooldown();
            if (transition.playPortalSound() && movedEntity instanceof ServerPlayer player) {
                player.connection.send(new ClientboundLevelEventPacket(LevelEvent.SOUND_PORTAL_TRAVEL, BlockPos.ZERO, 0, false));
            }
            for (Mob companion : companions) {
                if (companion.isAlive()) {
                    Mob movedCompanion = AntTeleportHelper.moveCompanion(companion, transition.newLevel(), transition.pos());
                    if (movedCompanion != null) {
                        movedCompanion.setPortalCooldown();
                    }
                }
            }
        }
    }

    @Nullable
    public static Transition createTransition(ServerLevel sourceLevel, Entity entity, BlockPos portalPos, PermanentPortalType type) {
        ServerLevel destination = resolveDestination(sourceLevel, type);
        if (destination == null) {
            return null;
        }

        PortalArrivals.Prepared prepared = PortalArrivals.take(sourceLevel, entity, type);
        Vec3 arrival = findArrivalPosition(entity, destination, prepared != null ? prepared.target() : scaledTarget(sourceLevel, destination, portalPos), prepared != null ? prepared.searchCenter() : null, type);
        if (arrival == null) {
            if (entity instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("message.antarchy.teleport_arrival_failed"), true);
            }
            return null;
        }
        return new Transition(destination, arrival, entity.getYRot(), entity.getXRot(), true);
    }

    @Nullable
    static ServerLevel resolveDestination(ServerLevel sourceLevel, PermanentPortalType type) {
        if (sourceLevel.dimension() == type.primaryDimension()) {
            return sourceLevel.getServer().overworld();
        }
        return sourceLevel.getServer().getLevel(type.primaryDimension());
    }

    @Nullable
    private static Vec3 findArrivalPosition(Entity entity, ServerLevel destination, BlockPos preferredPos, @Nullable BlockPos searchCenter, PermanentPortalType type) {
        PermanentPortalShape existing = findExistingPortal(destination, preferredPos, type);
        if (existing != null) {
            Vec3 safePortalPosition = tryFindSafePosition(entity, destination, BlockPos.containing(existing.center()));
            return safePortalPosition != null ? safePortalPosition : existing.center();
        }

        preferredPos = searchCenter != null ? searchCenter : searchCenter(destination, preferredPos);
        AntTeleportHelper.loadArrivalSearchArea(destination, preferredPos, SEARCH_RADIUS);
        Vec3 safe = findSafeArrivalPosition(entity, destination, preferredPos, type);
        if (safe != null) {
            PermanentPortalShape created = createReturnPortal(destination, safe, type);
            if (created != null) {
                return created.center();
            }
            return createFallbackPortal(destination, BlockPos.containing(safe), type);
        }

        return createFallbackPortal(destination, fallbackArrivalPos(destination, preferredPos, type), type);
    }

    static BlockPos scaledTarget(ServerLevel source, ServerLevel destination, BlockPos portalPos) {
        double scale = DimensionType.getTeleportationScale(source.dimensionType(), destination.dimensionType());
        return clampInsideBorder(destination, portalPos.getX() * scale, portalPos.getY(), portalPos.getZ() * scale);
    }

    static BlockPos searchCenter(ServerLevel destination, BlockPos target) {
        BlockPos plateau = ElythiaArrival.nearestPlateau(destination, target);
        return clampInsideBorder(destination, plateau.getX(), plateau.getY(), plateau.getZ());
    }

    static CompletableFuture<BlockPos> searchCenterAsync(ServerLevel destination, BlockPos target) {
        return CompletableFuture.supplyAsync(() -> searchCenter(destination, target), Util.backgroundExecutor());
    }

    private static BlockPos clampInsideBorder(ServerLevel destination, double x, double y, double z) {
        WorldBorder border = destination.getWorldBorder();
        double margin = BORDER_MARGIN;
        double minX = border.getMinX() + margin;
        double maxX = border.getMaxX() - margin;
        double minZ = border.getMinZ() + margin;
        double maxZ = border.getMaxZ() - margin;
        double clampedX = minX <= maxX ? Mth.clamp(x, minX, maxX) : border.getCenterX();
        double clampedZ = minZ <= maxZ ? Mth.clamp(z, minZ, maxZ) : border.getCenterZ();
        return BlockPos.containing(clampedX, y, clampedZ);
    }

    private static BlockPos fallbackArrivalPos(ServerLevel destination, BlockPos preferredPos, PermanentPortalType type) {
        int[] yRange = getDimensionYRange(destination, type);
        if (yRange != null) {
            return new BlockPos(preferredPos.getX(), Mth.clamp(preferredPos.getY(), yRange[0] + 1, yRange[1] - 4), preferredPos.getZ());
        }
        BlockPos surface = destination.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, preferredPos);
        if (destination.dimension() == ELYTHIA && surface.getY() < ELYTHIA_MIN_ARRIVAL_Y) {
            return surface.atY(ELYTHIA_MIN_ARRIVAL_Y);
        }
        if (surface.getY() > destination.getMinBuildHeight() + 1) {
            return surface;
        }
        return preferredPos;
    }

    @Nullable
    static PermanentPortalShape findExistingPortal(ServerLevel level, BlockPos center, PermanentPortalType type) {
        PoiManager poiManager = level.getPoiManager();
        poiManager.ensureLoadedAndValid(level, center, EXISTING_PORTAL_SEARCH_RADIUS);
        Block portalBlock = type.portalBlock();
        List<BlockPos> candidates = portalCandidates(level, center, type);
        for (BlockPos pos : candidates) {
            BlockState state = level.getBlockState(pos);
            if (!state.is(portalBlock) || !state.hasProperty(BlockStateProperties.HORIZONTAL_AXIS)) {
                continue;
            }
            PermanentPortalShape shape = PermanentPortalShape.findActive(level, pos, type, state.getValue(BlockStateProperties.HORIZONTAL_AXIS));
            if (shape != null) {
                return shape;
            }
        }
        return null;
    }

    static List<BlockPos> portalCandidates(ServerLevel level, BlockPos center, PermanentPortalType type) {
        return level.getPoiManager().getInSquare(
                        holder -> holder.is(type.poiKey()), center, EXISTING_PORTAL_SEARCH_RADIUS, PoiManager.Occupancy.ANY)
                .map(PoiRecord::getPos)
                .filter(level.getWorldBorder()::isWithinBounds)
                .sorted(Comparator.<BlockPos>comparingDouble(pos -> horizontalDistanceSqr(pos, center))
                        .thenComparingInt(pos -> Math.abs(pos.getY() - center.getY())))
                .toList();
    }

    private static double horizontalDistanceSqr(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        return dx * dx + dz * dz;
    }

    @Nullable
    private static Vec3 findSafeArrivalPosition(Entity entity, ServerLevel destination, BlockPos preferredPos, PermanentPortalType type) {
        int[] yRange = getDimensionYRange(destination, type);
        if (yRange != null) {
            return findSafeArrivalPositionInYRange(entity, destination, preferredPos, yRange[0], yRange[1]);
        }

        Set<BlockPos> tried = new HashSet<>();
        boolean elythia = destination.dimension() == PermanentPortalType.ELYTHIA.primaryDimension();
        if (!elythia) {
            Vec3 safe = tryAround(entity, destination, preferredPos, tried);
            if (safe != null) {
                return safe;
            }
        }

        for (int radius = 0; radius <= SEARCH_RADIUS; radius++) {
            for (int xOff = -radius; xOff <= radius; xOff++) {
                for (int zOff = -radius; zOff <= radius; zOff++) {
                    if (radius > 0 && Math.abs(xOff) != radius && Math.abs(zOff) != radius) {
                        continue;
                    }

                    Vec3 safe = tryColumn(entity, destination, preferredPos.offset(xOff, 0, zOff), elythia, tried);
                    if (safe != null) {
                        return safe;
                    }
                }
            }
        }

        return elythia ? tryAround(entity, destination, preferredPos, tried) : null;
    }

    @Nullable
    private static Vec3 tryColumn(Entity entity, ServerLevel destination, BlockPos column, boolean elythia, Set<BlockPos> tried) {
        if (destination.hasChunkAt(column)) {
            BlockPos surface = destination.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
            if (elythia) {
                Vec3 safe = tryCandidate(entity, destination, surface, tried);
                return safe != null ? safe : tryCandidate(entity, destination, surface.above(), tried);
            }
            Vec3 safe = tryAround(entity, destination, surface, tried);
            if (safe == null) {
                safe = tryAround(entity, destination, destination.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, column), tried);
            }
            if (safe != null) {
                return safe;
            }
        }
        if (elythia) {
            return null;
        }
        for (int yOff = 0; yOff <= VERTICAL_SEARCH; yOff++) {
            Vec3 safe = tryAround(entity, destination, column.above(yOff), tried);
            if (safe == null && yOff > 0) {
                safe = tryAround(entity, destination, column.below(yOff), tried);
            }
            if (safe != null) {
                return safe;
            }
        }
        return null;
    }

    @Nullable
    private static Vec3 findSafeArrivalPositionInYRange(Entity entity, ServerLevel destination, BlockPos preferredPos, int minY, int maxY) {
        for (int radius = 0; radius <= SEARCH_RADIUS; radius++) {
            for (int xOff = -radius; xOff <= radius; xOff++) {
                for (int zOff = -radius; zOff <= radius; zOff++) {
                    if (radius > 0 && Math.abs(xOff) != radius && Math.abs(zOff) != radius) {
                        continue;
                    }

                    int x = preferredPos.getX() + xOff;
                    int z = preferredPos.getZ() + zOff;
                    for (int y = maxY; y >= minY + 1; y--) {
                        Vec3 safePos = tryFindSafePosition(entity, destination, new BlockPos(x, y, z));
                        if (safePos != null && safePos.y >= minY && safePos.y <= maxY) {
                            return safePos;
                        }
                    }
                }
            }
        }
        return null;
    }

    @Nullable
    private static Vec3 tryAround(Entity entity, ServerLevel destination, BlockPos pos, Set<BlockPos> tried) {
        Vec3 safe = tryCandidate(entity, destination, pos, tried);
        if (safe == null) {
            safe = tryCandidate(entity, destination, pos.above(), tried);
        }
        return safe != null ? safe : tryCandidate(entity, destination, pos.below(), tried);
    }

    @Nullable
    private static Vec3 tryCandidate(Entity entity, ServerLevel destination, BlockPos pos, Set<BlockPos> tried) {
        if (!tried.add(pos)) {
            return null;
        }
        if (destination.dimension() == PermanentPortalType.ELYTHIA.primaryDimension() && pos.getY() < ELYTHIA_MIN_ARRIVAL_Y) {
            return null;
        }
        return tryFindSafePosition(entity, destination, pos);
    }

    @Nullable
    private static Vec3 tryFindSafePosition(Entity entity, ServerLevel destination, BlockPos candidate) {
        if (!isSafeDismountAreaLoaded(destination, candidate)) {
            return null;
        }

        Vec3 safe = DismountHelper.findSafeDismountLocation(entity.getType(), destination, candidate, true);
        if (safe != null && isValidArrivalPosition(destination, safe)) {
            return safe;
        }

        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos offsetCandidate = candidate.relative(direction);
            if (!isSafeDismountAreaLoaded(destination, offsetCandidate)) {
                continue;
            }

            safe = DismountHelper.findSafeDismountLocation(entity.getType(), destination, offsetCandidate, true);
            if (safe != null && isValidArrivalPosition(destination, safe)) {
                return safe;
            }
        }

        return null;
    }

    private static Vec3 createFallbackPortal(ServerLevel destination, BlockPos preferredPos, PermanentPortalType type) {
        int minY = destination.getMinBuildHeight() + 2;
        int maxY = destination.getMaxBuildHeight() - 4;
        BlockPos center = new BlockPos(preferredPos.getX(), Mth.clamp(preferredPos.getY(), minY, maxY), preferredPos.getZ());
        BlockState platformState = type.platformBlock().defaultBlockState();

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                destination.setBlock(center.offset(dx, -1, dz), platformState, Block.UPDATE_ALL);
                for (int dy = 0; dy <= 4; dy++) {
                    destination.removeBlock(center.offset(dx, dy, dz), false);
                }
            }
        }

        PermanentPortalShape xShape = PermanentPortalShape.create(destination, center, type, Direction.Axis.X);
        if (xShape != null) {
            return xShape.center();
        }

        PermanentPortalShape zShape = PermanentPortalShape.create(destination, center, type, Direction.Axis.Z);
        if (zShape != null) {
            return zShape.center();
        }

        return Vec3.atBottomCenterOf(center);
    }

    @Nullable
    private static PermanentPortalShape createReturnPortal(ServerLevel destination, Vec3 safePos, PermanentPortalType type) {
        BlockPos preferred = BlockPos.containing(safePos);
        int minY = destination.getMinBuildHeight() + 2;
        int maxY = destination.getMaxBuildHeight() - 4;
        int startY = Mth.clamp(preferred.getY(), minY, maxY);

        for (int yOff = 0; yOff <= 6; yOff++) {
            for (int y : new int[]{startY + yOff, startY - yOff}) {
                if (y < minY || y > maxY) {
                    continue;
                }

                for (int radius = 0; radius <= 4; radius++) {
                    for (int xOff = -radius; xOff <= radius; xOff++) {
                        for (int zOff = -radius; zOff <= radius; zOff++) {
                            if (radius > 0 && Math.abs(xOff) != radius && Math.abs(zOff) != radius) {
                                continue;
                            }

                            BlockPos anchor = new BlockPos(preferred.getX() + xOff, y, preferred.getZ() + zOff);
                            PermanentPortalShape xShape = PermanentPortalShape.create(destination, anchor, type, Direction.Axis.X);
                            if (xShape != null) {
                                return xShape;
                            }
                            PermanentPortalShape zShape = PermanentPortalShape.create(destination, anchor, type, Direction.Axis.Z);
                            if (zShape != null) {
                                return zShape;
                            }
                        }
                    }
                }
            }
        }

        return null;
    }

    @Nullable
    private static int[] getDimensionYRange(ServerLevel destination, PermanentPortalType type) {
        ResourceKey<Level> dim = destination.dimension();
        if (dim == AntarchySettings.termiteDestinationDimension()) {
            return new int[]{100, 200};
        }
        if (type != PermanentPortalType.ELYTHIA && dim != ELYTHIA && dim == AntarchySettings.brownAntDestinationDimension()) {
            return new int[]{75, 120};
        }
        return null;
    }

    private static boolean isValidArrivalPosition(ServerLevel destination, Vec3 safePos) {
        BlockPos standPos = BlockPos.containing(safePos);
        if (!destination.getWorldBorder().isWithinBounds(standPos)) {
            return false;
        }
        if (destination.dimension() == PermanentPortalType.ELYTHIA.primaryDimension()) {
            BlockPos supportPos = standPos.below();
            if (!destination.hasChunkAt(standPos) || !destination.hasChunkAt(supportPos)) {
                return false;
            }
            BlockState support = destination.getBlockState(supportPos);
            if (!support.isFaceSturdy(destination, supportPos, Direction.UP)
                    || support.is(BlockTags.LEAVES)
                    || !support.getFluidState().isEmpty()) {
                return false;
            }
            int nearbySupports = 0;
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos neighbor = supportPos.relative(direction);
                if (!destination.hasChunkAt(neighbor)) {
                    continue;
                }
                for (int yOff = -2; yOff <= 2; yOff++) {
                    BlockPos nearby = neighbor.offset(0, yOff, 0);
                    BlockState nearbyState = destination.getBlockState(nearby);
                    if (nearbyState.isFaceSturdy(destination, nearby, Direction.UP)
                            && !nearbyState.is(BlockTags.LEAVES)
                            && nearbyState.getFluidState().isEmpty()) {
                        nearbySupports++;
                        break;
                    }
                }
            }
            return nearbySupports >= 2;
        }
        if (destination.dimension() == AntarchySettings.termiteDestinationDimension()
                || destination.dimension() == AntarchySettings.redAntDestinationDimension()) {
            if (!destination.hasChunkAt(standPos) || !destination.hasChunkAt(standPos.below())) {
                return false;
            }

            return !destination.getBlockState(standPos.below()).is(Blocks.BEDROCK);
        }
        return true;
    }

    private static boolean isSafeDismountAreaLoaded(ServerLevel destination, BlockPos center) {
        if (!destination.hasChunkAt(center) || !destination.hasChunkAt(center.above()) || !destination.hasChunkAt(center.below())) {
            return false;
        }

        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos offset = center.relative(direction);
            if (!destination.hasChunkAt(offset) || !destination.hasChunkAt(offset.above()) || !destination.hasChunkAt(offset.below())) {
                return false;
            }
        }

        return true;
    }

    @Nullable
    private static Entity moveEntity(Entity entity, Transition transition) {
        ServerLevel destination = transition.newLevel();
        Vec3 destinationPos = transition.pos();
        if (entity instanceof ServerPlayer player) {
            player.teleportTo(destination, destinationPos.x, destinationPos.y, destinationPos.z, transition.yRot(), transition.xRot());
            return player;
        }

        if (entity.level() == destination) {
            entity.teleportTo(destinationPos.x, destinationPos.y, destinationPos.z);
            return entity;
        }

        return moveEntityToDimension(entity, destination, destinationPos, transition.yRot(), transition.xRot());
    }

    @Nullable
    private static Entity moveEntityToDimension(Entity entity, ServerLevel destination, Vec3 pos, float yRot, float xRot) {
        entity.unRide();
        Entity moved = entity.getType().create(destination);
        if (moved == null) {
            return null;
        }

        moved.restoreFrom(entity);
        moved.moveTo(pos.x, pos.y, pos.z, yRot, xRot);
        moved.setDeltaMovement(Vec3.ZERO);
        entity.discard();
        destination.addDuringTeleport(moved);
        return moved;
    }
}
