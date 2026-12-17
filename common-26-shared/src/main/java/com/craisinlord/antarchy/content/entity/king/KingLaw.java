package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.craisinlord.antarchy.content.util.BlockSounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class KingLaw {
    private static final float STING = 4.0F;
    private static final float JUDGMENT_SHARE = 0.5F;
    private static final int JUDGMENT_CRACKLE_TICKS = 10;
    private static final int CRACKLE_STEP_TICKS = 3;
    private static final int THROWN_GRACE_TICKS = 20;
    private static final double KNEEL_AFTER = 1.5D;
    private static final double SPARK_STEP = 2.5D;
    private static final double POST_SPACING_LINE = 3.0D;
    private static final String CRACKED_KEY = "KingCracked";
    private static final double POST_HIT = 1.0D;
    private static final double POST_TALL = 3.5D;
    private static final double POST_CLEAR = 0.5D;

    private final KingFight fight;
    private final Set<UUID> cracked = new HashSet<>();
    private final Map<UUID, Long> thrown = new HashMap<>();
    private final List<KingSpikeEntity> posts = new ArrayList<>();
    private final Map<UUID, KingPropEntity> crowns = new HashMap<>();
    private final Set<UUID> bound = new LinkedHashSet<>();
    private final Set<UUID> broke = new HashSet<>();
    private final List<Pending> judgments = new ArrayList<>();
    @Nullable
    private KingDecree decree;
    private long deadline;
    private long bell;
    private long lastBell;
    private long nextAllowed;
    private boolean kneelJudged;
    private boolean tested;
    private Vec3 center = Vec3.ZERO;
    private Vec3 across = Vec3.ZERO;
    private double lineAt;
    @Nullable
    private UUID firstToObey;
    private final Map<UUID, Long> farSince = new HashMap<>();

    KingLaw(KingFight fight) {
        this.fight = fight;
    }

    private KingEntity boss() {
        return this.fight.boss();
    }

    @Nullable
    public KingDecree active() {
        return this.decree;
    }

    @Nullable
    Player single(List<Player> players) {
        if (this.active() == null || this.bound.size() != 1) {
            return null;
        }
        UUID id = this.bound.iterator().next();
        for (Player player : players) {
            if (player.getUUID().equals(id)) {
                return player;
            }
        }
        return null;
    }

    long deadline() {
        return this.deadline;
    }

    boolean ready(long now) {
        return this.decree == null && now >= this.nextAllowed;
    }

    void delay(long until) {
        this.nextAllowed = Math.max(this.nextAllowed, until);
    }

    public boolean cracked(Player player) {
        return this.cracked.contains(player.getUUID());
    }

    @Nullable
    Player straggler(long now) {
        Player furthest = null;
        for (Player player : this.fight.players()) {
            double distance = player.distanceTo(this.boss());
            if (distance > 24.0D) {
                this.farSince.putIfAbsent(player.getUUID(), now);
            } else {
                this.farSince.remove(player.getUUID());
            }
            Long since = this.farSince.get(player.getUUID());
            if (since != null && now - since >= 60 && distance <= KingDecree.APPROACH_REACH
                    && (furthest == null || distance > furthest.distanceTo(this.boss()))) {
                furthest = player;
            }
        }
        return furthest;
    }

    boolean fits(KingDecree decree) {
        List<Player> players = this.fight.players();
        if (players.isEmpty()) {
            return false;
        }
        return switch (decree) {
            case KNEEL, APPROACH -> true;
            case COME_NO_CLOSER -> players.stream().anyMatch(player -> player.distanceTo(this.boss()) < KingDecree.NO_CLOSER_RADIUS + 4.0D);
            case HOLD_YOUR_GROUND -> this.groundedPlayer(players) != null;
            case THE_LINE -> this.boss().stage() >= 2;
        };
    }

    boolean tested() {
        return this.tested;
    }

    void test() {
        this.tested = true;
    }

    @Nullable
    KingSpikeEntity postBetween(Vec3 from, Vec3 to) {
        KingSpikeEntity hit = null;
        double nearest = Double.MAX_VALUE;
        Vec3 run = new Vec3(to.x - from.x, 0.0D, to.z - from.z);
        double length = run.horizontalDistance();
        if (length < 1.0D) {
            return null;
        }
        Vec3 along = run.scale(1.0D / length);
        for (KingSpikeEntity post : this.posts) {
            if (post.isRemoved()) {
                continue;
            }
            Vec3 offset = new Vec3(post.getX() - from.x, 0.0D, post.getZ() - from.z);
            double ahead = offset.dot(along);
            if (ahead <= 0.0D || ahead >= length - POST_CLEAR) {
                continue;
            }
            double aside = offset.subtract(along.scale(ahead)).horizontalDistance();
            double height = Mth.lerp(ahead / length, from.y, to.y) - post.getY();
            if (aside <= POST_HIT && height >= -1.0D && height <= POST_TALL && ahead < nearest) {
                nearest = ahead;
                hit = post;
            }
        }
        return hit;
    }

    @Nullable
    KingSpikeEntity postNear(Vec3 at, double radius) {
        for (KingSpikeEntity post : this.posts) {
            if (!post.isRemoved() && horizontal(post.position(), at) <= radius && Math.abs(post.getY() - at.y) < POST_TALL) {
                return post;
            }
        }
        return null;
    }

    @Nullable
    private Player groundedPlayer(List<Player> players) {
        for (Player player : players) {
            if (standing(player)) {
                return player;
            }
        }
        return null;
    }

    static boolean standing(Player player) {
        return player.onGround() && !player.isInWater() && !player.isPassenger() && !player.getAbilities().flying;
    }

    void enact(KingDecree decree, double speed) {
        long now = this.fight.now();
        List<Player> players = this.fight.court().courtiers(this.fight.players());
        if (players.isEmpty()) {
            return;
        }
        this.clearDecree(false);
        this.decree = decree;
        this.fight.court().bar(Set.of());
        this.deadline = now + Math.round(decree.obey() * KingFight.TICKS / speed);
        double length = decree == KingDecree.KNEEL ? decree.obey() + KNEEL_AFTER : KingDecree.LENGTH;
        this.bell = now + Math.round(length * KingFight.TICKS / speed);
        this.lastBell = now;
        this.firstToObey = null;
        this.kneelJudged = false;
        this.tested = false;
        this.broke.clear();
        this.bound.clear();
        this.center = this.boss().position();
        KingEntity boss = this.boss();
        boolean glimmer = boss.isGlimmerEcho();
        switch (decree) {
            case KNEEL, COME_NO_CLOSER -> players.forEach(player -> this.bound.add(player.getUUID()));
            case APPROACH -> {
                Player named = this.straggler(now);
                if (named == null) {
                    named = furthest(players, boss);
                }
                this.bound.add(named.getUUID());
            }
            case HOLD_YOUR_GROUND -> {
                Player named = this.straggler(now);
                if (named == null || !standing(named)) {
                    named = this.groundedPlayer(players);
                }
                if (named == null) {
                    named = players.getFirst();
                }
                this.bound.add(named.getUUID());
                this.center = named.position();
            }
            case THE_LINE -> {
                players.forEach(player -> this.bound.add(player.getUUID()));
                Vec3 middle = Vec3.ZERO;
                for (Player player : players) {
                    middle = middle.add(player.position());
                }
                middle = middle.scale(1.0D / players.size());
                Vec3 away = KingFight.flat(boss.position(), middle);
                this.across = away;
                double furthest = Double.NEGATIVE_INFINITY;
                for (Player player : players) {
                    furthest = Math.max(furthest, player.position().subtract(boss.position()).dot(away));
                }
                this.lineAt = furthest + KingDecree.LINE_BACK;
                this.center = boss.position().add(away.scale(this.lineAt));
                this.center = new Vec3(this.center.x, middle.y, this.center.z);
            }
        }
        this.raisePosts(decree, now, glimmer);
        for (UUID id : this.bound) {
            Player player = this.fight.level().getPlayerByUUID(id);
            if (player != null) {
                KingPropEntity crown = KingPropEntity.crown(this.fight.level(), player);
                if (this.cracked.contains(id)) {
                    crown.setState(KingPropEntity.CRACKED);
                }
                this.crowns.put(id, crown);
            }
        }
        this.boss().heads().decree(decree.title().copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        this.announce();
        this.ring(false);
        if (decree == KingDecree.KNEEL) {
            this.fight.chooser().gust(this.deadline);
        }
    }

    private static Player furthest(List<Player> players, KingEntity boss) {
        Player furthest = players.getFirst();
        for (Player player : players) {
            if (player.distanceTo(boss) > furthest.distanceTo(boss) && player.distanceTo(boss) <= KingDecree.APPROACH_REACH) {
                furthest = player;
            }
        }
        return furthest;
    }

    private void raisePosts(KingDecree decree, long now, boolean glimmer) {
        List<Vec3> spots = new ArrayList<>();
        switch (decree) {
            case COME_NO_CLOSER -> ring(spots, this.center, KingDecree.NO_CLOSER_RADIUS, 10);
            case APPROACH -> ring(spots, this.center, KingDecree.APPROACH_RADIUS, 8);
            case HOLD_YOUR_GROUND -> {
                double h = KingDecree.HOLD_HALF;
                spots.add(this.center.add(h, 0.0D, h));
                spots.add(this.center.add(-h, 0.0D, h));
                spots.add(this.center.add(-h, 0.0D, -h));
                spots.add(this.center.add(h, 0.0D, -h));
            }
            case THE_LINE -> {
                Vec3 along = new Vec3(-this.across.z, 0.0D, this.across.x);
                for (double s = -KingDecree.LINE_HALF_LENGTH; s <= KingDecree.LINE_HALF_LENGTH + 0.01D; s += POST_SPACING_LINE) {
                    spots.add(this.center.add(along.scale(s)));
                }
            }
            case KNEEL -> {
            }
        }
        for (int i = 0; i < spots.size(); i++) {
            Vec3 floor = this.fight.ground(spots.get(i));
            BlockPos above = BlockPos.containing(floor.add(0.0D, 0.5D, 0.0D));
            BlockState inside = this.fight.level().getBlockState(above);
            if (inside.getFluidState().isEmpty() && !inside.isSuffocating(this.fight.level(), above)) {
                this.posts.add(KingSpikeEntity.post(this.fight.level(), floor, now + i, glimmer, this.boss()));
            }
        }
    }

    private static void ring(List<Vec3> spots, Vec3 center, double radius, int count) {
        for (int i = 0; i < count; i++) {
            double angle = Mth.TWO_PI * i / count;
            spots.add(center.add(Math.sin(angle) * radius, 0.0D, Math.cos(angle) * radius));
        }
    }

    boolean allowed(Player player) {
        if (this.decree == null) {
            return true;
        }
        Vec3 at = player.position();
        return switch (this.decree) {
            case KNEEL -> player.isCrouching();
            case COME_NO_CLOSER -> horizontal(at, this.center) >= KingDecree.NO_CLOSER_RADIUS;
            case APPROACH -> horizontal(at, this.boss().position()) <= KingDecree.APPROACH_RADIUS;
            case HOLD_YOUR_GROUND -> Math.abs(at.x - this.center.x) <= KingDecree.HOLD_HALF + 0.3D && Math.abs(at.z - this.center.z) <= KingDecree.HOLD_HALF + 0.3D;
            case THE_LINE -> !this.overLine(at, 0.3D);
        };
    }

    double lineAhead(Vec3 from, Vec3 way) {
        if (this.decree != KingDecree.THE_LINE) {
            return Double.MAX_VALUE;
        }
        double toward = way.dot(this.across);
        if (toward <= 0.05D) {
            return Double.MAX_VALUE;
        }
        return this.center.subtract(from).dot(this.across) / toward;
    }

    boolean overLine(Vec3 at, double tolerance) {
        return this.decree == KingDecree.THE_LINE && at.subtract(this.center).dot(this.across) > tolerance;
    }

    private static double horizontal(Vec3 a, Vec3 b) {
        return Math.sqrt((a.x - b.x) * (a.x - b.x) + (a.z - b.z) * (a.z - b.z));
    }

    void wasThrown(Player player) {
        this.thrown.put(player.getUUID(), this.fight.now());
    }

    private boolean judgeable(Player player, long now) {
        if (this.decree == KingDecree.KNEEL) {
            return true;
        }
        Long thrownAt = this.thrown.get(player.getUUID());
        if (thrownAt != null && now - thrownAt < THROWN_GRACE_TICKS && !player.onGround()) {
            return false;
        }
        return standing(player);
    }

    void tick(long now) {
        this.tickJudgments(now);
        if (this.decree == null) {
            return;
        }
        if (now - this.lastBell >= 20 && now < this.bell) {
            this.lastBell = now;
            this.ring(this.bell - now <= 60);
            if ((this.bell - now) % 60 < 20) {
                this.announce();
            }
        }
        if (now % 10 == 0) {
            this.sparkPosts(now);
        }
        if (this.decree == KingDecree.KNEEL) {
            if (!this.kneelJudged && now >= this.deadline) {
                this.kneelJudged = true;
                this.judgeAll(now);
            }
        } else if (now >= this.deadline) {
            this.judgeAll(now);
        }
        if (now >= this.bell) {
            this.finish(now);
        }
    }

    private void judgeAll(long now) {
        List<Player> present = this.fight.players();
        for (UUID id : List.copyOf(this.bound)) {
            if (this.broke.contains(id)) {
                continue;
            }
            Player player = this.fight.level().getPlayerByUUID(id);
            if (player == null || !present.contains(player) || !player.isAlive() || !this.boss().canTargetEntity(player) || !this.judgeable(player, now)) {
                continue;
            }
            if (this.allowed(player)) {
                if (this.firstToObey == null) {
                    this.firstToObey = id;
                }
                continue;
            }
            this.breakLaw(player);
        }
    }

    void breakLaw(Player player) {
        UUID id = player.getUUID();
        this.broke.add(id);
        if (this.firstToObey != null && this.firstToObey.equals(id)) {
            this.firstToObey = null;
        }
        KingPropEntity crown = this.crowns.get(id);
        if (this.cracked.contains(id)) {
            if (crown != null) {
                crown.setState(KingPropEntity.JUDGED);
            }
            this.judgments.add(new Pending(id, this.fight.now() + JUDGMENT_CRACKLE_TICKS));
            this.fight.effects().sound(AntarchySoundEvents.KING_JUDGEMENT.get(), player.position(), 3.0F, 1.0F);
            return;
        }
        this.cracked.add(id);
        if (crown != null) {
            crown.setState(KingPropEntity.CRACKED);
        }
        DamageSource source = this.fight.level().damageSources().indirectMagic(this.boss(), this.boss());
        player.hurtServer(this.fight.level(), source, STING);
        this.fight.effects().sound(BlockSounds.vanilla("block.glass.break"), player.position().add(0.0D, 2.2D, 0.0D), 1.5F, 0.7F);
        this.fight.chooser().answer(player);
    }

    private void tickJudgments(long now) {
        if (this.judgments.isEmpty()) {
            return;
        }
        List<Player> present = this.fight.players();
        for (Pending pending : List.copyOf(this.judgments)) {
            if (this.judgments.contains(pending) && this.judged(pending, present, now)) {
                this.judgments.remove(pending);
            }
        }
    }

    private boolean judged(Pending pending, List<Player> present, long now) {
        Player player = this.fight.level().getPlayerByUUID(pending.player());
        if (player == null || !present.contains(player) || !player.isAlive()) {
            return true;
        }
        if (now < pending.at()) {
            if ((pending.at() - now) % CRACKLE_STEP_TICKS == 0L) {
                this.fight.effects().crackle(player.position());
            }
            return false;
        }
        this.fight.effects().judgment(player.position());
        DamageSource source = this.fight.level().damageSources().indirectMagic(this.boss(), this.boss());
        EntityMotionSync.invulnerableTime(player, 0);
        player.hurtServer(this.fight.level(), source, player.getMaxHealth() * JUDGMENT_SHARE);
        this.cracked.remove(pending.player());
        return true;
    }

    private void finish(long now) {
        KingDecree ended = this.decree;
        Player gloatOver = null;
        for (UUID id : this.bound) {
            if (this.broke.contains(id)) {
                continue;
            }
            Player player = this.fight.level().getPlayerByUUID(id);
            if (player == null) {
                continue;
            }
            this.cracked.remove(id);
            KingPropEntity crown = this.crowns.get(id);
            if (crown != null) {
                crown.setState(KingPropEntity.OBEYED);
            }
            if (gloatOver == null || id.equals(this.firstToObey)) {
                gloatOver = player;
            }
        }
        this.clearDecree(true);
        this.nextAllowed = now + Math.round(3.0D * KingFight.TICKS);
        this.fight.court().adjourn(now);
        this.fight.court().bar(this.broke);
        if (gloatOver != null && ended != null) {
            this.fight.chooser().verdict(ended, gloatOver);
        }
    }

    void voidDecree() {
        for (KingPropEntity crown : this.crowns.values()) {
            if (crown.state() != KingPropEntity.JUDGED) {
                crown.setState(KingPropEntity.OBEYED);
            }
        }
        this.clearDecree(true);
        this.nextAllowed = this.fight.now() + Math.round(3.0D * KingFight.TICKS);
        this.fight.court().adjourn(this.fight.now());
    }

    private void clearDecree(boolean shatter) {
        for (KingSpikeEntity post : this.posts) {
            if (shatter) {
                post.shatter();
            } else {
                post.discard();
            }
        }
        this.posts.clear();
        for (KingPropEntity crown : this.crowns.values()) {
            if (crown.state() == KingPropEntity.BOUND || crown.state() == KingPropEntity.CRACKED) {
                crown.discard();
            }
        }
        this.crowns.clear();
        this.bound.clear();
        this.decree = null;
        this.boss().heads().decree(null);
    }

    void clear() {
        this.clearDecree(false);
        this.cracked.clear();
        this.judgments.clear();
        this.thrown.clear();
        this.farSince.clear();
        this.nextAllowed = 0L;
    }

    private void announce() {
        if (this.decree == null) {
            return;
        }
        Component line = this.decree.title().copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal("  ").append(this.decree.rule().copy().withStyle(ChatFormatting.YELLOW)));
        for (UUID id : this.bound) {
            if (this.fight.level().getPlayerByUUID(id) instanceof ServerPlayer player) {
                player.sendOverlayMessage(line);
            }
        }
    }

    private void ring(boolean last) {
        for (UUID id : this.bound) {
            Player player = this.fight.level().getPlayerByUUID(id);
            if (player != null) {
                this.fight.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE,
                        1.0F, last ? 1.5F : 0.9F);
            }
        }
    }

    private void sparkPosts(long now) {
        if (this.posts.size() < 2) {
            return;
        }
        boolean loop = this.decree != KingDecree.THE_LINE;
        for (int i = 0; i < this.posts.size(); i++) {
            if (!loop && i == this.posts.size() - 1) {
                break;
            }
            Vec3 a = this.posts.get(i).position().add(0.0D, 1.6D, 0.0D);
            Vec3 b = this.posts.get((i + 1) % this.posts.size()).position().add(0.0D, 1.6D, 0.0D);
            double length = a.distanceTo(b);
            if (length > 16.0D) {
                continue;
            }
            for (double s = (now / 10) % 2 == 0 ? 0.0D : SPARK_STEP; s < length; s += SPARK_STEP * 2.0D) {
                Vec3 p = a.lerp(b, s / length);
                this.fight.level().sendParticles(this.fight.effects().particle(ParticleTypes.END_ROD), p.x, p.y, p.z, 1, 0.05D, 0.05D, 0.05D, 0.0D);
            }
        }
    }

    public void save(CompoundTag tag) {
        if (this.cracked.isEmpty()) {
            return;
        }
        tag.store(CRACKED_KEY, UUIDUtil.CODEC.listOf(), List.copyOf(this.cracked));
    }

    public void load(CompoundTag tag) {
        this.cracked.clear();
        tag.read(CRACKED_KEY, UUIDUtil.CODEC.listOf()).ifPresent(this.cracked::addAll);
    }

    private record Pending(UUID player, long at) {
    }
}
