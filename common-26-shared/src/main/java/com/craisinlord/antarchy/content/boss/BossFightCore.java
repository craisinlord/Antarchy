package com.craisinlord.antarchy.content.boss;

import com.craisinlord.anthology.boss.ground.EscapePlanner;
import com.craisinlord.anthology.boss.ground.FightFloor;
import com.craisinlord.anthology.boss.ground.GroundMark;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class BossFightCore {
    public static final int SKIPPED_TICKS_LIMIT = 10;
    private static final double FAIRNESS_MARGIN = 6.0D;

    private final List<Cue> cues = new ArrayList<>();
    private final List<GroundMark> drawings = new ArrayList<>();
    private boolean marksChanged;
    private long lastTick;

    public boolean skipped(long now) {
        boolean skipped = this.lastTick != 0L && now - this.lastTick > SKIPPED_TICKS_LIMIT;
        this.lastTick = now;
        return skipped;
    }

    public void cue(long at, Runnable action) {
        this.cues.add(new Cue(at, action));
    }

    public void runCues(long now) {
        for (Cue cue : List.copyOf(this.cues)) {
            if (now >= cue.at() && this.cues.remove(cue)) {
                cue.action().run();
            }
        }
    }

    public boolean hasCues() {
        return !this.cues.isEmpty();
    }

    public void clearCues() {
        this.cues.clear();
    }

    public void draw(GroundMark mark) {
        this.drawings.add(mark);
        this.marksChanged = true;
    }

    public void erase(@Nullable GroundMark mark) {
        if (mark != null && this.drawings.remove(mark)) {
            this.marksChanged = true;
        }
    }

    public void expireDrawings(long now) {
        if (this.drawings.removeIf(mark -> mark.expired(now))) {
            this.marksChanged = true;
        }
    }

    public List<GroundMark> drawings() {
        return this.drawings;
    }

    public void clearDrawings() {
        this.drawings.clear();
        this.marksChanged = true;
    }

    public void marksChanged() {
        this.marksChanged = true;
    }

    public boolean takeMarksChanged() {
        boolean changed = this.marksChanged;
        this.marksChanged = false;
        return changed;
    }

    public static boolean staysFair(ServerLevel level, Supplier<FightFloor> floor, Predicate<? super Player> fights,
                                    List<GroundMark> before, GroundMark[] added, double reach, boolean inclusive, long now, int reaction) {
        List<GroundMark> after = new ArrayList<>(before);
        after.addAll(List.of(added));
        Vec3 center = added[0].center();
        double limit = reach + FAIRNESS_MARGIN;
        for (Player player : level.players()) {
            if (!fights.test(player)) {
                continue;
            }
            double distance = player.position().distanceTo(center);
            if (inclusive ? distance > limit : distance >= limit) {
                continue;
            }
            boolean fair = reaction < 0
                    ? EscapePlanner.staysFair(floor.get(), before, after, player.getX(), player.getZ(), now)
                    : EscapePlanner.staysFair(floor.get(), before, after, player.getX(), player.getZ(), now, reaction);
            if (!fair) {
                return false;
            }
        }
        return true;
    }

    public static List<Player> players(ServerLevel level, Vec3 center, double range, Predicate<? super Player> fights) {
        List<Player> players = new ArrayList<>();
        for (Player player : level.players()) {
            if (fights.test(player) && player.distanceToSqr(center) < range * range) {
                players.add(player);
            }
        }
        return players;
    }

    public static List<LivingEntity> foes(ServerLevel level, Vec3 center, double range, Predicate<? super LivingEntity> fights,
                                          @Nullable LivingEntity target) {
        List<LivingEntity> foes = new ArrayList<>(players(level, center, range, fights));
        if (target != null && fights.test(target) && !foes.contains(target)) {
            foes.add(target);
        }
        return foes;
    }

    private record Cue(long at, Runnable action) {
    }
}
