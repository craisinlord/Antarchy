package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.craisinlord.anthology.boss.MotionPath;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class KingFlow {
    private static final double[] RESTS = {2.0D, 1.7D, 1.4D};
    private static final double STROLL = 3.6D;
    private static final double STROLL_PACE = 0.3D;
    private static final double STROLLS_FROM = 43.0D;
    private static final double BITES_AT = 6.5D;
    private static final double BITES = 0.6D;
    private static final double FLIES_IN = 32.0D;
    private static final double LONGEST_FLIGHT = 13.0D;
    private static final double SHOT_RANGE = 120.0D;

    private final KingFight fight;
    private final BeamAttacks beams;
    private final StormAttacks storms;
    private final BodyAttacks body;
    private final Deque<Consumer<KingScript>> deck = new ArrayDeque<>();
    @Nullable
    private KingScript script;
    private int deckFor;
    private int lawAct;
    private int lawsSpoken;
    private boolean newAct;
    private boolean arriving;

    KingFlow(KingFight fight) {
        this.fight = fight;
        this.beams = new BeamAttacks(fight);
        this.storms = new StormAttacks(fight);
        this.body = new BodyAttacks(fight);
    }

    BeamAttacks beams() {
        return this.beams;
    }

    BodyAttacks body() {
        return this.body;
    }

    boolean arriving() {
        return this.arriving;
    }

    private KingEntity boss() {
        return this.fight.boss();
    }

    private KingScript fresh() {
        this.fight.cancel();
        this.arriving = false;
        this.script = new KingScript(this.fight.seconds());
        return this.script;
    }

    public void reset() {
        this.script = null;
        this.deck.clear();
        this.deckFor = 0;
        this.lawAct = 0;
        this.lawsSpoken = 0;
        this.newAct = false;
    }

    void restart() {
        this.fight.cancel();
        this.script = null;
    }

    public void nextAct() {
        this.newAct = true;
        this.restart();
    }

    public void cutOff() {
        this.restart();
    }

    public void lastLaw() {
        if (!this.fight.laws().last()) {
            this.restart();
        }
    }

    void tick(double now) {
        if (this.script != null && !this.script.tick(now)) {
            return;
        }
        this.script = this.fresh();
        this.next(this.script);
        this.script.tick(now);
    }

    private void next(KingScript script) {
        if (this.fight.place().leftBehind()) {
            this.arrive(script);
            return;
        }
        KingHead spent = this.spent();
        if (spent != null) {
            this.tear(script, spent);
            return;
        }
        this.comeDown(script);
        if (this.newAct) {
            this.newAct = false;
            script.then(() -> this.enrage(script));
        } else if (this.fight.duel()) {
            this.duel(script);
        } else if (this.boss().atLastLaw()) {
            script.then(() -> this.fight.laws().speak(script, KingDecree.KNEEL, true)).hold(0.3D);
        } else {
            this.round(script);
        }
    }

    @Nullable
    private KingHead spent() {
        if (this.boss().stage() < KingFight.LAST_ACT) {
            return null;
        }
        return this.fight.heads().stream().filter(head -> head != KingHead.CROWN && this.boss().heads().health(head) <= 0.0F).findFirst().orElse(null);
    }

    private void round(KingScript script) {
        boolean two = this.lawAct == this.boss().stage() && this.boss().stage() < KingFight.LAST_ACT;
        script.then(() -> this.pattern(script)).then(() -> this.rest(script));
        if (two) {
            script.then(() -> this.body.flyTo(script, this.fight.place().nextPerch(), 1.8D)).then(() -> this.pattern(script)).then(() -> this.rest(script));
        }
        script.then(() -> this.fight.laws().speak(script, this.nextLaw(), false)).then(() -> {
            if (!this.fight.laws().ignored()) {
                this.rest(script);
            }
        });
    }

    private void duel(KingScript script) {
        script.then(() -> this.pattern(script)).then(() -> this.rest(script))
                .then(() -> this.body.flyTo(script, this.fight.place().nextPerch(), 1.8D))
                .then(() -> this.pattern(script)).then(() -> this.rest(script))
                .then(() -> this.body.flyTo(script, this.fight.place().nextPerch(), 1.8D))
                .then(() -> this.body.pass(script)).then(() -> this.rest(script));
    }

    private void pattern(KingScript script) {
        this.fight.pickTarget();
        KingHead near = this.fight.mouthNear(BITES_AT);
        if (near != null && this.fight.random().nextDouble() < BITES) {
            this.body.bite(script, near);
        }
        int stage = this.boss().stage();
        int heads = this.fight.heads().size();
        int deck = stage * 10 + heads;
        if (this.deckFor != deck || this.deck.isEmpty()) {
            this.deckFor = deck;
            this.deck.clear();
            this.deck.addAll(this.deal(stage, heads));
        }
        Consumer<KingScript> attack = this.deck.removeFirst();
        script.then(() -> attack.accept(script));
    }

    private List<Consumer<KingScript>> deal(int stage, int heads) {
        if (stage <= 1) {
            return List.of(script -> this.beams.march(script, 2), script -> this.storms.chain(script, 1), script -> this.beams.cross(script, 2),
                    script -> this.storms.cover(script, 2), script -> this.storms.volley(script, 4), this.beams::gate);
        }
        if (stage == 2) {
            return List.of(script -> this.body.slam(script, 2), script -> this.beams.cross(script, 2), script -> this.storms.chain(script, 1),
                    script -> this.storms.cover(script, 2), script -> this.beams.sweep(script, 2), script -> this.beams.march(script, 3));
        }
        return switch (heads) {
            case 3 -> List.of(this.storms::wheel, script -> this.beams.march(script, 3), script -> this.body.slam(script, 2), this.beams::gate,
                    script -> this.storms.chain(script, 2), script -> this.beams.cross(script, 2));
            case 2 -> List.of(script -> this.body.slam(script, 2), script -> this.storms.chain(script, 2), script -> this.beams.sweep(script, 2),
                    this.storms::ranks, script -> this.beams.cross(script, 2));
            default -> List.of(this.storms::wheel, this.storms::ranks, script -> this.storms.chain(script, 2), script -> this.body.slam(script, 3));
        };
    }

    private KingDecree nextLaw() {
        int stage = this.boss().stage();
        if (this.lawAct != stage) {
            this.lawAct = stage;
            this.lawsSpoken = 0;
        }
        List<KingDecree> laws = new ArrayList<>(switch (stage) {
            case 1 -> List.of(KingDecree.APPROACH, KingDecree.KNEEL, KingDecree.COME_NO_CLOSER);
            case 2 -> List.of(KingDecree.HOLD_YOUR_GROUND, KingDecree.APPROACH, KingDecree.KNEEL, KingDecree.COME_NO_CLOSER);
            default -> List.of(KingDecree.COME_NO_CLOSER, KingDecree.APPROACH, KingDecree.KNEEL, KingDecree.HOLD_YOUR_GROUND);
        });
        laws.removeIf(law -> !law.inForce(this.boss()));
        return laws.get(this.lawsSpoken++ % laws.size());
    }

    private void rest(KingScript script) {
        double rests = RESTS[Mth.clamp(this.boss().stage(), 1, RESTS.length) - 1];
        double walks = Math.min(2.0D, rests * 0.7D);
        Vec3 at = this.boss().position();
        boolean rival = this.fight.rival();
        if (rival) {
            this.fight.turn(KingFight.angleTo(at, this.fight.place().faces()), 0.5D);
        }
        if (rival || KingFight.apart(at, this.fight.place().middle()) < STROLLS_FROM) {
            script.hold(rests * 0.5D).then(() -> this.snap(script)).hold(rests * 0.5D);
            return;
        }
        Vec3 to = at.add(KingFight.flat(at, this.fight.place().middle()).scale(STROLL * walks));
        this.boss().startMove(KingTrack.BODY, KingMove.WALK, this.fight.now(), (float) STROLL_PACE);
        this.fight.glide(this.fight.place().onTree() ? to : this.boss().footing(to), walks, 0.0D, MotionPath.Ease.LINEAR);
        script.hold(walks).then(this.fight::stand).then(() -> this.snap(script)).hold(rests - walks);
    }

    private void snap(KingScript script) {
        KingHead near = this.fight.mouthNear(BITES_AT);
        if (near != null) {
            this.body.bite(script, near);
        }
    }

    private void comeDown(KingScript script) {
        Vec3 at = this.boss().position();
        Vec3 floor = this.fight.place().onTree() ? this.fight.ground(at) : this.boss().footing(at);
        if (!this.boss().isFlying() && Math.abs(at.y - floor.y) < 1.5D) {
            return;
        }
        Vec3 perch = this.fight.place().perchBy(at);
        this.boss().setFlying(true);
        double takes = Mth.clamp(at.distanceTo(perch) / FLIES_IN, 0.6D, 2.0D);
        this.fight.turn(KingFight.angleTo(perch, this.fight.place().faces()), takes);
        this.fight.glide(perch, takes, 2.0D, MotionPath.Ease.SMOOTH);
        script.hold(takes + 0.05D).then(this.body::alight);
    }

    private void arrive(KingScript script) {
        KingPlace place = this.fight.place();
        this.arriving = true;
        place.take(this.fight.aim());
        place.gather();
        Vec3 from = this.boss().position();
        Vec3 perch = place.perchBy(from);
        List<Vec3> way = new ArrayList<>(place.onTree() ? this.fight.tree().around(from, perch) : List.of(from.lerp(perch, 0.5D).add(0.0D, 9.0D, 0.0D), perch));
        double length = 0.0D;
        Vec3 last = from;
        for (Vec3 point : way) {
            length += point.distanceTo(last);
            last = point;
        }
        double takes = Mth.clamp(length / FLIES_IN, 1.5D, LONGEST_FLIGHT);
        this.boss().setFlying(true);
        this.boss().followPath(new Glide(this.fight.now(), from, this.fight.velocity()).along(way, 0.0D, takes * KingFight.TICKS).build());
        script.during(takes, share -> {
            Vec3 pace = this.fight.velocity();
            boolean there = share > 0.75D;
            if (there || pace.horizontalDistance() > 0.15D) {
                this.boss().turnTo(there ? KingFight.angleTo(this.boss().position(), place.faces()) : Math.atan2(pace.x, pace.z), 8.0F);
            }
        }).then(() -> {
            this.boss().setFlying(false);
            this.fight.play(KingMove.LAND);
            this.body.boom(this.boss().position(), 10.0D, 0.8F);
            this.fight.turn(KingFight.angleTo(this.boss().position(), place.faces()), 0.4D);
        }).until(place::someoneArrived).hold(0.8D).then(() -> this.roar(1.0F)).hold(2.4D);
    }

    private void roar(float pitch) {
        this.fight.play(KingMove.ENRAGE);
        this.fight.side().hold(0.68D).then(() -> {
            this.fight.effects().sound(AntarchySoundEvents.KING_ROAR.get(), this.fight.mouth(KingHead.CROWN), 8.0F, pitch);
            this.fight.effects().roar();
            this.fight.effects().shake(0.8F, 24);
        });
    }

    private void enrage(KingScript script) {
        this.deck.clear();
        this.roar(0.8F);
        script.hold(0.68D).then(() -> this.fight.heads().forEach(head -> this.fight.effects().burst(head, this.fight.mouth(head), 1.6D))).hold(1.7D);
    }

    private void tear(KingScript script, KingHead head) {
        this.deck.clear();
        this.fight.play(head == KingHead.FIRE ? KingMove.CUT_LEFT : KingMove.CUT_RIGHT);
        this.fight.tearOff(head);
        script.hold(1.1D).then(() -> {
            this.fight.effects().sound(AntarchySoundEvents.KING_ROAR.get(), this.fight.mouth(KingHead.CROWN), 6.0F, 0.85F);
            this.fight.effects().roar();
        }).hold(0.95D);
    }

    void shoot(KingHead head, double lead, boolean patch) {
        if (this.boss().broken(head)) {
            return;
        }
        List<LivingEntity> foes = this.fight.foes().stream().filter(foe -> foe.distanceToSqr(this.boss()) < SHOT_RANGE * SHOT_RANGE).toList();
        if (!foes.isEmpty()) {
            this.fight.hazard(KingHazard.Shot.at(this.fight, head, foes.get(this.fight.random().nextInt(foes.size())), lead, patch));
        }
    }
}
