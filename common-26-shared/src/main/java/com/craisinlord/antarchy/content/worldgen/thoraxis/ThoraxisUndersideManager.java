package com.craisinlord.antarchy.content.worldgen.thoraxis;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.advancement.AntarchyAdvancementTriggers;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.anthology.gravity.GravityTransition;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ThoraxisUndersideManager {
    public static final int GRAVITY_FLIP_Y = 0;
    public static final int MOUNTAIN_SURFACE_Y = -56;
    private static final Identifier THORAXIS_DIMENSION = Antarchy.id("thoraxis");
    private static final GravityTransition TRANSITION = new GravityTransition(12);
    private static final GravityTransition THROAT_TRANSITION = new GravityTransition(12);
    private static final int EFFECT_DURATION_TICKS = 50;
    private static final int EFFECT_REFRESH_THRESHOLD_TICKS = 10;
    private static final int DISCOVERY_INTERVAL_TICKS = 5;
    static final int SIMULATION_DISTANCE_MARGIN_CHUNKS = 1;
    private static final int MAX_FLIPS_PER_TICK = 8;
    private static final double SLOW_TICK_WARN_MS = 25.0D;
    private static final long DIAGNOSTIC_INTERVAL_TICKS = 100L;
    private static final int ENTER_UNDERSIDE_Y = GRAVITY_FLIP_Y - 4;
    private static final int EXIT_UNDERSIDE_Y = GRAVITY_FLIP_Y + 4;
    private static final int FLIP_COOLDOWN_TICKS = 40;
    private static final int CROSSING_TIMEOUT_TICKS = 100;
    private static final int SETTLE_TIMEOUT_TICKS = 70;
    private static final double MIN_CROSSING_SPEED = 0.48D;
    private static final double MIN_ENTRY_CROSSING_SPEED = 0.02D;
    private static final int RECENT_UNDERSIDE_WINDOW_TICKS = 40;
    private static final int UNDERSIDE_ENTRY_BORDER_Y = GRAVITY_FLIP_Y - 7;
    private static final int FRESH_ENTRY_DELAY_TICKS = 20;
    private static final int ENTRY_SLOW_FALL_DURATION_TICKS = 300;
    private static final double CEILING_SPAWN_GAP = 1.75D;
    private static final double SHORT_CEILING_SPAWN_GAP = 1.25D;
    private static final Map<ServerLevel, TrackingState> STATES = new WeakHashMap<>();

    private ThoraxisUndersideManager() {
    }

    public static void tick(ServerLevel level) {
        if (!isThoraxis(level)) {
            return;
        }

        if (level.players().isEmpty()) {
            QueenCageBarrier.tick(level);
            TrackingState existing = STATES.remove(level);
            if (existing != null) {
                existing.clear();
            }
            return;
        }

        UltimateDungeonZones.tick(level);
        QueenCageBarrier.tick(level);
        TrackingState tracking = STATES.computeIfAbsent(level, ignored -> new TrackingState());

        long startNanos = System.nanoTime();
        long now = level.getGameTime();
        tickPlayerTransitions(level, tracking, now);
        int discoveredLiving = 0;
        int discoveredItems = 0;
        if (now % DISCOVERY_INTERVAL_TICKS == 0L) {
            DiscoveryStats stats = tracking.discover(level);
            discoveredLiving = stats.livingEntities();
            discoveredItems = stats.itemEntities();
        }

        int flipsRemaining = MAX_FLIPS_PER_TICK;
        int refreshedLiving = 0;
        int flippedItems = 0;
        int restoredItems = 0;
        Set<Entity> evicted = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Entity entity : tracking.entities) {
            if (!entity.isAlive() || entity.isSpectator()) {
                continue;
            }

            if (entity instanceof LivingEntity living) {
                if (living instanceof Player) {
                    continue;
                }
                if (QueenCageLayout.isInCage(living)) {
                    if (living.hasEffect(AntarchyObjects.INVERTED_EFFECT.get())) {
                        refreshInvertedEffect(living);
                    }
                    QueenCagePlates.passThrough(living);
                    continue;
                }
                boolean hasEffect = living.hasEffect(AntarchyObjects.INVERTED_EFFECT.get());
                int threshold = hasEffect ? EXIT_UNDERSIDE_Y : ENTER_UNDERSIDE_Y;
                if (hasEffect && inDungeon(living)) {
                    living.removeEffect(AntarchyObjects.INVERTED_EFFECT.get());
                    evicted.add(entity);
                } else if (living.getY() < threshold && !inDungeon(living)) {
                    refreshInvertedEffect(living);
                    refreshedLiving++;
                } else if (!hasEffect) {
                    evicted.add(entity);
                }
                continue;
            }

            if (!(entity instanceof ItemEntity)) {
                continue;
            }

            if (QueenCageLayout.isInCage(entity)) {
                if (QueenCagePlates.settleItem((ItemEntity) entity)) {
                    tracking.forcedItems.add(entity);
                } else {
                    tracking.forcedItems.remove(entity);
                }
                continue;
            }
            UUID uuid = entity.getUUID();
            boolean tracked = tracking.forcedItems.contains(entity);
            boolean shouldInvert = (tracked ? entity.getY() < EXIT_UNDERSIDE_Y : entity.getY() < ENTER_UNDERSIDE_Y)
                    && !inDungeon(entity);

            if (shouldInvert) {
                boolean needsFlip = GravityApi.getGravityDirection(entity) != GravityDirection.UP
                        || !GravityApi.isGravityForced(entity);
                tracking.forcedItems.add(entity);
                if (needsFlip && (flipsRemaining <= 0 || !flipReady(tracking, uuid, now))) {
                    continue;
                }
                if (needsFlip) {
                    flipsRemaining--;
                    tracking.lastFlipTick.put(uuid, now);
                    GravityApi.setForcedGravityDirection(entity, GravityDirection.UP, TRANSITION);
                    flippedItems++;
                }
                continue;
            }

            if (tracked) {
                boolean isForcedUp = GravityApi.getGravityDirection(entity) == GravityDirection.UP
                        && GravityApi.isGravityForced(entity);
                if (isForcedUp && !flipReady(tracking, uuid, now)) {
                    continue;
                }
                tracking.forcedItems.remove(entity);
                if (isForcedUp) {
                    tracking.lastFlipTick.put(uuid, now);
                    GravityApi.setGravityDirection(entity, GravityDirection.DOWN, false, TRANSITION);
                    restoredItems++;
                }
                evicted.add(entity);
            }
        }

        tracking.entities.removeAll(evicted);
        tracking.forcedItems.removeAll(evicted);
        tracking.entities.removeIf(entity -> !entity.isAlive() || entity.isRemoved());
        tracking.forcedItems.removeIf(entity -> !entity.isAlive() || entity.isRemoved());
        tracking.lastFlipTick.entrySet().removeIf(entry -> now - entry.getValue() > FLIP_COOLDOWN_TICKS * 4L);
        tracking.lastUndersideExitTick.entrySet().removeIf(entry -> now - entry.getValue() > RECENT_UNDERSIDE_WINDOW_TICKS * 4L);

        double elapsedMs = (System.nanoTime() - startNanos) / 1_000_000.0D;
        if (elapsedMs >= SLOW_TICK_WARN_MS && now - tracking.lastDiagnosticTick >= DIAGNOSTIC_INTERVAL_TICKS) {
            tracking.lastDiagnosticTick = now;
            Antarchy.LOGGER.warn(
                    "[antarchy-thoraxis] slow underside tick dim={} gameTime={} elapsedMs={} trackedEntities={} forcedItems={} discoveredLiving={} discoveredItems={} refreshedLiving={} flippedItems={} restoredItems={} players={}",
                    level.dimension().identifier(), now, elapsedMs, tracking.entities.size(), tracking.forcedItems.size(),
                    discoveredLiving, discoveredItems, refreshedLiving, flippedItems, restoredItems, level.players().size()
            );
        }
    }

    private static final class TrackingState {
        private final Set<Entity> entities = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Set<Entity> forcedItems = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Map<UUID, Long> lastFlipTick = new HashMap<>();
        private final Map<UUID, PlayerCrossing> playerCrossings = new HashMap<>();
        private final Map<UUID, Long> lastUndersideExitTick = new HashMap<>();
        private long lastDiagnosticTick = Long.MIN_VALUE / 2L;

        private DiscoveryStats discover(ServerLevel level) {
            int radius = (level.getServer().getPlayerList().getSimulationDistance() + SIMULATION_DISTANCE_MARGIN_CHUNKS) * 16;
            int discoveredLiving = 0;
            int discoveredItems = 0;
            for (ServerPlayer player : level.players()) {
                AABB area = new AABB(
                        player.getX() - radius, level.getMinY(), player.getZ() - radius,
                        player.getX() + radius, EXIT_UNDERSIDE_Y, player.getZ() + radius
                );
                entities.add(player);
                List<LivingEntity> livingEntities = level.getEntitiesOfClass(LivingEntity.class, area,
                        entity -> !entity.isSpectator() && entity.getY() < EXIT_UNDERSIDE_Y);
                List<ItemEntity> itemEntities = level.getEntitiesOfClass(ItemEntity.class, area,
                        entity -> !entity.isSpectator() && entity.getY() < EXIT_UNDERSIDE_Y);
                discoveredLiving += livingEntities.size();
                discoveredItems += itemEntities.size();
                entities.addAll(livingEntities);
                entities.addAll(itemEntities);
            }
            return new DiscoveryStats(discoveredLiving, discoveredItems);
        }

        private void clear() {
            entities.clear();
            forcedItems.clear();
            lastFlipTick.clear();
            playerCrossings.clear();
            lastUndersideExitTick.clear();
        }
    }

    private static void tickPlayerTransitions(ServerLevel level, TrackingState tracking, long now) {
        tracking.playerCrossings.keySet().removeIf(uuid -> level.getPlayerByUUID(uuid) == null);
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && QueenCageLayout.isInCage(player)) {
                tracking.playerCrossings.remove(player.getUUID());
                if (GravityApi.isGravityInverted(player) && !player.isPassenger()) {
                    refreshInvertedEffect(player);
                }
                QueenCagePlates.passThrough(player);
                continue;
            }
            PlayerCrossing crossing = tracking.playerCrossings.get(player.getUUID());
            if (crossing != null) {
                tickPlayerCrossing(player, crossing, tracking, now);
                continue;
            }

            if (player.isSpectator() || !level.hasChunkAt(player.blockPosition()) || inDungeon(player)) {
                continue;
            }

            if (isCrossingGravityBoundary(player)) {
                boolean toUnderside = GravityApi.getGravityDirection(player) == GravityDirection.DOWN;
                if (!toUnderside) {
                    refreshInvertedEffect(player);
                } else {
                    player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, ENTRY_SLOW_FALL_DURATION_TICKS, 0, false, true, true));
                }
                tracking.playerCrossings.put(player.getUUID(), new PlayerCrossing(toUnderside));
                continue;
            }

            if (GravityApi.getGravityDirection(player) == GravityDirection.DOWN
                    && player.getY() < UNDERSIDE_ENTRY_BORDER_Y
                    && flipReady(tracking, player.getUUID(), now)) {
                GravityApi.setAirborneGravityDirection(player, GravityDirection.UP, true, THROAT_TRANSITION);
                player.resetFallDistance();
                tracking.lastFlipTick.put(player.getUUID(), now);
                refreshInvertedEffect(player);
                continue;
            }

            if (GravityApi.isGravityInverted(player) && player.getY() < EXIT_UNDERSIDE_Y) {
                refreshInvertedEffect(player);
            }
        }
    }

    private static void tickPlayerCrossing(ServerPlayer player, PlayerCrossing crossing, TrackingState tracking, long now) {
        crossing.ticks++;
        Vec3 velocity = GravityApi.getWorldVelocity(player);
        if (!crossing.flipped) {
            if (!crossing.toUnderside) {
                refreshInvertedEffect(player);
            }
            if (crossing.ticks > CROSSING_TIMEOUT_TICKS) {
                tracking.playerCrossings.remove(player.getUUID());
                return;
            }

            AABB bounds = player.getBoundingBox();
            boolean clear;
            if (crossing.toUnderside) {
                if (bounds.maxY >= UNDERSIDE_ENTRY_BORDER_Y) {
                    return;
                }
                Long lastExit = tracking.lastUndersideExitTick.get(player.getUUID());
                boolean recentlyUnderside = lastExit != null && now - lastExit < RECENT_UNDERSIDE_WINDOW_TICKS;
                clear = recentlyUnderside || crossing.ticks >= FRESH_ENTRY_DELAY_TICKS;
            } else {
                clear = bounds.minY > EXIT_UNDERSIDE_Y;
            }
            if (!clear) {
                return;
            }
            if (!flipReady(tracking, player.getUUID(), now)) {
                return;
            }

            GravityDirection destination = crossing.toUnderside
                    ? GravityDirection.UP
                    : GravityDirection.DOWN;
            GravityApi.setAirborneGravityDirection(player, destination, crossing.toUnderside, THROAT_TRANSITION);
            double assistedVerticalVelocity = crossing.toUnderside
                    ? Math.min(velocity.y, -0.7D)
                    : Math.max(velocity.y, 0.7D);
            GravityApi.setWorldVelocity(player,
                    new Vec3(velocity.x, assistedVerticalVelocity, velocity.z));
            player.resetFallDistance();
            crossing.flipped = true;
            crossing.ticks = 0;
            tracking.lastFlipTick.put(player.getUUID(), now);
            if (crossing.toUnderside) {
                refreshInvertedEffect(player);
                AntarchyAdvancementTriggers.crossedGravityThroat(player, "down");
            } else {
                player.removeEffect(AntarchyObjects.INVERTED_EFFECT.get());
                tracking.lastUndersideExitTick.put(player.getUUID(), now);
            }
            return;
        }

        if (crossing.toUnderside) {
            refreshInvertedEffect(player);
        }
        if (player.onGround() || crossing.ticks >= SETTLE_TIMEOUT_TICKS) {
            tracking.playerCrossings.remove(player.getUUID());
        }
    }

    private static boolean isCrossingGravityBoundary(ServerPlayer player) {
        Vec3 velocity = GravityApi.getWorldVelocity(player);
        AABB swept = player.getBoundingBox().expandTowards(velocity.scale(-1.0D)).inflate(0.08D);
        GravityDirection direction = GravityApi.getGravityDirection(player);
        return direction == GravityDirection.DOWN
                ? swept.minY < UNDERSIDE_ENTRY_BORDER_Y && swept.maxY >= UNDERSIDE_ENTRY_BORDER_Y && velocity.y <= -MIN_ENTRY_CROSSING_SPEED
                : swept.minY <= GRAVITY_FLIP_Y && swept.maxY > GRAVITY_FLIP_Y && velocity.y >= MIN_CROSSING_SPEED;
    }

    private static final class PlayerCrossing {
        private final boolean toUnderside;
        private int ticks;
        private boolean flipped;

        private PlayerCrossing(boolean toUnderside) {
            this.toUnderside = toUnderside;
        }
    }

    private static boolean flipReady(TrackingState tracking, UUID uuid, long now) {
        Long last = tracking.lastFlipTick.get(uuid);
        return last == null || now - last >= FLIP_COOLDOWN_TICKS;
    }

    private record DiscoveryStats(int livingEntities, int itemEntities) {
    }

    public static void applyUndersideInversion(LivingEntity living) {
        refreshInvertedEffect(living);
    }

    private static void refreshInvertedEffect(LivingEntity living) {
        MobEffectInstance current = living.getEffect(AntarchyObjects.INVERTED_EFFECT.get());
        if (current == null || !current.isInfiniteDuration() && current.getDuration() <= EFFECT_REFRESH_THRESHOLD_TICKS) {
            living.addEffect(new MobEffectInstance(AntarchyObjects.INVERTED_EFFECT.get(), EFFECT_DURATION_TICKS, 0, true, false, false));
        }
    }

    public static boolean isUndersideCeilingSpawn(EntityType<?> type, ServerLevelAccessor level, BlockPos pos) {
        return type.builtInRegistryHolder().is(AntarchyTags.Entities.UNDERSIDE_CEILING_SPAWNERS) && isUndersideCeilingSpot(level, pos, type);
    }

    public static boolean isUndersideCeilingSpot(ServerLevelAccessor level, BlockPos pos, EntityType<?> type) {
        if (!isThoraxis(level.getLevel()) || pos.getY() >= GRAVITY_FLIP_Y) {
            return false;
        }

        BlockState bodyState = level.getBlockState(pos);
        BlockPos belowPos = pos.below();
        BlockState belowState = level.getBlockState(belowPos);
        if (!NaturalSpawner.isValidEmptySpawnBlock(level, pos, bodyState, bodyState.getFluidState(), type)
                || !NaturalSpawner.isValidEmptySpawnBlock(level, belowPos, belowState, belowState.getFluidState(), type)
                || belowState.isFaceSturdy(level, belowPos, Direction.UP)) {
            return false;
        }

        BlockPos ceilingPos = pos.above();
        BlockState ceilingState = level.getBlockState(ceilingPos);
        return ceilingState.isFaceSturdy(level, ceilingPos, Direction.DOWN)
                && ceilingState.isValidSpawn(level, ceilingPos, type);
    }

    public static double ceilingSpawnFeetY(EntityType<?> type, BlockPos pos, double height) {
        double gap = type.builtInRegistryHolder().is(AntarchyTags.Entities.UNDERSIDE_CEILING_SHORT_GAP) ? SHORT_CEILING_SPAWN_GAP : CEILING_SPAWN_GAP;
        return pos.getY() + 1.0D - gap - height;
    }

    public static AABB ceilingSpawnBounds(EntityType<?> type, BlockPos pos) {
        double feetY = ceilingSpawnFeetY(type, pos, type.getHeight());
        return type.getSpawnAABB(pos.getX() + 0.5D, feetY, pos.getZ() + 0.5D).setMaxY(pos.getY() + 1.0D);
    }

    public static boolean isThoraxis(Level level) {
        return level.dimension().identifier().equals(THORAXIS_DIMENSION);
    }

    public static boolean isInUnderside(Entity entity) {
        return isThoraxis(entity.level()) && entity.getY() < GRAVITY_FLIP_Y && !inDungeon(entity);
    }

    private static boolean inDungeon(Entity entity) {
        return UltimateDungeonZones.contains(entity.level(), entity.getX(), entity.getY(), entity.getZ());
    }

    public static boolean isAboveUndersideExit(Entity entity) {
        return isThoraxis(entity.level()) && entity.getY() >= EXIT_UNDERSIDE_Y;
    }

    public static boolean shouldInvertInUnderside(Entity entity) {
        return GravityApi.isGravityInverted(entity)
                && isInUnderside(entity);
    }
}
