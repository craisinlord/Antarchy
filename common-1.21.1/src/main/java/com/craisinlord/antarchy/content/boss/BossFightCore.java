package com.craisinlord.antarchy.content.boss;

import com.craisinlord.anthology.boss.ground.EscapePlanner;
import com.craisinlord.anthology.boss.ground.FightFloor;
import com.craisinlord.anthology.boss.ground.GroundMark;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class BossFightCore {
    private static final float MOST_RAISED = 40.0F;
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

    /**
     * Raises damage so armor and protection keep only part of what they would.
     * softening 1 leaves armor as it is, 0 lets the full hit through.
     */
    public static float throughArmor(ServerLevel level, LivingEntity victim, DamageSource source, float damage, double softening, float mostRaised) {
        if (damage <= 0.0F || softening >= 1.0D) {
            return damage;
        }
        float kept = absorbed(level, victim, source, damage);
        float wanted = (float) (damage * Math.pow(Math.max(kept, 0.001F) / damage, Math.max(0.0D, softening)));
        return raisedTo(level, victim, source, damage, wanted, mostRaised);
    }

    public static float atLeast(ServerLevel level, LivingEntity victim, DamageSource source, float damage, double share) {
        if (damage <= 0.0F || !(victim instanceof Player)) {
            return damage;
        }
        return raisedTo(level, victim, source, damage, (float) (damage * share), MOST_RAISED);
    }

    private static float raisedTo(ServerLevel level, LivingEntity victim, DamageSource source, float damage, float wanted, float mostRaised) {
        if (absorbed(level, victim, source, damage) >= wanted) {
            return damage;
        }
        float low = damage;
        float high = damage * mostRaised;
        for (int i = 0; i < 24; i++) {
            float middle = (low + high) * 0.5F;
            if (absorbed(level, victim, source, middle) < wanted) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return high;
    }

    /**
     * Lowers damage so that, after armor, protection and difficulty, one hit takes at most the given share of max health.
     */
    public static float capLanded(ServerLevel level, LivingEntity victim, DamageSource source, float damage, double share) {
        if (damage <= 0.0F || share >= 1.0D) {
            return damage;
        }
        float most = (float) (victim.getMaxHealth() * share);
        if (victim instanceof Player && source.scalesWithDifficulty()) {
            most /= switch (level.getDifficulty()) {
                case HARD -> 1.5F;
                default -> 1.0F;
            };
        }
        if (absorbed(level, victim, source, damage) <= most) {
            return damage;
        }
        float low = 0.0F;
        float high = damage;
        for (int i = 0; i < 24; i++) {
            float middle = (low + high) * 0.5F;
            if (absorbed(level, victim, source, middle) <= most) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return low;
    }

    private static float absorbed(ServerLevel level, LivingEntity victim, DamageSource source, float damage) {
        if (!source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            damage = CombatRules.getDamageAfterAbsorb(victim, damage, source, victim.getArmorValue(), (float) victim.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
        }
        if (!source.is(DamageTypeTags.BYPASSES_ENCHANTMENTS)) {
            damage = CombatRules.getDamageAfterMagicAbsorb(damage, EnchantmentHelper.getDamageProtection(level, victim, source));
        }
        return damage;
    }
}
