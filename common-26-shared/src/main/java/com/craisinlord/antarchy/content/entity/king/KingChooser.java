package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class KingChooser {
    private static final int FIRST_DECREE_TICKS = 20 * 20;
    private static final int UNFIT_RETRY_TICKS = 10;
    private static final int CROWDED_RETRY_TICKS = 5;
    private static final double TOO_FAR = 30.0D;
    private static final double TOO_CLOSE = 7.0D;
    private static final int HEAD_REST_TICKS = 14;
    private static final int[] MOST_HEADS = {1, 2, 1};
    private static final int LESSON_GAP_TICKS = 60;
    private static final int CALM_TICKS = 16;
    private static final KingHead[] LESSONS = {KingHead.FIRE, KingHead.ICE, KingHead.CROWN};

    private final KingFight fight;
    private final Map<String, Long> ready = new HashMap<>();
    private final long[] headFree = new long[KingHead.values().length];
    private final KingHead[] order = KingHead.values();
    private final List<Option> options = new ArrayList<>();
    private long restUntil;
    private long engagedAt = -1L;
    private int lesson;

    KingChooser(KingFight fight) {
        this.fight = fight;
    }

    private KingEntity boss() {
        return this.fight.boss();
    }

    public void reset() {
        this.fight.court().reset();
        this.ready.clear();
        this.restUntil = 0L;
        this.engagedAt = -1L;
        this.lesson = 0;
        Arrays.fill(this.headFree, 0L);
    }

    void rest(int ticks) {
        this.restUntil = Math.max(this.restUntil, this.fight.now() + ticks);
    }

    void finished(KingAttack attack) {
        long now = this.fight.now();
        if (attack instanceof BodyAttacks.Summons summons && attack.target != null && !this.boss().isDeadOrDying()) {
            this.start(new BodyAttacks.Speak(this.fight, attack.target, summons.decree()));
        }
        if (this.boss().stage() == 1 && attack.dangerous()) {
            this.rest(CALM_TICKS);
        }
        for (KingHead head : KingHead.values()) {
            if (attack.uses(KingTrack.of(head))) {
                this.headFree[head.ordinal()] = now + HEAD_REST_TICKS + this.fight.random().nextInt(10);
            }
        }
    }

    private boolean cooled(String key, long now) {
        return now >= this.ready.getOrDefault(key, 0L);
    }

    private boolean fitsNow(Option option, long now) {
        if (option.build().fits()) {
            return true;
        }
        this.ready.merge(option.key(), now + UNFIT_RETRY_TICKS, Math::max);
        return false;
    }

    private void cool(String key, double seconds) {
        this.ready.put(key, this.fight.now() + Math.round(seconds * KingFight.TICKS / this.fight.speed()));
    }

    void tick(long now) {
        KingEntity boss = this.boss();
        LivingEntity target = this.fight.target();
        if (target == null || boss.isDeadOrDying()) {
            return;
        }
        if (this.engagedAt < 0L) {
            this.engagedAt = now;
            this.fight.court().open(now + FIRST_DECREE_TICKS);
        }
        if (now < this.restUntil || this.fight.tree().climbing()) {
            return;
        }
        if (this.locked() || this.fight.court().quiet(now)) {
            return;
        }
        KingDecree decree = this.fight.law().active();
        if (this.obeying(now)) {
            return;
        }
        if (this.lesson < LESSONS.length) {
            this.teach(target, now);
            return;
        }
        KingCourt court = this.fight.court();
        if (decree == null && !court.inRecess(now) && !boss.broken(KingHead.CROWN)) {
            if (!this.dangerousRunning() && this.fight.law().ready(now) && !this.fight.busy(KingTrack.CROWN) && !this.fight.busy(KingTrack.BODY)) {
                this.start(new BodyAttacks.Summons(this.fight, target, court.next(now)));
            }
            return;
        }
        boolean calm = boss.stage() == 1;
        if (calm && this.dangerousRunning()) {
            return;
        }
        if (!this.fight.busy(KingTrack.BODY) && (!calm || this.fight.headsActing() == 0)) {
            if (this.tryBody(target, decree, now)) {
                return;
            }
        }
        if (this.fight.headsActing() >= MOST_HEADS[Math.min(boss.stage(), MOST_HEADS.length) - 1]) {
            return;
        }
        RandomSource random = this.fight.random();
        for (int i = this.order.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            KingHead swap = this.order[i];
            this.order[i] = this.order[j];
            this.order[j] = swap;
        }
        for (KingHead head : this.order) {
            if (boss.broken(head) || this.fight.busy(KingTrack.of(head)) || now < this.headFree[head.ordinal()]) {
                continue;
            }
            KingAttack attack = this.headAttack(head, this.victim(head, target), decree, now);
            if (attack != null && this.start(attack)) {
                return;
            }
        }
    }

    private boolean locked() {
        for (KingAttack attack : this.fight.running()) {
            if (attack instanceof BodyAttacks.Gloat || attack instanceof BodyAttacks.Rise
                    || attack instanceof BodyAttacks.CourtBow || attack instanceof BodyAttacks.Audience || attack instanceof BodyAttacks.Convene) {
                return true;
            }
        }
        return false;
    }

    boolean taught() {
        return this.lesson >= LESSONS.length;
    }

    private boolean obeying(long now) {
        for (KingAttack attack : this.fight.running()) {
            if (attack instanceof BodyAttacks.Speak || attack instanceof BodyAttacks.Summons) {
                return true;
            }
        }
        return this.fight.law().active() != null && now < this.fight.law().deadline();
    }

    private boolean dangerousRunning() {
        for (KingAttack attack : this.fight.running()) {
            if (attack.dangerous()) {
                return true;
            }
        }
        return false;
    }

    private void teach(LivingEntity target, long now) {
        if (this.dangerousRunning() || this.fight.busy(KingTrack.BODY)) {
            return;
        }
        KingEntity boss = this.boss();
        if (boss.distanceTo(target) > TOO_FAR || Math.abs(target.getY() - boss.getY()) > 8.0D) {
            this.tryStart(new BodyAttacks.Perch(this.fight, target), "perch", 1.0D);
            return;
        }
        KingHead head = LESSONS[this.lesson];
        this.lesson++;
        if (boss.broken(head)) {
            return;
        }
        KingAttack attack = switch (head) {
            case FIRE -> new HeadAttacks.Shot(this.fight, target, KingHead.FIRE);
            case ICE -> new HeadAttacks.FrostWrit(this.fight, target);
            case CROWN -> new HeadAttacks.ChainThunder(this.fight, target);
        };
        if (this.start(attack)) {
            this.restUntil = now + LESSON_GAP_TICKS;
        }
    }

    private LivingEntity victim(KingHead head, LivingEntity target) {
        List<Player> players = this.fight.players();
        if (players.size() < 2) {
            return target;
        }
        if (head == KingHead.FIRE) {
            for (Player player : players) {
                if (HeadAttacks.Burn.hiding(this.fight.level(), player)) {
                    return player;
                }
            }
        }
        if (head == KingHead.CROWN) {
            for (Player player : players) {
                if (this.fight.law().cracked(player)) {
                    return player;
                }
            }
        }
        if (head == KingHead.ICE) {
            Player furthest = null;
            for (Player player : players) {
                if (furthest == null || player.distanceTo(this.boss()) > furthest.distanceTo(this.boss())) {
                    furthest = player;
                }
            }
            if (furthest != null && this.fight.random().nextBoolean()) {
                return furthest;
            }
        }
        return target;
    }

    private boolean tryBody(LivingEntity target, @Nullable KingDecree decree, long now) {
        KingEntity boss = this.boss();
        double distance = boss.position().distanceTo(target.position());
        boolean perched = !boss.isFlying() && !boss.hasPath();
        if (decree == KingDecree.APPROACH || decree == KingDecree.COME_NO_CLOSER || decree == KingDecree.KNEEL) {
            if (decree == KingDecree.APPROACH && perched && this.cooled("stomp", now)) {
                return this.tryStart(new BodyAttacks.Stomp(this.fight, target), "stomp", 6.0D);
            }
            if (!perched && this.fight.running().stream().noneMatch(a -> a instanceof BodyAttacks.Perch)) {
                return this.start(new BodyAttacks.Perch(this.fight, target));
            }
            return false;
        }
        if (decree == KingDecree.THE_LINE) {
            return this.cooled("charge", now) && this.tryStart(new BodyAttacks.Charge(this.fight, target), "charge", 10.0D);
        }
        if (decree == KingDecree.HOLD_YOUR_GROUND) {
            return false;
        }
        if (!perched || distance > TOO_FAR || boss.distanceTo(target) > TOO_FAR || Math.abs(target.getY() - boss.getY()) > 8.0D) {
            return this.cooled("perch", now) && this.tryStart(new BodyAttacks.Perch(this.fight, target), "perch", 1.0D);
        }
        RandomSource random = this.fight.random();
        if (distance < TOO_CLOSE + 5.0D && this.cooled("stomp", now) && random.nextInt(boss.stage() >= 2 && this.fight.read().hugging(target) ? 2 : 3) == 0) {
            return this.tryStart(new BodyAttacks.Stomp(this.fight, target), "stomp", 7.0D);
        }
        int stage = boss.stage();
        if (stage >= 3 && this.cooled("grid", now) && random.nextInt(4) == 0) {
            return this.tryStart(new BodyAttacks.Grid(this.fight, target), "grid", 16.0D);
        }
        if (stage >= 2 && this.cooled("dive", now) && random.nextInt(5) == 0) {
            return this.tryStart(new BodyAttacks.Dive(this.fight, target), "dive", 15.0D);
        }
        if (this.cooled("charge", now) && random.nextInt(6) == 0) {
            return this.tryStart(new BodyAttacks.Charge(this.fight, target), "charge", 12.0D);
        }
        if (this.cooled("edict", now) && !boss.broken(KingHead.FIRE) && !this.fight.busy(KingTrack.FIRE) && random.nextInt(6) == 0) {
            return this.tryStart(new BodyAttacks.Edict(this.fight, target), "edict", 12.0D);
        }
        if (distance < TOO_CLOSE && this.cooled("perch", now)) {
            return this.tryStart(new BodyAttacks.Perch(this.fight, target), "perch", 3.0D);
        }
        if (this.cooled("perch", now) && random.nextInt(40) == 0) {
            return this.tryStart(new BodyAttacks.Perch(this.fight, target), "perch", 6.0D);
        }
        return false;
    }

    @Nullable
    private KingAttack headAttack(KingHead head, LivingEntity target, @Nullable KingDecree decree, long now) {
        List<Option> options = this.options;
        options.clear();
        double distance = this.boss().distanceTo(target);
        if (decree != null) {
            switch (decree) {
                case COME_NO_CLOSER -> {
                    KingLaw law = this.fight.law();
                    if (!law.tested()) {
                        options.add(new Option("barrage", 8.0D, 1, () -> new HeadAttacks.Barrage(this.fight, target)));
                        KingAttack first = this.pick(options, now);
                        if (first != null || head != KingHead.CROWN) {
                            if (first != null) {
                                law.test();
                            }
                            return first;
                        }
                        law.test();
                    }
                    if (head == KingHead.CROWN) {
                        options.add(new Option("thunder", 4.0D, 3, () -> new HeadAttacks.ChainThunder(this.fight, target)));
                    } else {
                        options.add(new Option("shot_" + head, 3.0D, 2, () -> new HeadAttacks.Shot(this.fight, target, head)));
                    }
                }
                case APPROACH -> options.add(new Option("bite_" + head, 1.6D, 3, () -> new HeadAttacks.Bite(this.fight, target, head)));
                case HOLD_YOUR_GROUND -> {
                    if (head == KingHead.ICE) {
                        options.add(new Option("frost", 3.0D, 3, () -> new HeadAttacks.FrostWrit(this.fight, target)));
                    }
                    if (head == KingHead.CROWN) {
                        options.add(new Option("thunder", 3.0D, 3, () -> new HeadAttacks.ChainThunder(this.fight, target)));
                    }
                }
                case KNEEL -> {
                }
                case THE_LINE -> {
                    if (!this.cooled("charge", now) && head != KingHead.CROWN) {
                        options.add(new Option("shot_" + head, 5.0D, 1, () -> new HeadAttacks.Shot(this.fight, target, head)));
                    }
                }
            }
            return this.pick(options, now);
        }
        boolean near = distance < 30.0D;
        KingRead read = this.fight.read();
        boolean reads = this.boss().stage() >= 2;
        boolean backing = reads && read.backpedalling(target);
        boolean strafing = reads && read.strafing(target) != 0;
        boolean camping = reads && read.camping(target);
        boolean jumping = reads && read.jumping(target);
        switch (head) {
            case FIRE -> {
                if (HeadAttacks.Burn.hiding(this.fight.level(), target)) {
                    options.add(new Option("burn", 8.0D, 6, () -> new HeadAttacks.Burn(this.fight, target)));
                }
                if (near) {
                    options.add(new Option("bite_" + head, 2.5D, 2, () -> new HeadAttacks.Bite(this.fight, target, head)));
                }
                options.add(new Option("shot_" + head, 4.0D, strafing ? 4 : 2, () -> new HeadAttacks.Shot(this.fight, target, head)));
            }
            case ICE -> {
                if (distance > 14.0D || backing || strafing) {
                    options.add(new Option("wall", 9.0D, backing ? 9 : strafing ? 6 : 3, () -> new HeadAttacks.IceWall(this.fight, target)));
                }
                options.add(new Option("frost", 5.0D, 3, () -> new HeadAttacks.FrostWrit(this.fight, target)));
                if (near) {
                    options.add(new Option("bite_" + head, 2.5D, 2, () -> new HeadAttacks.Bite(this.fight, target, head)));
                }
                options.add(new Option("shot_" + head, 4.0D, 1, () -> new HeadAttacks.Shot(this.fight, target, head)));
            }
            case CROWN -> {
                int stage = this.boss().stage();
                options.add(new Option("cloud", stage >= 3 ? 4.0D : 6.0D, stage >= 2 ? (camping ? 8 : 4) : 0, () -> new HeadAttacks.CloudStrike(this.fight, target)));
                options.add(new Option("thunder", 5.0D, camping || jumping ? 6 : 3, () -> new HeadAttacks.ChainThunder(this.fight, target)));
                if (near) {
                    options.add(new Option("bite_" + head, 2.5D, 2, () -> new HeadAttacks.Bite(this.fight, target, head)));
                }
                if (this.boss().broken(KingHead.FIRE)) {
                    for (Player player : this.fight.players()) {
                        if (HeadAttacks.Burn.hiding(this.fight.level(), player)) {
                            options.add(new Option("cloud", 3.0D, 6, () -> new HeadAttacks.CloudStrike(this.fight, player)));
                        }
                    }
                }
            }
        }
        if (this.fight.headsActing() == 0 && distance > 12.0D) {
            options.add(new Option("barrage", 10.0D, camping ? 4 : 2, () -> new HeadAttacks.Barrage(this.fight, target)));
        }
        return this.pick(options, now);
    }

    @Nullable
    private KingAttack pick(List<Option> options, long now) {
        options.removeIf(option -> option.weight() <= 0 || !this.cooled(option.key(), now) || !this.fitsNow(option, now));
        int total = 0;
        for (Option option : options) {
            total += option.weight();
        }
        if (total <= 0) {
            options.clear();
            return null;
        }
        int roll = this.fight.random().nextInt(total);
        for (Option option : options) {
            roll -= option.weight();
            if (roll < 0) {
                KingAttack attack = option.build();
                options.clear();
                if (!this.fight.canWarnAt(attack.firstWarning(now))) {
                    this.ready.merge(option.key(), now + CROWDED_RETRY_TICKS, Math::max);
                    return null;
                }
                this.cool(option.key(), option.cooldown());
                return attack;
            }
        }
        return null;
    }

    private boolean tryStart(KingAttack attack, String key, double cooldown) {
        if (!attack.fits()) {
            this.ready.merge(key, this.fight.now() + UNFIT_RETRY_TICKS, Math::max);
            return false;
        }
        if (attack.dangerous() && !this.fight.canWarnAt(attack.firstWarning(this.fight.now()))) {
            return false;
        }
        this.cool(key, cooldown);
        this.fight.start(attack);
        return true;
    }

    private boolean start(KingAttack attack) {
        if (!attack.fits()) {
            return false;
        }
        this.fight.start(attack);
        return true;
    }

    public boolean speak(KingDecree decree, LivingEntity target) {
        if (this.fight.law().active() != null || this.fight.busy(KingTrack.CROWN)) {
            return false;
        }
        return this.start(new BodyAttacks.Speak(this.fight, target, decree));
    }

    void answer(Player breaker) {
        this.start(new HeadAttacks.Answer(this.fight, breaker));
    }

    void gust(long downAt) {
        this.fight.cancel(attack -> attack.uses(KingTrack.BODY) && attack.interruptible());
        this.start(new BodyAttacks.Gust(this.fight, downAt));
    }

    void gloat(Player over) {
        this.fight.cancel(attack -> attack.uses(KingTrack.BODY) && attack.interruptible() && !(attack instanceof BodyAttacks.Perch));
        if (!this.fight.busy(KingTrack.BODY)) {
            this.start(new BodyAttacks.Gloat(this.fight, over));
        }
    }

    void verdict(KingDecree decree, Player named) {
        if (this.boss().isDeadOrDying()) {
            return;
        }
        switch (decree) {
            case KNEEL -> {
                this.fight.cancel(attack -> attack.interruptible() && !(attack instanceof BodyAttacks.Perch));
                this.start(new BodyAttacks.CourtBow(this.fight, named));
            }
            case APPROACH -> {
                this.fight.cancel(attack -> attack.interruptible() && !(attack instanceof BodyAttacks.Perch));
                this.start(new BodyAttacks.Audience(this.fight, named));
            }
            case HOLD_YOUR_GROUND -> {
                this.fight.court().steadfast(named);
                this.fight.effects().sound(AntarchySoundEvents.KING_SUCCESS.get(), named.position(), 3.0F, 1.2F);
            }
            case COME_NO_CLOSER, THE_LINE -> this.gloat(named);
        }
    }

    void convene() {
        this.start(new BodyAttacks.Convene(this.fight));
    }

    void rise(Vec3 spot) {
        this.fight.cancel(attack -> true);
        this.start(new BodyAttacks.Rise(this.fight, spot));
    }

    private static final class Option {
        private final String key;
        private final double cooldown;
        private final int weight;
        private final Supplier<KingAttack> factory;
        @Nullable
        private KingAttack built;

        Option(String key, double cooldown, int weight, Supplier<KingAttack> factory) {
            this.key = key;
            this.cooldown = cooldown;
            this.weight = weight;
            this.factory = factory;
        }

        String key() {
            return this.key;
        }

        double cooldown() {
            return this.cooldown;
        }

        int weight() {
            return this.weight;
        }

        KingAttack build() {
            if (this.built == null) {
                this.built = this.factory.get();
            }
            return this.built;
        }
    }
}
