package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.anthology.boss.MotionPath;
import java.util.Comparator;
import java.util.function.DoubleConsumer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class KingLaws {
    static final double REACH = 20.0D;
    private static final double FLIES = 0.65D;
    private static final double CLEAR_OF_HEADS = 7.0D;
    private static final int TRIES = 80;
    private static final int[] PASSES = {4, 5, 5};
    private static final int LAST_PASSES = 99;
    private static final float DRAGGED = 8.0F / 150.0F;
    private static final float STRUCK = 3.0F / 150.0F;
    private static final double FLARES_FROM = 1.0D;
    private static final double[] BANNER_AWAY = {17.0D, 21.0D, 24.0D};
    private static final double BANNER_SPREAD = 5.0D;
    private static final double[] FLARES_APART = {2.7D, 2.3D, 2.0D};
    private static final double[] FIRE_SHOTS_APART = {2.3D, 2.0D, 1.6D};
    private static final double[] FROST_APART = {2.5D, 2.2D, 1.9D};
    private static final double[] HOLD_SHOTS_APART = {3.3D, 2.8D, 2.3D};
    private static final double[] PASSES_APART = {1.85D, 1.6D, 1.35D};
    private static final double LAST_PASSES_APART = 1.3D;
    private static final double FLARE_SPEED = 10.0D;
    private static final double FLARE_CLEAR = 7.0D;
    private static final double FLARE_REACH = 31.0D;
    private static final double GUST_REACH = 34.0D;
    private static final double GUST = 1.3D;

    private final KingFight fight;
    @Nullable
    private KingBannerEntity banner;
    @Nullable
    private KingHazard law;
    private boolean last;
    private boolean ignored;

    KingLaws(KingFight fight) {
        this.fight = fight;
    }

    private KingEntity boss() {
        return this.fight.boss();
    }

    boolean last() {
        return this.last;
    }

    boolean ignored() {
        return this.ignored;
    }

    private boolean standing() {
        return this.banner != null && this.banner.standing();
    }

    private boolean takenFromHim() {
        return this.banner != null && this.banner.loose();
    }

    void tick(long now) {
        if (this.banner != null && this.banner.isRemoved()) {
            this.banner = null;
        }
    }

    void knock(Player player) {
        if (this.banner != null) {
            this.banner.knock(player);
        }
    }

    void cancel() {
        if (this.banner != null) {
            this.banner.crumble();
            this.banner = null;
        }
        this.law = null;
        this.last = false;
        this.boss().heads().decree(null);
        this.boss().finish(false);
    }

    boolean reaches(KingDecree decree, Vec3 at) {
        if (decree == KingDecree.APPROACH || decree == KingDecree.COME_NO_CLOSER) {
            return true;
        }
        boolean down = this.boss().getY() < this.fight.place().middle().y + 2.0D || !this.fight.place().onTree() && !this.boss().isFlying();
        return (decree != KingDecree.HOLD_YOUR_GROUND || down)
                && this.fight.heads().stream().anyMatch(head -> KingFight.apart(this.fight.mouth(head), at) < REACH);
    }

    void speak(KingScript script, KingDecree decree, boolean last) {
        this.last = last;
        this.ignored = false;
        this.fight.flow().body().flyTo(script, decree == KingDecree.KNEEL ? this.fight.place().perchBy(this.boss().position()) : this.fight.place().nextPerch(), 1.5D);
        script.then(() -> {
            this.fight.play(KingMove.SPEAK, 1.1D);
            this.fight.effects().sound(AntarchySoundEvents.KING_DECREE_CAST.get(), this.fight.mouth(KingHead.CROWN), 5.0F, 1.0F);
        }).hold(0.3D).then(() -> {
            this.fight.effects().sound(AntarchySoundEvents.KING_DECREE.get(), this.fight.mouth(KingHead.CROWN), 6.0F, 1.0F);
            this.fight.effects().roar();
            this.boss().heads().decree(decree.title());
        }).hold(0.55D).then(() -> {
            Vec3 spot = this.bannerSpot(decree);
            float yaw = (float) -Math.toDegrees(KingFight.angleTo(spot, this.boss().position()));
            this.banner = KingBannerEntity.hurl(this.fight, decree, this.fight.mouth(KingHead.CROWN), spot, yaw, this.fight.tick(FLIES));
            this.fight.leave(this.banner);
        }).hold(FLIES + 0.05D).then(() -> {
            KingHead head = decree.caster();
            if (this.banner != null) {
                this.fight.effects().burst(head, this.banner.position().add(0.0D, 0.4D, 0.0D), 1.3D);
                this.fight.effects().shake(0.4F, 10);
            }
            this.rule(script, decree);
        }).then(() -> this.after(script, decree));
    }

    private Vec3 bannerSpot(KingDecree decree) {
        RandomSource random = this.fight.random();
        Vec3 from = this.fight.aim();
        for (int i = 0; i < TRIES; i++) {
            double away = this.byAct(BANNER_AWAY) + random.nextDouble() * BANNER_SPREAD;
            Vec3 at = from.add(KingFight.heading(random.nextDouble() * Math.PI * 2.0D).scale(away));
            if (this.fight.place().courtOr(from).out(at) < KingCourt.HALF - 10.0D
                    && this.fight.heads().stream().allMatch(head -> KingFight.apart(this.fight.mouth(head), at) > CLEAR_OF_HEADS)) {
                return this.fight.ground(at);
            }
        }
        return this.fight.ground(this.fight.place().middle());
    }

    private void rule(KingScript script, KingDecree decree) {
        if (this.banner == null) {
            return;
        }
        Vec3 at = this.banner.position();
        switch (decree) {
            case APPROACH -> {
                this.law = this.fight.hazard(new KingHazard.Shaped(this.fight, KingHit.FIRE, at, new KingShape.Fire()));
                DoubleConsumer flares = every(FLARES_FROM, this.byAct(FLARES_APART), () -> this.flare(at));
                DoubleConsumer shots = every(1.8D, this.byAct(FIRE_SHOTS_APART), () -> this.shot(0.0D, 1.0D));
                this.whileStanding(script, 15.0D, age -> {
                    flares.accept(age);
                    shots.accept(age);
                });
            }
            case COME_NO_CLOSER -> {
                double[] lane = {KingFight.angleTo(at, this.fight.aim())};
                double turn = this.fight.random().nextBoolean() ? 0.24D : -0.24D;
                this.whileStanding(script, 17.0D, every(0.0D, this.byAct(FROST_APART), () -> {
                    double third = Math.PI * 2.0D / 3.0D;
                    this.fight.hazard(new KingHazard.Shaped(this.fight, KingHit.FROST, at, new KingShape.Ring(KingHead.ICE, 0.0D, 7.0D, 31.0D, true, lane[0], lane[0] + third, lane[0] + 2.0D * third)));
                    this.fight.effects().sound(AntarchySoundEvents.KING_ICE_SPIKES.get(), at, 3.0F, 0.9F + this.fight.random().nextFloat() * 0.2F);
                    lane[0] += turn;
                }));
            }
            case HOLD_YOUR_GROUND -> {
                this.law = this.fight.hazard(new KingHazard.Charge(this.fight));
                this.whileStanding(script, 17.0D, every(2.4D, this.byAct(HOLD_SHOTS_APART), () -> this.shot(0.0D, 1.0D)));
            }
            case KNEEL -> this.passes(script, this.last ? LAST_PASSES : PASSES[Math.clamp(this.boss().stage(), 1, PASSES.length) - 1]);
        }
    }

    private double byAct(double[] values) {
        return values[Math.clamp(this.boss().stage(), 1, values.length) - 1];
    }

    private void passes(KingScript script, int left) {
        if (left <= 0 || !this.standing()) {
            return;
        }
        this.fight.pickTarget();
        this.fight.flow().body().pass(script);
        script.hold(this.last ? LAST_PASSES_APART : this.byAct(PASSES_APART)).then(() -> this.passes(script, left - 1));
    }

    private void whileStanding(KingScript script, double most, DoubleConsumer everyTick) {
        double start = this.fight.seconds();
        script.until(() -> {
            double age = this.fight.seconds() - start;
            if (!this.standing() || age >= most) {
                return true;
            }
            everyTick.accept(age);
            return false;
        });
    }

    private static DoubleConsumer every(double first, double apart, Runnable action) {
        double[] next = {first};
        return age -> {
            if (age >= next[0]) {
                next[0] += apart;
                action.run();
            }
        };
    }

    private void flare(Vec3 at) {
        if (this.fight.players().stream().anyMatch(player -> KingFight.apart(player.position(), at) < FLARE_CLEAR)) {
            return;
        }
        this.fight.flow().beams().ring(KingHead.FIRE, at, 0.0D, FLARE_SPEED, FLARE_REACH, KingHit.RING);
        this.fight.effects().burst(KingHead.FIRE, at.add(0.0D, 0.5D, 0.0D), 1.2D);
    }

    private void shot(double lead, double pace) {
        KingHead head = this.fight.anyHead();
        this.fight.play(KingMove.shoot(head), pace);
        this.fight.side().hold(KingMove.WHIP / pace).then(() -> {
            if (this.standing() || this.takenFromHim()) {
                this.fight.flow().shoot(head, lead, false);
            }
        });
    }

    private void after(KingScript script, KingDecree decree) {
        if (this.law != null) {
            this.fight.stop(this.law);
            this.law = null;
        }
        if (this.banner == null || this.standing()) {
            this.ignored = this.standing();
            this.over(script);
            return;
        }
        this.fight.effects().sound(AntarchySoundEvents.KING_ROAR.get(), this.boss().position(), 5.0F, 1.05F);
        this.fight.flow().body().flyTo(script, this.fight.place().perchBy(this.fight.aim()), 1.5D);
        script.then(() -> this.hunt(script)).then(() -> {
            if (this.banner != null && this.banner.planted()) {
                this.obey(script, decree);
            } else {
                this.over(script);
            }
        });
    }

    private void over(KingScript script) {
        if (this.banner != null) {
            this.banner.crumble();
            this.banner = null;
        }
        this.boss().heads().decree(null);
        this.last = false;
        this.fight.effects().sound(AntarchySoundEvents.KING_SUCCESS.get(), this.boss().position(), 3.0F, 0.8F);
        script.hold(0.9D);
    }

    private void hunt(KingScript script) {
        if (!this.takenFromHim()) {
            return;
        }
        KingHead near = this.fight.mouthNear(6.0D);
        if (near != null) {
            this.fight.flow().body().bite(script, near);
        } else {
            double pace = this.fight.pace();
            KingHead head = this.fight.anyHead();
            this.fight.play(KingMove.shoot(head), pace);
            script.hold(KingMove.WHIP / pace).then(() -> {
                if (this.takenFromHim()) {
                    this.fight.flow().shoot(head, 0.8D, false);
                    if (this.boss().stage() >= KingFight.LAST_ACT) {
                        this.fight.heads().stream().filter(other -> other != head).findFirst().ifPresent(other -> this.fight.flow().shoot(other, 0.0D, false));
                    }
                }
            });
            double[] left = {1.0D};
            script.until(() -> !this.takenFromHim() || (left[0] -= 1.0D / KingFight.TICKS) <= 0.0D);
        }
        script.then(() -> this.hunt(script));
    }

    private void obey(KingScript script, KingDecree decree) {
        Vec3 at = this.banner.position();
        this.fight.effects().sound(AntarchySoundEvents.KING_JUDGEMENT.get(), at, 6.0F, 1.2F);
        this.fight.effects().burst(decree.caster(), at.add(0.0D, 0.5D, 0.0D), 1.8D);
        this.fight.effects().shake(0.6F, 12);
        this.boss().stopPath();
        this.fight.stand();
        switch (decree) {
            case KNEEL -> this.kneel(script, at);
            case APPROACH -> this.drag(script, at);
            case COME_NO_CLOSER -> this.freeze(script, at);
            case HOLD_YOUR_GROUND -> this.hold(script, at);
        }
    }

    private void show(Vec3 at, KingShape shape) {
        this.law = this.fight.hazard(new KingHazard.Shaped(this.fight, KingHit.FROST, at, shape));
    }

    private Vec3 headsAt(Vec3 banner, Vec3 way, double off, double side) {
        Vec3 at = KingFight.spot(banner, way, -off, -side);
        return this.fight.place().onTree() ? new Vec3(at.x, this.fight.place().middle().y, at.z) : this.boss().footing(at);
    }

    private void kneel(KingScript script, Vec3 at) {
        Vec3 way = KingFight.flat(this.boss().position(), at);
        this.boss().setFlying(false);
        this.show(at, new KingShape.Chains(1.2D));
        this.fight.turn(Math.atan2(way.x, way.z), 0.6D);
        this.fight.glide(this.headsAt(at, way, 24.0D, 0.0D), 0.75D, 5.0D, MotionPath.Ease.SMOOTH);
        script.hold(0.75D).then(() -> this.fight.play(KingMove.KNEEL)).hold(0.48D).then(() -> {
            this.fight.flow().body().boom(at, 8.0D, 0.7F);
            if (this.last) {
                this.boss().finish(true);
                this.fight.side().until(() -> {
                    this.boss().open(KingOpening.ALL, this.fight.tick(1.0D));
                    return false;
                });
                script.until(() -> false);
                return;
            }
            this.open(script, KingOpening.ALL, 5.0D);
            script.then(() -> this.getUp(script)).then(() -> this.boss().lawful(DRAGGED, null));
        });
    }

    private void drag(KingScript script, Vec3 at) {
        Vec3 way = KingFight.flat(this.boss().position(), at);
        Vec3 down = this.headsAt(at, way, 24.0D, 0.0D);
        this.boss().setFlying(false);
        this.show(at, new KingShape.Chains(1.1D));
        this.fight.effects().sound(AntarchySoundEvents.KING_HURT.get(), this.boss().position(), 5.0F, 0.8F);
        this.fight.play(KingMove.DRAGGED, 0.7D);
        this.fight.turn(Math.atan2(way.x, way.z), 0.6D);
        this.fight.glide(down, 0.85D, 12.0D, MotionPath.Ease.IN);
        script.hold(0.85D).then(() -> {
            this.fight.flow().body().boom(down, 12.0D, 1.0F);
            this.fight.flow().body().boom(at, 6.0D, 0.5F);
            this.open(script, KingOpening.ALL, 5.0D);
            script.then(() -> this.getUp(script)).then(() -> this.boss().lawful(DRAGGED, null));
        });
    }

    private void freeze(KingScript script, Vec3 at) {
        KingHead head = this.fight.heads().stream().filter(side -> side != KingHead.CROWN).min(Comparator.comparingDouble(side -> this.boss().heads().health(side))).orElse(KingHead.CROWN);
        this.show(at, new KingShape.Frost());
        this.fight.effects().sound(AntarchySoundEvents.KING_ICE_SPIKES.get(), at, 5.0F, 0.7F);
        script.hold(0.35D).then(() -> {
            Vec3 way = KingFight.flat(this.boss().position(), at);
            this.boss().setFlying(true);
            this.fight.turn(Math.atan2(way.x, way.z), 0.5D);
            this.fight.effects().sound(AntarchySoundEvents.KING_ROAR.get(), this.boss().position(), 5.0F, 1.2F);
            this.fight.glide(this.headsAt(at, way, 22.5D, head.mouthOut() * 1.2D), 0.8D, 6.0D, MotionPath.Ease.SMOOTH);
        }).hold(0.8D).then(() -> {
            this.boss().setFlying(false);
            this.fight.play(KingMove.stuck(head));
        }).hold(0.43D).then(() -> {
            this.fight.effects().sound(AntarchySoundEvents.KING_BITE.get(), at, 4.0F, 1.0F);
            this.fight.effects().sound(BlockSounds.vanilla("block.glass.break"), at, 5.0F, 0.7F);
            this.fight.effects().burst(KingHead.ICE, at.add(0.0D, 2.0D, 0.0D), 2.0D);
            this.fight.effects().shake(0.6F, 10);
            this.open(script, KingOpening.of(head), 5.2D);
            script.then(() -> {
                this.fight.effects().burst(KingHead.ICE, at.add(0.0D, 2.0D, 0.0D), 2.0D);
                this.getUp(script);
            }).then(() -> this.boss().lawful(DRAGGED, head));
        });
    }

    private void hold(KingScript script, Vec3 at) {
        Vec3 boss = this.boss().position();
        this.show(boss, new KingShape.Cage());
        this.fight.hazard(new KingHazard.Shaped(this.fight, KingHit.FROST, at, new KingShape.Chains(0.7D)));
        script.hold(0.5D);
        for (int i = 0; i < 3; i++) {
            boolean third = i == 2;
            script.then(() -> this.fight.play(KingMove.shoot(this.fight.anyHead()), 0.8D)).hold(0.75D).then(() -> {
                Vec3 side = KingFight.spot(Vec3.ZERO, this.fight.forward(), 0.0D, 4.0D);
                this.fight.effects().bolt(this.fight.ground(this.fight.mouth(KingHead.CROWN)), true);
                this.fight.effects().distantBolt(boss.add(side), false);
                this.fight.effects().distantBolt(boss.subtract(side), false);
                this.fight.effects().shake(0.7F, 10);
                this.fight.effects().sound(AntarchySoundEvents.KING_HURT.get(), boss, 5.0F, 0.9F);
                this.fight.play(KingMove.KNEEL, 1.3D);
                script.hold(0.3D);
                this.open(script, KingOpening.ALL, third ? 2.4D : 1.8D);
                script.then(() -> this.boss().lawful(STRUCK, null));
                if (!third) {
                    script.hold(0.25D);
                }
            });
        }
        script.then(() -> this.getUp(script));
    }

    private void open(KingScript script, KingOpening opening, double seconds) {
        script.then(() -> this.boss().open(opening, this.fight.tick(seconds))).hold(seconds);
    }

    private void getUp(KingScript script) {
        if (this.law != null) {
            this.fight.stop(this.law);
            this.law = null;
        }
        if (this.banner != null) {
            this.banner.crumble();
            this.banner = null;
        }
        this.boss().heads().decree(null);
        this.fight.play(KingMove.GUST, 1.5D);
        this.fight.effects().sound(AntarchySoundEvents.KING_ROAR.get(), this.boss().position(), 5.0F, 1.0F);
        script.hold(0.65D).then(() -> {
            Vec3 at = this.boss().position();
            this.fight.effects().gust();
            this.fight.effects().sound(AntarchySoundEvents.KING_WING_FLAP.get(), at, 6.0F, 0.8F);
            for (LivingEntity foe : this.fight.foes()) {
                if (KingFight.apart(at, foe.position()) < GUST_REACH && Math.abs(foe.getY() - at.y) < 10.0D) {
                    this.boss().shove(foe, KingFight.flat(at, foe.position()).scale(GUST), 0.45D);
                }
            }
        }).hold(0.5D);
    }
}
