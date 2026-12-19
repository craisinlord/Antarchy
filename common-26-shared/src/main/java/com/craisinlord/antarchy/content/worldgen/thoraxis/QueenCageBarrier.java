package com.craisinlord.antarchy.content.worldgen.thoraxis;

import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.QueenCagesPayload;
import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.anthology.gravity.GravityApi;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

public final class QueenCageBarrier {
    private static final int SYNC_INTERVAL_TICKS = 20;
    private static final double SYNC_RANGE = 288.0D;
    private static final double ACTIVE_RANGE = 128.0D;
    private static final int GUEST_INTERVAL_TICKS = 4;
    private static final double GUEST_MARGIN = 12.0D;
    private static final int SCAN_CHUNKS = 12;
    private static final int SCAN_STEP = 4;

    private QueenCageBarrier() {
    }

    public static void tick(ServerLevel level) {
        QueenCages cages = QueenCages.get(level);
        Map<ServerPlayer, List<Integer>> sent = cages.sent();
        sent.keySet().removeIf(player -> player.isRemoved() || player.level() != level);
        if (level.players().isEmpty()) {
            sent.clear();
            cages.guests().clear();
            if (!cages.plateManagers().isEmpty()) {
                QueenCagePlates.tick(level, Set.of());
            }
            return;
        }
        Set<QueenCageLayout> active = new LinkedHashSet<>();
        boolean sync = level.getGameTime() % SYNC_INTERVAL_TICKS == 0L;
        Structure structure = null;
        if (sync) {
            structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(QueenCageStructure.KEY).map(holder -> holder.value()).orElse(null);
        }
        Map<Long, Integer> stages = new HashMap<>();
        for (ServerPlayer player : level.players()) {
            if (sync) {
                discover(level, player, structure);
            }
            List<QueenCageLayout> near = near(level, player.getX(), player.getZ(), sync ? SYNC_RANGE : ACTIVE_RANGE);
            for (QueenCageLayout cage : near) {
                if (horizontal(cage, player.getX(), player.getZ()) <= ACTIVE_RANGE) {
                    active.add(cage);
                }
            }
            if (sync) {
                List<Integer> flat = new ArrayList<>(near.size() * 3);
                for (QueenCageLayout cage : near) {
                    int fighting = stages.computeIfAbsent(cage.id(), ignored -> fighting(level, cage));
                    if (fighting == 0 && cages.isOpened(cage.id())) {
                        continue;
                    }
                    flat.add(cage.centerX());
                    flat.add(cage.centerZ());
                    flat.add(fighting);
                }
                if (!flat.equals(sent.get(player))) {
                    sent.put(player, flat);
                    AntarchyNetwork.sendToPlayer(player, new QueenCagesPayload(flat));
                }
            }
        }
        QueenCagePlates.tick(level, active);
        cages.guests().keySet().removeIf(id -> !cages.isActive(id) || active.stream().noneMatch(cage -> cage.id() == id));
        for (QueenCageLayout cage : active) {
            if (sync) {
                cages.setFighting(cage.id(), stages.computeIfAbsent(cage.id(), ignored -> fighting(level, cage)) > 0);
                QueenCageSeal.update(level, cage, !cages.isActive(cage.id()));
            }
            if (cages.isActive(cage.id())) {
                hold(level, cage);
            }
        }
    }

    public static List<QueenCageLayout> near(ServerLevel level, double x, double z, double range) {
        List<QueenCageLayout> cages = new ArrayList<>();
        for (QueenCageLayout cage : QueenCages.get(level).known()) {
            if (horizontal(cage, x, z) <= range && cages.size() < 32) {
                cages.add(cage);
            }
        }
        return cages;
    }

