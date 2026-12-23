package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.craisinlord.antarchy.content.worldgen.elythia.KingsCourtStructure;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class KingPlace {
    private static final String SAVE_KEY = "KingPlace";
    private static final TicketType<ChunkPos> TICKET = TicketType.create("antarchy_king_court", Comparator.comparingLong(ChunkPos::toLong), 100);
    private static final Set<KingPlace> COURTS = Collections.newSetFromMap(new WeakHashMap<>());
    private static final int TICKET_CHUNKS = 7;
    private static final int TICKET_EVERY = 40;
    private static final int PATROL_TICKET_CHUNKS = 5;
    private static final double PATROL_WATCHED = 300.0D;
    private static final double RAILING = 4.0D;
    private static final double STANDS = 64.0D;
    private static final double GUARDED = 68.0D;
    private static final double GUARDED_DOWN = 26.0D;
    private static final double GUARDED_UP = 48.0D;
    private static final double NEAR_FLAT = 110.0D;
    private static final double NEAR_UP = 70.0D;
    private static final double TREE_TALL = 400.0D;
    private static final double CARRY_REACH = 260.0D;
    private static final double CATCH_BELOW = 12.0D;
    private static final double CATCH_FLAT = 90.0D;
    private static final double STRAY = 10.0D;
    private static final double TREE_NEAR_FLAT = KingCourt.HALF + CATCH_FLAT + 3.0D * STRAY;
    private static final double STRAY_UP = 12.0D;
    private static final int STRAY_TICKS = 120;
    private static final double WANDERED = 22.0D;
    private static final double SET_DOWN_INSIDE = 12.0D;
    private static final double RIDE_SPEED = 24.0D / 20.0D;
    private static final int LONGEST_RIDE = 260;
    private static final int SHORTEST_RIDE = 50;
    private static final int SET_DOWN_TICKS = 20;
    private static final int RIVAL_SIDES = 8;
    private static final double RIVAL_APART = 21.0D;
    private static final double OVER = 6.0D;
    private static final double APART = 4.0D;

    private final KingFight fight;
    private final Map<UUID, Integer> astray = new HashMap<>();
    @Nullable
    private KingCourt court;
    @Nullable
    private CompoundTag saved;
    private int pieces = KingsCourtStructure.pieces();

    KingPlace(KingFight fight) {
        this.fight = fight;
    }

    public static boolean guards(Level level, BlockPos pos) {
        if (level.isClientSide || COURTS.isEmpty()) {
            return false;
        }
        for (KingPlace place : COURTS) {
            if (place.fight.level() == level && place.keeps(pos)) {
                return true;
            }
        }
        return false;
    }

    private boolean keeps(BlockPos pos) {
        if (!this.onTree() || this.pieces < KingsCourtStructure.pieces() || this.fight.boss().isRemoved() || !this.fight.boss().engaged()) {
            return false;
        }
        double up = pos.getY() - this.court.centre().y;
        return up > -GUARDED_DOWN && up < GUARDED_UP && this.court.out(Vec3.atCenterOf(pos)) < GUARDED;
    }

    public boolean active() {
        return this.court != null;
    }

    boolean onTree() {
        return this.court != null && !this.court.wild();
    }

    KingCourt courtOr(Vec3 centre) {
        return this.court == null ? new KingCourt(centre, true) : this.court;
    }

    Vec3 middle() {
        return this.court == null ? this.fight.boss().position() : this.court.centre();
    }

    boolean onCourt(Vec3 at) {
        return this.court != null && this.court.out(at) < KingCourt.HALF;
    }

    Vec3 ground(Vec3 at) {
        if (this.onTree() && this.court.out(at) < STANDS) {
            return new Vec3(at.x, this.court.centre().y, at.z);
        }
        return this.fight.boss().groundAt(at);
    }

    double up(LivingEntity foe) {
        return foe.onGround() ? 0.0D : foe.getY() - this.ground(foe.position()).y;
    }

    Vec3 inside(Vec3 at, double margin) {
        return this.ground(this.court == null ? at : this.court.inside(at, margin));
    }

    public boolean carries(Vec3 at) {
        return this.onTree() && this.court.out(at) < STANDS && Math.abs(at.y - this.court.centre().y) < 1.0D;
    }

    Vec3 faces() {
        return this.fight.rival() ? this.fight.aim() : this.middle();
    }

    List<Vec3> perches() {
        List<Vec3> perches = new ArrayList<>();
        if (this.court == null) {
            return perches;
        }
        if (this.fight.rival()) {
            Vec3 rival = this.fight.aim();
            for (int i = 0; i < RIVAL_SIDES; i++) {
                Vec3 perch = rival.add(KingFight.heading(Math.PI * 2.0D * i / RIVAL_SIDES).scale(RIVAL_APART));
                if (this.court.out(perch) < KingCourt.HALF) {
                    perches.add(this.fight.boss().footing(perch));
                }
            }
            if (!perches.isEmpty()) {
                return perches;
            }
        }
        for (Vec3 perch : this.court.perches()) {
            perches.add(this.court.wild() ? this.fight.boss().footing(perch) : perch);
        }
        return perches;
    }

    Vec3 perchBy(Vec3 at) {
        return this.perches().stream().min(Comparator.comparingDouble(perch -> KingFight.apart(perch, at))).orElse(this.fight.boss().position());
    }

    Vec3 nextPerch() {
        Vec3 here = this.fight.boss().position();
        List<Vec3> others = this.perches().stream().filter(perch -> KingFight.apart(perch, here) > 8.0D).toList();
        List<Vec3> near = others.stream().filter(perch -> KingFight.apart(perch, here) < 70.0D).toList();
        List<Vec3> from = near.isEmpty() ? others : near;
        return from.isEmpty() ? here : from.get(this.fight.random().nextInt(from.size()));
    }

    boolean spares(Entity entity) {
        return KingCloudEntity.carries(entity);
    }

    public boolean near(Entity entity) {
        if (this.court == null) {
            return false;
        }
        Vec3 middle = this.court.centre();
        double up = entity.getY() - middle.y;
        return KingFight.apart(entity.position(), middle) < (this.onTree() ? TREE_NEAR_FLAT : NEAR_FLAT) && up < NEAR_UP && up > (this.onTree() ? -TREE_TALL : -NEAR_UP) || KingCloudEntity.carries(entity);
    }

    @Nullable
    public Player someone() {
        KingEntity boss = this.fight.boss();
        return this.fight.level().players().stream().filter(player -> this.near(player) && boss.canTargetEntity(player))
                .min(Comparator.comparingDouble(player -> player.distanceToSqr(boss))).map(Player.class::cast).orElse(null);
    }

    boolean someoneArrived() {
        return this.court == null || this.court.wild() && !this.fight.foes().isEmpty()
                || this.fight.foes().stream().anyMatch(foe -> standsOn(this.court, foe));
    }

    private static boolean standsOn(KingCourt court, Entity entity) {
        double up = entity.getY() - court.centre().y;
        return court.out(entity.position()) < KingCourt.HALF + RAILING && up > -STRAY_UP && up < GUARDED_UP;
    }

    private KingCourt treeCourt() {
        return new KingCourt(this.fight.tree().place(Vec3.atLowerCornerOf(KingsCourtStructure.CENTRE)), false);
    }

    @Nullable
    public Player visitor() {
        if (!this.fight.tree().here()) {
            return null;
        }
        KingEntity boss = this.fight.boss();
        KingCourt floor = this.treeCourt();
        return this.fight.level().players().stream().filter(player -> boss.canTargetEntity(player) && standsOn(floor, player))
                .min(Comparator.comparingDouble(player -> player.distanceToSqr(boss))).map(Player.class::cast).orElse(null);
    }

    void keepPatrolling(long now) {
        if (now % TICKET_EVERY != 0L) {
            return;
        }
        Vec3 middle = this.treeCourt().centre();
        if (this.fight.level().players().stream().anyMatch(player -> !player.isSpectator() && KingFight.apart(player.position(), middle) < PATROL_WATCHED)) {
            ChunkPos chunk = this.fight.boss().chunkPosition();
            this.fight.level().getChunkSource().addRegionTicket(TICKET, chunk, PATROL_TICKET_CHUNKS, chunk);
        }
    }

    boolean leftBehind() {
        return this.court == null || this.court.wild() == this.fight.tree().here() || this.court.wild() && this.court.out(this.fight.aim()) > KingCourt.HALF + WANDERED;
    }

    void take(Vec3 target) {
        boolean tree = this.fight.tree().here();
        this.court = tree ? this.treeCourt() : new KingCourt(this.fight.boss().groundAt(target), true);
        this.astray.clear();
        this.keepLoaded();
        this.hold();
        if (tree && KingsCourtStructure.missing(this.fight.level(), this.fight.tree().bottom())) {
            this.pieces = 0;
        }
    }

    private void hold() {
        COURTS.removeIf(place -> place.fight.boss().isRemoved());
        COURTS.add(this);
    }

    private void keepLoaded() {
        ChunkPos chunk = new ChunkPos(BlockPos.containing(this.court.centre()));
        this.fight.level().getChunkSource().addRegionTicket(TICKET, chunk, TICKET_CHUNKS, chunk);
    }

    void tick(long now) {
        this.restore();
        if (this.court == null) {
            return;
        }
        if (now % TICKET_EVERY == 0L) {
            this.keepLoaded();
        }
        if (this.pieces < KingsCourtStructure.pieces()) {
            KingsCourtStructure.place(this.fight.level(), this.fight.tree().bottom(), this.pieces++);
        }
        if (this.onTree()) {
            this.mindPlayers();
        }
    }

    private List<Player> riders() {
        List<Player> riders = new ArrayList<>();
        for (Player player : this.fight.level().players()) {
            if (this.fight.boss().canTargetEntity(player) && KingFight.apart(player.position(), this.court.centre()) < CARRY_REACH && !KingCloudEntity.carries(player)
                    && !player.isFallFlying() && !player.getAbilities().flying) {
                riders.add(player);
            }
        }
        return riders;
    }

    void gather() {
        if (!this.onTree()) {
            return;
        }
        int index = 0;
        for (Player player : this.riders()) {
            if (this.court.out(player.position()) > KingCourt.HALF || Math.abs(player.getY() - this.court.centre().y) > OVER) {
                this.carry(player, index++);
            }
        }
    }

    private void carry(Player player, int index) {
        ServerLevel level = this.fight.level();
        Vec3 from = player.position().add(0.0D, -KingCloudEntity.TALL, 0.0D);
        double side = (index + 1) / 2 * (index % 2 == 0 ? APART : -APART);
        Vec3 spot = this.court.inside(player.position(), SET_DOWN_INSIDE);
        spot = this.ground(this.court.inside(KingFight.spot(spot, KingFight.flat(spot, this.court.centre()), 0.0D, side), SET_DOWN_INSIDE));
        Vec3 down = spot.add(0.0D, 0.1D - KingCloudEntity.TALL, 0.0D);
        List<Vec3> way = new KingRoute(level, KingRoute.RIDER).find(from, down.add(0.0D, OVER, 0.0D));
        double length = 0.0D;
        Vec3 last = from;
        for (Vec3 point : way) {
            length += point.distanceTo(last);
            last = point;
        }
        double ticks = Mth.clamp(length / RIDE_SPEED, SHORTEST_RIDE, LONGEST_RIDE);
        player.stopRiding();
        KingCloudEntity.carry(level, player, new Glide(this.fight.now(), from, Vec3.ZERO).along(way, 0.0D, ticks).to(ticks + SET_DOWN_TICKS, down).build());
        this.astray.remove(player.getUUID());
    }

    private void mindPlayers() {
        double height = this.court.centre().y;
        int index = 0;
        for (Player player : this.riders()) {
            Vec3 at = player.position();
            double off = this.court.out(at) - KingCourt.HALF;
            if (off < STRAY && Math.abs(at.y - height) < STRAY_UP) {
                this.astray.remove(player.getUUID());
                continue;
            }
            boolean falling = !player.onGround() && !player.isPassenger() && !player.isInWater() && !player.onClimbable();
            if (falling && at.y < height - CATCH_BELOW && off < CATCH_FLAT || this.near(player) && this.astray.merge(player.getUUID(), 1, Integer::sum) > STRAY_TICKS) {
                this.carry(player, index++);
            }
        }
    }

    void end() {
        COURTS.remove(this);
        this.court = null;
        this.saved = null;
        this.astray.clear();
    }

    private void restore() {
        if (this.saved == null) {
            return;
        }
        CompoundTag tag = this.saved;
        this.saved = null;
        if (tag.contains("X")) {
            this.court = new KingCourt(new Vec3(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z")), tag.getBoolean("Wild"));
            this.hold();
            if (this.onTree() && KingsCourtStructure.missing(this.fight.level(), this.fight.tree().bottom())) {
                this.pieces = 0;
            }
        }
    }

    public void save(CompoundTag tag) {
        if (this.saved != null) {
            tag.put(SAVE_KEY, this.saved);
            return;
        }
        if (this.court == null) {
            return;
        }
        CompoundTag place = new CompoundTag();
        place.putBoolean("Wild", this.court.wild());
        place.putDouble("X", this.court.centre().x);
        place.putDouble("Y", this.court.centre().y);
        place.putDouble("Z", this.court.centre().z);
        tag.put(SAVE_KEY, place);
    }

    public void load(CompoundTag tag) {
        this.saved = tag.contains(SAVE_KEY) && !tag.getCompound(SAVE_KEY).contains("Act") ? tag.getCompound(SAVE_KEY) : null;
    }
}
