package com.craisinlord.antarchy.content.brood;

import com.craisinlord.antarchy.content.block.BroodNerveBlock;
import com.craisinlord.antarchy.content.block.BroodWombBlock;
import com.craisinlord.antarchy.content.block.entity.BroodWombBlockEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import org.jetbrains.annotations.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * The nerve decides which womb an antenna reports to. When an antenna hears a player, the path of nerve blocks
 * from the antenna to a womb is found, and a light runs along it. The womb is told only when the light arrives.
 * A severed block stops the light: it fizzles there, and nothing is told.
 */
public final class NervePulses {
    public enum Start { UNLINKED, SENT }

    private static final int MAX_LENGTH = 24;
    private static final int TICKS_PER_BLOCK = 2;
    /** How long each block stays fully lit before settling to the dim afterglow. */
    private static final int LIT_TICKS = 4;
    /** The afterglow lasts as long as the sending antenna's cooldown, so a dim nerve means "already reported". */
    private static final int HOLD_TICKS = com.craisinlord.antarchy.content.block.entity.AntennaeBlockEntity.ATTENTION_COOLDOWN;
    private static final int REGROW_LIMIT = 96;
    private static final Map<ServerLevel, List<Pulse>> ACTIVE = new WeakHashMap<>();

    private NervePulses() {
    }

