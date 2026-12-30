package com.craisinlord.antarchy.content.portal;

import com.craisinlord.antarchy.content.entity.ant.AntArrivalScheduler;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

public final class PortalArrivals {
    private static final int SCAN_CHUNKS = PermanentPortalTeleporter.EXISTING_PORTAL_SEARCH_RADIUS >> 4;
    private static final int SCAN_WIDTH = SCAN_CHUNKS * 2 + 1;
    private static final int SCANS_PER_TICK = 20;
    private static final int SEARCH_CHUNKS = (PermanentPortalTeleporter.SEARCH_RADIUS >> 4) + 1;
    private static final int FORGET_TICKS = 40;
    private static final int GIVE_UP_TICKS = 1200;
    private static final double SAME_PORTAL_RANGE = 16.0D;
    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private PortalArrivals() {
    }

    public record Prepared(BlockPos target, @Nullable BlockPos searchCenter) {
    }

    public static boolean isReady(ServerLevel source, Entity entity, PermanentPortalType type) {
        int now = source.getServer().getTickCount();
        PENDING.values().removeIf(pending -> now - pending.lastTick > FORGET_TICKS);
        Pending pending = PENDING.get(entity.getUUID());
        if (pending == null || !pending.fits(source, entity, type)) {
            ServerLevel destination = PermanentPortalTeleporter.resolveDestination(source, type);
            if (destination == null) {
                return true;
            }
            pending = new Pending(source, destination, type, entity.blockPosition(),
                    PermanentPortalTeleporter.scaledTarget(source, destination, entity.blockPosition()), now);
            PENDING.put(entity.getUUID(), pending);
        }
        if (pending.lastTick != now || pending.startTick == now) {
            pending.lastTick = now;
            pending.advance();
        }
        return pending.ready || now - pending.startTick >= GIVE_UP_TICKS;
    }

    @Nullable
    static Prepared take(ServerLevel source, Entity entity, PermanentPortalType type) {
        Pending pending = PENDING.remove(entity.getUUID());
        if (pending == null || !pending.fits(source, entity, type)) {
            return null;
        }
        return new Prepared(pending.target, pending.searchCenter);
    }

    public static void clear() {
        PENDING.clear();
    }

    private static final class Pending {
        private final ServerLevel source;
        private final ServerLevel destination;
        private final PermanentPortalType type;
        private final BlockPos entered;
        private final BlockPos target;
        private final int startTick;
        private int lastTick;
        private int scanned;
        private boolean portalsChecked;
        @Nullable
        private BlockPos nearestPortal;
        @Nullable
        private CompletableFuture<BlockPos> search;
        @Nullable
        private BlockPos searchCenter;
        private boolean ready;

        private Pending(ServerLevel source, ServerLevel destination, PermanentPortalType type, BlockPos entered, BlockPos target, int now) {
            this.source = source;
            this.destination = destination;
            this.type = type;
            this.entered = entered;
            this.target = target;
            this.startTick = now;
            this.lastTick = now;
        }

        private boolean fits(ServerLevel source, Entity entity, PermanentPortalType type) {
            return this.source == source && this.type == type && this.entered.closerThan(entity.blockPosition(), SAME_PORTAL_RANGE);
        }

        private void advance() {
            if (this.scanned < SCAN_WIDTH * SCAN_WIDTH) {
                this.scanForPortals();
                return;
            }
            if (!this.portalsChecked && !this.checkPortals()) {
                return;
            }
            if (this.nearestPortal != null) {
                this.ready = AntArrivalScheduler.loadArea(this.destination, this.nearestPortal, 1);
                return;
            }
            if (this.search == null) {
                this.search = PermanentPortalTeleporter.searchCenterAsync(this.destination, this.target);
            }
            if (!this.search.isDone()) {
                return;
            }
            if (this.searchCenter == null) {
                this.searchCenter = this.search.isCompletedExceptionally() ? this.target : this.search.join();
            }
            this.ready = AntArrivalScheduler.loadArea(this.destination, this.searchCenter, SEARCH_CHUNKS);
        }

        // reading them all in one tick lags
        private void scanForPortals() {
            int end = Math.min(this.scanned + SCANS_PER_TICK, SCAN_WIDTH * SCAN_WIDTH);
            for (; this.scanned < end; this.scanned++) {
                int x = (this.scanned % SCAN_WIDTH - SCAN_CHUNKS) * 16;
                int z = (this.scanned / SCAN_WIDTH - SCAN_CHUNKS) * 16;
                this.destination.getPoiManager().ensureLoadedAndValid(this.destination, this.target.offset(x, 0, z), 0);
            }
        }

        private boolean checkPortals() {
            List<BlockPos> candidates = PermanentPortalTeleporter.portalCandidates(this.destination, this.target, this.type);
            if (!candidates.isEmpty()) {
                BlockPos nearest = candidates.get(0);
                if (!AntArrivalScheduler.loadArea(this.destination, nearest, 1)) {
                    return false;
                }
                PermanentPortalShape shape = PermanentPortalTeleporter.findExistingPortal(this.destination, this.target, this.type);
                if (shape != null) {
                    this.nearestPortal = BlockPos.containing(shape.center());
                }
            }
            this.portalsChecked = true;
            return true;
        }
    }
}