    private static void discover(ServerLevel level, ServerPlayer player, @Nullable Structure structure) {
        if (structure == null) {
            return;
        }
        ChunkPos origin = player.chunkPosition();
        LongSet seen = new LongOpenHashSet();
        for (int dx = -SCAN_CHUNKS; dx <= SCAN_CHUNKS; dx += SCAN_STEP) {
            for (int dz = -SCAN_CHUNKS; dz <= SCAN_CHUNKS; dz += SCAN_STEP) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(origin.x() + dx, origin.z() + dz);
                if (chunk == null) {
                    continue;
                }
                for (long reference : chunk.getReferencesForStructure(structure)) {
                    if (!seen.add(reference)) {
                        continue;
                    }
                    ChunkPos startPos = new ChunkPos((int) reference, (int) (reference >>> 32));
                    LevelChunk startChunk = level.getChunkSource().getChunkNow(startPos.x(), startPos.z());
                    StructureStart start = startChunk == null ? null : startChunk.getStartForStructure(structure);
                    QueenCageLayout cage = start == null ? null : QueenCageStructure.cageOf(start);
                    if (cage != null) {
                        QueenCages.get(level).remember(cage);
                    }
                }
            }
        }
    }

    private static double horizontal(QueenCageLayout cage, double x, double z) {
        return Math.max(Math.abs(x - cage.centerX()), Math.abs(z - cage.centerZ()));
    }

    private static int fighting(ServerLevel level, QueenCageLayout cage) {
        int stage = 0;
        for (QueenEntity queen : level.getEntitiesOfClass(QueenEntity.class, reach(cage), queen -> queen.isAlive() && queen.engaged())) {
            stage = Math.max(stage, queen.stage());
        }
        return stage;
    }

    private static AABB reach(QueenCageLayout cage) {
        double reach = QueenCageLayout.CAGE_HALF + QueenCageLayout.BAND + 1.0D;
        double height = QueenCageLayout.CAGE_HEIGHT + QueenCageLayout.BAND + 1.0D;
        return new AABB(cage.centerX() - reach, -height, cage.centerZ() - reach,
                cage.centerX() + reach, height, cage.centerZ() + reach);
    }

    private static void hold(ServerLevel level, QueenCageLayout cage) {
        Map<Long, List<LivingEntity>> watched = QueenCages.get(level).guests();
        List<LivingEntity> guests = watched.get(cage.id());
        if (guests == null || Math.floorMod(level.getGameTime() + cage.id(), GUEST_INTERVAL_TICKS) == 0) {
            guests = level.getEntitiesOfClass(LivingEntity.class, reach(cage).inflate(GUEST_MARGIN), entity -> !(entity instanceof Player));
            watched.put(cage.id(), guests);
        }
        for (LivingEntity living : guests) {
            boolean inside = cage.inCage(living.getX(), living.getY(), living.getZ());
            if (!living.isAlive() || !inside && !cage.inBand(living.getX(), living.getY(), living.getZ())) {
                continue;
            }
            if (QueenCageGuests.unwelcome(living)) {
                QueenCageGuests.turnAway(level, cage, (Mob) living);
            } else if (!inside) {
                GravityApi.setWorldVelocity(living, QueenCageLayout.pulled(GravityApi.getWorldVelocity(living),
                        cage.inward(living.getX(), living.getZ()), living.onGround()));
            }
        }
        for (Projectile shot : level.getEntitiesOfClass(Projectile.class, reach(cage), shot -> shot.isAlive()
                && cage.inBand(shot.getX(), shot.getY(), shot.getZ()) && !cage.inCage(shot.getX(), shot.getY(), shot.getZ())
                && shot.getOwner() instanceof QueenEntity)) {
            level.sendParticles(ParticleTypes.END_ROD, shot.getX(), shot.getY(), shot.getZ(), 8, 0.2D, 0.2D, 0.2D, 0.04D);
            level.playSound(null, shot.getX(), shot.getY(), shot.getZ(), BlockSounds.vanilla("block.amethyst_block.hit"), SoundSource.HOSTILE, 1.0F, 0.6F);
            shot.discard();
        }
    }
}