    /**
     * Starts a pulse from the antenna. Returns UNLINKED if no nerve touches the antenna: it was never on a nerve,
     * and calls the horde as before.
     */
    public static Start start(ServerLevel level, BlockPos antenna, @Nullable ServerPlayer heard) {
        List<BlockPos> roots = new ArrayList<>();
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos next = antenna.relative(direction);
            if (level.isLoaded(next) && BroodNerveBlock.isNerve(level.getBlockState(next))) {
                roots.add(next);
            }
        }
        if (roots.isEmpty()) {
            return Start.UNLINKED;
        }
        Trace trace = trace(level, roots);
        ACTIVE.computeIfAbsent(level, key -> new ArrayList<>())
                .add(new Pulse(antenna.immutable(), trace.path, trace.womb, heard == null ? null : heard.getUUID()));
        return Start.SENT;
    }

    public static void tick(ServerLevel level) {
        List<Pulse> pulses = ACTIVE.get(level);
        if (pulses == null || pulses.isEmpty()) {
            return;
        }
        for (Iterator<Pulse> iterator = pulses.iterator(); iterator.hasNext(); ) {
            Pulse pulse = iterator.next();
            pulse.age++;
            if (pulse.age >= HOLD_TICKS) {
                // the antenna's cooldown is over: the afterglow goes out, except where another pulse still holds it
                iterator.remove();
                for (int i = 0; i < pulse.reached; i++) {
                    BlockPos at = pulse.path.get(i);
                    BroodNerveBlock.glow(level, at, strongest(pulses, at));
                }
                continue;
            }
            if (!pulse.ended && pulse.age % TICKS_PER_BLOCK == 0) {
                advance(level, pulse);
            }
            // each block stays fully lit for a moment, then settles to the dim afterglow
            while (pulse.dimmed < pulse.reached && pulse.age >= (pulse.dimmed + 1) * TICKS_PER_BLOCK + LIT_TICKS) {
                BlockPos at = pulse.path.get(pulse.dimmed);
                pulse.dimmed++;
                BroodNerveBlock.glow(level, at, strongest(pulses, at));
            }
        }
    }

    /** The brightest glow any running pulse wants on this block: overlapping pulses never dim each other. */
    private static BroodNerveBlock.Glow strongest(List<Pulse> pulses, BlockPos at) {
        BroodNerveBlock.Glow glow = BroodNerveBlock.Glow.OFF;
        for (Pulse pulse : pulses) {
            int index = pulse.path.indexOf(at);
            if (index < 0 || index >= pulse.reached) {
                continue;
            }
            if (index >= pulse.dimmed) {
                return BroodNerveBlock.Glow.LIT;
            }
            glow = BroodNerveBlock.Glow.DIM;
        }
        return glow;
    }

    /** Whether a running pulse still keeps this block glowing (BroodNerveBlock's fallback tick asks). */
    public static boolean holds(ServerLevel level, BlockPos at) {
        List<Pulse> pulses = ACTIVE.get(level);
        return pulses != null && strongest(pulses, at) != BroodNerveBlock.Glow.OFF;
    }

    private static void advance(ServerLevel level, Pulse pulse) {
        int index = pulse.age / TICKS_PER_BLOCK - 1;
        if (index < pulse.path.size()) {
            BlockPos at = pulse.path.get(index);
            if (!level.isLoaded(at)) {
                pulse.ended = true;
                return;
            }
            BlockState state = level.getBlockState(at);
            if (!BroodNerveBlock.isNerve(state) || state.getValue(BroodNerveBlock.SEVERED)) {
                // a cut: the light stops at the stump and fizzles there
                fizzle(level, at);
                pulse.ended = true;
                return;
            }
            BroodNerveBlock.glow(level, at, BroodNerveBlock.Glow.LIT);
            pulse.reached = index + 1;
            return;
        }
        pulse.ended = true;
        if (pulse.womb == null) {
            fizzle(level, pulse.path.getLast());
            return;
        }
        arrive(level, pulse);
    }

    private static void arrive(ServerLevel level, Pulse pulse) {
        if (!level.isLoaded(pulse.womb) || !(level.getBlockEntity(pulse.womb) instanceof BroodWombBlockEntity womb)) {
            fizzle(level, pulse.path.getLast());
            return;
        }
        boolean accepted = womb.encounter() != null
                ? womb.encounter().report(level, pulse.antenna)
                : womb.hear(level, pulse.antenna);
        if (!accepted) {
            // the womb isn't listening (empty, ready, cooling down, or already warned): it stays still and
            // the light just ends at it, with a dull wet sound. Not a fizzle, which means a cut.
            level.playSound(null, pulse.womb, SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.BLOCKS, 0.5F, 0.5F);
            return;
        }
        womb.flinch();
        if (pulse.player != null && level.getPlayerByUUID(pulse.player) instanceof ServerPlayer player) {
            com.craisinlord.antarchy.content.horde.CavarynHordeManager.addActionAttention(player, 1);
        }
    }

    private static void fizzle(ServerLevel level, BlockPos at) {
        level.sendParticles(ParticleTypes.SMOKE, at.getX() + 0.5, at.getY() + 0.15, at.getZ() + 0.5, 6, 0.15, 0.05, 0.15, 0.01);
        level.playSound(null, at, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.35F, 1.6F);
    }

    /**
     * Heals every severed nerve block connected to this womb. Called when the womb seals again.
     */
    public static void regrow(ServerLevel level, BlockPos womb) {
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        for (BlockPos half : List.of(womb, womb.above())) {
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos next = half.relative(direction);
                if (level.isLoaded(next) && BroodNerveBlock.isNerve(level.getBlockState(next)) && seen.add(next)) {
                    queue.add(next);
                }
            }
        }
        boolean healed = false;
        while (!queue.isEmpty() && seen.size() <= REGROW_LIMIT) {
            BlockPos at = queue.removeFirst();
            BlockState state = level.getBlockState(at);
            if (state.getValue(BroodNerveBlock.SEVERED)) {
                level.setBlock(at, state.setValue(BroodNerveBlock.SEVERED, false), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
                level.sendParticles(ParticleTypes.CRIMSON_SPORE, at.getX() + 0.5, at.getY() + 0.2, at.getZ() + 0.5, 4, 0.2, 0.05, 0.2, 0);
                healed = true;
            }
            for (BlockPos next : neighbors(level, at)) {
                if (seen.add(next)) {
                    queue.add(next);
                }
            }
        }
        if (healed) {
            level.playSound(null, womb, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.BLOCKS, 0.8F, 0.5F);
        }
    }

    /**
     * Finds the path from the antenna's nerves. Severed blocks end a branch. Prefers the shortest path to a womb;
     * if none, the shortest path to a severed block (the light fizzles there); if none, the longest dead end.
     */
    static Trace trace(ServerLevel level, List<BlockPos> roots) {
        Map<BlockPos, BlockPos> parent = new HashMap<>();
        Map<BlockPos, Integer> depth = new HashMap<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        for (BlockPos root : roots) {
            parent.put(root, null);
            depth.put(root, 0);
            queue.add(root);
        }
        BlockPos firstCut = null;
        BlockPos farthest = roots.getFirst();
        while (!queue.isEmpty()) {
            BlockPos at = queue.removeFirst();
            BlockState state = level.getBlockState(at);
            if (state.getValue(BroodNerveBlock.SEVERED)) {
                if (firstCut == null) {
                    firstCut = at;
                }
                continue;
            }
            BlockPos womb = wombBeside(level, at);
            if (womb != null) {
                return new Trace(path(parent, at), womb);
            }
            if (depth.get(at) > depth.get(farthest)) {
                farthest = at;
            }
            if (depth.get(at) + 1 >= MAX_LENGTH) {
                continue;
            }
            for (BlockPos next : neighbors(level, at)) {
                if (!parent.containsKey(next)) {
                    parent.put(next, at);
                    depth.put(next, depth.get(at) + 1);
                    queue.add(next);
                }
            }
        }
        return new Trace(path(parent, firstCut != null ? firstCut : farthest), null);
    }

    private static List<BlockPos> path(Map<BlockPos, BlockPos> parent, BlockPos end) {
        List<BlockPos> path = new ArrayList<>();
        for (BlockPos at = end; at != null; at = parent.get(at)) {
            path.add(at);
        }
        java.util.Collections.reverse(path);
        return path;
    }

    /** Connected nerve blocks: along the floor, or one block up or down, as {@link BroodNerveBlock} connects them. */
    static List<BlockPos> neighbors(ServerLevel level, BlockPos at) {
        List<BlockPos> out = new ArrayList<>(4);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            // the same rule that draws the strand, so the light never jumps a gap the strand doesn't cross
            BlockPos linked = level.isLoaded(at.relative(direction)) ? BroodNerveBlock.linked(level, at, direction) : null;
            if (linked != null) {
                out.add(linked.immutable());
            }
        }
        return out;
    }

    @Nullable
    private static BlockPos wombBeside(ServerLevel level, BlockPos at) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos next = at.relative(direction);
            if (!level.isLoaded(next)) {
                continue;
            }
            BlockState state = level.getBlockState(next);
            if (state.getBlock() instanceof BroodWombBlock) {
                return state.getValue(BroodWombBlock.HALF) == DoubleBlockHalf.UPPER ? next.below() : next.immutable();
            }
        }
        return null;
    }

    record Trace(List<BlockPos> path, @Nullable BlockPos womb) {}

    private static final class Pulse {
        final BlockPos antenna;
        final List<BlockPos> path;
        @Nullable final BlockPos womb;
        @Nullable final UUID player;
        int age;
        /** Blocks the light has reached so far, and how many of them have settled to the afterglow. */
        int reached;
        int dimmed;
        boolean ended;

        Pulse(BlockPos antenna, List<BlockPos> path, @Nullable BlockPos womb, @Nullable UUID player) {
            this.antenna = antenna;
            this.path = path;
            this.womb = womb;
            this.player = player;
        }
    }
}
