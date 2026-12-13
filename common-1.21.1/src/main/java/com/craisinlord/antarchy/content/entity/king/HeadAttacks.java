package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class HeadAttacks {
    static final double SHOT_RADIUS = 2.2D;
    static final double FAIR_PACE = 1.1D;
    private static final double MOST_LEAD = 4.0D;
    private static final double FAVOURITE_SHIFT = 2.5D;
    private static final double DODGE_SEEN = 6.0D;
    private static final double TRAIL_STEP = 0.1D;

    private HeadAttacks() {
    }

    static double fairPace(KingFight fight) {
        return Math.min(fight.speed(), FAIR_PACE);
    }

    static Vec3 aimFor(KingAttack attack, KingHead head, @Nullable LivingEntity target, double seconds) {
        if (target == null) {
            return attack.aim();
        }
        KingFight fight = attack.fight;
        KingRead read = fight.read();
        Vec3 at = switch (head) {
            case FIRE -> {
                Vec3 lead = read.lead(target, attack.span(seconds), MOST_LEAD);
                int favourite = read.favourite(target);
                if (favourite != 0) {
                    Vec3 way = KingFight.flat(fight.boss().position(), target.position());
                    lead = lead.add(new Vec3(-way.z, 0.0D, way.x).scale(favourite * FAVOURITE_SHIFT));
                }
                yield lead;
            }
            case CROWN -> read.landing(target);
            case ICE -> target.position();
        };
        return attack.ground(at);
    }

    abstract static class Single extends KingAttack {
        protected final KingHead head;

        Single(KingFight fight, @Nullable LivingEntity target, KingHead head) {
            super(fight, target);
            this.head = head;
        }

        @Override
        Set<KingTrack> tracks() {
            return tracks(KingTrack.of(this.head));
        }

        @Override
        KingHead head() {
            return this.head;
        }

        @Override
        boolean fits() {
            return super.fits() && !this.boss.broken(this.head);
        }

        @Override
        protected void stop() {
            this.boss.endMove(KingTrack.of(this.head));
        }
    }

    static final class Bite extends Single {
        private static final double SNAP_AT = 1.25D;
        private static final double REACH = 32.0D;
        private static final double RADIUS = 2.6D;

        Bite(KingFight fight, LivingEntity target, KingHead head) {
            super(fight, target, head);
        }

        @Override
        protected double pace() {
            return fairPace(this.fight);
        }

        @Override
        double warning() {
            return SNAP_AT;
        }

        @Override
        boolean fits() {
            return super.fits() && this.boss.distanceTo(this.target) < REACH && Math.abs(this.target.getY() - this.boss.getY()) < 10.0D;
        }

        @Override
        protected void script() {
            Vec3 at = this.aim();
            this.face(at);
            this.play(KingTrack.of(this.head), KingMove.BITE, SNAP_AT - KingMove.SNAP);
            this.strike(this.circle(at, RADIUS, 0.0D, SNAP_AT, 0.0D), KingHit.BITE, () -> {
                this.sound(AntarchySoundEvents.KING_BITE.get(), at, 3.0F, 0.9F + this.head.ordinal() * 0.06F);
                this.effects().puff(ParticleTypes.CRIT, at.add(0.0D, 1.0D, 0.0D), 10, 1.2D, 0.3D);
            });
            this.until(SNAP_AT + 0.5D);
        }
    }

    static final class Shot extends Single {
        static final double LANDS = 1.1D;
        private static final double REACH = 60.0D;

        Shot(KingFight fight, LivingEntity target, KingHead head) {
            super(fight, target, head);
        }

        @Override
        protected double pace() {
            return fairPace(this.fight);
        }

        @Override
        double warning() {
            return LANDS;
        }

        @Override
        boolean fits() {
            return super.fits() && this.target.distanceTo(this.boss) < REACH;
        }

        @Override
        protected void script() {
            Vec3 at = aimFor(this, this.head, this.target, LANDS);
            this.face(at);
            this.play(KingTrack.of(this.head), KingMove.SHOOT, 0.0D);
            throwAt(this, this.head, at, 0.0D, LANDS);
            this.until(LANDS + 0.3D);
        }
    }

    static void throwAt(KingAttack attack, KingHead head, Vec3 at, double from, double lands) {
        KingFight fight = attack.fight;
        KingHit hit = switch (head) {
            case FIRE -> KingHit.FIREBALL;
            case ICE -> KingHit.ICEBALL;
            case CROWN -> KingHit.BOLT;
        };
        double launch = from + KingMove.WHIP;
        attack.at(launch, () -> {
            Vec3 mouth = fight.mouth(head);
            if (head == KingHead.CROWN) {
                attack.sound(AntarchySoundEvents.KING_BEAM_SHOOT.get(), mouth, 3.0F, 1.2F);
                fight.effects().sparks(mouth, 6, 0.5D);
                Vec3 target = at.add(0.0D, 0.6D, 0.0D);
                for (double t = launch + TRAIL_STEP; t < lands; t += TRAIL_STEP) {
                    double share = (t - launch) / (lands - launch);
                    attack.at(t, () -> fight.effects().sparks(mouth.lerp(target, share), 4, 0.15D));
                }
            } else {
                attack.prop(KingShotEntity.fire(fight.level(), mouth, at.add(0.0D, 0.6D, 0.0D), attack.tick(launch), attack.tick(lands),
                        head == KingHead.ICE, fight.boss().isGlimmerEcho()));
                attack.sound(AntarchySoundEvents.KING_FIREBALL_SHOOT.get(), mouth, 3.0F, head == KingHead.ICE ? 1.3F : 0.9F);
            }
        });
        attack.strike(attack.circle(at, SHOT_RADIUS, from, lands, 0.0D), hit, () -> {
            Vec3 source = fight.boss().position();
            for (Player player : fight.players()) {
                if (player.position().distanceTo(at) < DODGE_SEEN) {
                    fight.read().dodged(player, source, at);
                }
            }
            switch (head) {
                case FIRE -> {
                    fight.effects().flames(at.add(0.0D, 0.5D, 0.0D), 20, 1.2D);
                    fight.effects().puff(ParticleTypes.EXPLOSION, at.add(0.0D, 0.5D, 0.0D), 1, 0.0D, 0.0D);
                    attack.sound(SoundEvents.GENERIC_EXPLODE.value(), at, 1.5F, 1.2F);
                }
                case ICE -> {
                    fight.effects().frost(at.add(0.0D, 0.5D, 0.0D), 24, 1.2D);
                    attack.sound(SoundEvents.GLASS_BREAK, at, 1.5F, 0.8F);
                }
                case CROWN -> {
                    attack.prop(KingPropEntity.bolt(fight.level(), fight.mouth(head), at, attack.tick(lands + 0.25D)));
                    fight.effects().sparks(at.add(0.0D, 0.5D, 0.0D), 16, 1.0D);
                    attack.sound(SoundEvents.LIGHTNING_BOLT_IMPACT, at, 2.0F, 1.2F);
                }
            }
        });
    }

    static final class FrostWrit extends Single {
        private static final double FIRE = 1.0D;
        private static final double LENGTH = 40.0D;
        private static final double SPACING = 2.0D;
        private static final double RUN = 30.0D;
        private static final double HALF = 1.1D;

        FrostWrit(KingFight fight, LivingEntity target) {
            super(fight, target, KingHead.ICE);
        }

        @Override
        double warning() {
            return FIRE;
        }

        @Override
        boolean fits() {
            return super.fits() && this.target.distanceTo(this.boss) < LENGTH + 10.0D;
        }

        @Override
        protected void script() {
            Vec3 at = this.aim();
            this.face(at);
            this.play(KingTrack.ICE, KingMove.SHOOT, FIRE - KingMove.WHIP);
            Vec3 start = this.ground(this.fight.mouth(KingHead.ICE));
            Vec3 way = KingFight.flat(start, at);
            ServerLevel level = this.fight.level();
            boolean glimmer = this.boss.isGlimmerEcho();
            for (double d = 2.0D; d <= LENGTH; d += SPACING) {
                Vec3 spot = this.ground(start.add(way.scale(d)));
                double when = FIRE + d / RUN;
                Vec3 back = this.ground(start.add(way.scale(d - SPACING * 0.5D)));
                this.strike(this.lane(back, back.add(way.scale(SPACING)), HALF, 0.0D, when, 0.3D), KingHit.SPIKE, null);
                this.at(Math.max(0.0D, when - 0.25D), () -> this.prop(KingSpikeEntity.spike(level, spot, this.tick(when) - KingSpikeEntity.RISE_TICKS + 1, 12, 0.85F, glimmer)));
            }
            this.at(FIRE, () -> this.sound(AntarchySoundEvents.KING_ICE_SPIKES.get(), start, 3.0F, 1.0F));
            this.until(FIRE + LENGTH / RUN + 1.0D);
        }
    }

    static final class IceWall extends Single {
        private static final double FIRE = 0.95D;
        private static final double BEHIND = 3.5D;
        private static final double AHEAD = 6.0D;
        private static final double HALF_LENGTH = 9.0D;
        private static final double SPACING = 1.6D;
        private static final double STAYS = 6.0D;

        IceWall(KingFight fight, LivingEntity target) {
            super(fight, target, KingHead.ICE);
        }

        @Override
        double warning() {
            return FIRE;
        }

        @Override
        boolean fits() {
            return super.fits() && this.target.distanceTo(this.boss) < 48.0D;
        }

        @Override
        protected void script() {
            Vec3 at = this.aim();
            this.face(at);
            this.play(KingTrack.ICE, KingMove.SHOOT, FIRE - KingMove.WHIP);
            Vec3 away = KingFight.flat(this.boss.position(), at);
            Vec3 across = new Vec3(-away.z, 0.0D, away.x);
            KingRead read = this.fight.read();
            int strafe = read.backpedalling(this.target) ? 0 : read.strafing(this.target);
            Vec3 middle = strafe != 0 ? at.add(across.scale(strafe * AHEAD)) : at.add(away.scale(BEHIND));
            Vec3 wall = strafe != 0 ? away : across;
            Vec3 a = this.ground(middle.add(wall.scale(-HALF_LENGTH)));
            Vec3 b = middle.add(wall.scale(HALF_LENGTH));
            this.strike(this.lane(a, b, 0.9D, 0.0D, FIRE, STAYS), KingHit.WALL, () -> this.sound(AntarchySoundEvents.KING_ICE_SPIKES.get(), middle, 3.0F, 0.8F));
            ServerLevel level = this.fight.level();
            boolean glimmer = this.boss.isGlimmerEcho();
            this.at(FIRE - 0.25D, () -> {
                for (double s = -HALF_LENGTH; s <= HALF_LENGTH; s += SPACING) {
                    KingSpikeEntity spike = KingSpikeEntity.spike(level, this.ground(middle.add(wall.scale(s))), this.tick(FIRE) - KingSpikeEntity.RISE_TICKS + 1,
                            this.span(STAYS), 1.0F, glimmer);
                    this.fight.leave(spike);
                }
            });
            this.until(FIRE + 0.6D);
        }
    }

    static final class ExitWall extends Single {
        private static final double FIRE = 0.95D;
        private static final double OUT = KingDecree.NO_CLOSER_RADIUS + 3.0D;
        private static final double HALF_ARC = Math.PI / 4.0D;
        private static final double SPACING = 1.6D;
        private static final double STAYS = 4.0D;

        @Nullable
        private Vec3 way;

        ExitWall(KingFight fight, LivingEntity target) {
            super(fight, target, KingHead.ICE);
        }

        @Override
        protected double pace() {
            return fairPace(this.fight);
        }

        @Override
        double warning() {
            return FIRE;
        }

        @Override
        boolean fits() {
            if (!super.fits() || this.fight.law().active() != KingDecree.COME_NO_CLOSER) {
                return false;
            }
            Vec3 center = this.fight.law().center();
            Vec3 sum = Vec3.ZERO;
            for (Player player : this.fight.players()) {
                if (player.position().subtract(center).horizontalDistance() < KingDecree.NO_CLOSER_RADIUS) {
                    sum = sum.add(KingFight.flat(center, player.position()));
                }
            }
            if (sum.lengthSqr() < 1.0E-4D) {
                return false;
            }
            this.way = sum.normalize();
            return true;
        }

        @Override
        protected void script() {
            Vec3 center = this.fight.law().center();
            Vec3 way = this.way != null ? this.way : this.boss.facing();
            double base = Math.atan2(way.x, way.z);
            Vec3 middle = center.add(way.scale(OUT));
            this.face(middle);
            this.play(KingTrack.ICE, KingMove.SHOOT, FIRE - KingMove.WHIP);
            ServerLevel level = this.fight.level();
            boolean glimmer = this.boss.isGlimmerEcho();
            double step = SPACING / OUT;
            for (double turn = -HALF_ARC; turn <= HALF_ARC + 1.0E-6D; turn += step) {
                Vec3 heading = KingFight.heading(base + turn);
                Vec3 spot = center.add(heading.scale(OUT));
                if (!this.fight.onFloor(spot)) {
                    continue;
                }
                Vec3 floor = this.ground(spot);
                Vec3 tangent = new Vec3(heading.z, 0.0D, -heading.x);
                Vec3 back = floor.add(tangent.scale(-SPACING * 0.5D));
                this.strike(this.lane(back, back.add(tangent.scale(SPACING)), 0.9D, 0.0D, FIRE, STAYS), KingHit.WALL, null);
                this.at(FIRE - 0.25D, () -> this.fight.leave(KingSpikeEntity.spike(level, floor, this.tick(FIRE) - KingSpikeEntity.RISE_TICKS + 1,
                        this.span(STAYS), 1.0F, glimmer)));
            }
            this.at(FIRE, () -> this.sound(AntarchySoundEvents.KING_ICE_SPIKES.get(), middle, 3.0F, 0.8F));
            this.until(FIRE + 0.6D);
        }
    }

    static final class ChainThunder extends Single {
        private static final double FIRE = 1.17D;
        private static final double JUMP = 9.0D;
        private static final double REACH = 48.0D;

        ChainThunder(KingFight fight, LivingEntity target) {
            super(fight, target, KingHead.CROWN);
        }

        @Override
        protected double pace() {
            return fairPace(this.fight);
        }

        @Override
        double warning() {
            return FIRE;
        }

        @Override
        boolean fits() {
            return super.fits() && this.target.distanceTo(this.boss) < REACH;
        }

        @Override
        protected void script() {
            Vec3 at = aimFor(this, KingHead.CROWN, this.target, FIRE);
            this.face(at);
            this.play(KingTrack.CROWN, KingMove.SHOOT, FIRE - KingMove.WHIP);
            this.at(0.0D, () -> this.effects().sparks(this.fight.mouth(KingHead.CROWN), 10, 1.0D));
            this.strike(this.circle(at, 1.8D, 0.0D, FIRE, 0.0D), KingHit.BOLT, () -> {
                this.prop(KingPropEntity.bolt(this.fight.level(), this.fight.mouth(KingHead.CROWN), at, this.tick(FIRE + 0.25D)));
                this.sound(SoundEvents.LIGHTNING_BOLT_IMPACT, at, 2.5F, 1.1F);
                this.effects().sparks(at.add(0.0D, 0.5D, 0.0D), 14, 0.8D);
            });
            for (Player player : this.fight.players()) {
                if (player != this.target && player.position().distanceTo(at) < JUMP) {
                    Vec3 spot = this.ground(player.position());
                    for (double t = 0.0D; t < FIRE; t += 0.2D) {
                        this.at(t, () -> this.effects().sparks(player.position().add(0.0D, 2.4D, 0.0D), 4, 0.3D));
                    }
                    this.strike(this.circle(spot, 1.8D, 0.0D, FIRE, 0.0D), KingHit.JUMP, () -> {
                        this.prop(KingPropEntity.bolt(this.fight.level(), at.add(0.0D, 1.0D, 0.0D), spot.add(0.0D, 1.0D, 0.0D), this.tick(FIRE + 0.25D)));
                        this.effects().sparks(spot.add(0.0D, 0.5D, 0.0D), 10, 0.6D);
                    });
                }
            }
            this.until(FIRE + 0.7D);
        }
    }

    static final class Answer extends KingAttack {
        private static final double FIRE = 1.17D;

        Answer(KingFight fight, LivingEntity breaker) {
            super(fight, breaker);
        }

        @Override
        protected double pace() {
            return fairPace(this.fight);
        }

        @Override
        Set<KingTrack> tracks() {
            return EnumSet.noneOf(KingTrack.class);
        }

        @Override
        KingHead head() {
            return KingHead.CROWN;
        }

        @Override
        boolean fits() {
            return super.fits() && !this.boss.broken(KingHead.CROWN);
        }

        @Override
        double warning() {
            return FIRE;
        }

        @Override
        protected void script() {
            Vec3 at = aimFor(this, KingHead.CROWN, this.target, FIRE);
            if (!this.fight.busy(KingTrack.CROWN)) {
                this.play(KingTrack.CROWN, KingMove.SHOOT, FIRE - KingMove.WHIP);
            }
            this.at(0.0D, () -> this.effects().sparks(this.fight.mouth(KingHead.CROWN), 10, 1.0D));
            this.strike(this.circle(at, 1.8D, 0.0D, FIRE, 0.0D), KingHit.BOLT, () -> {
                this.prop(KingPropEntity.bolt(this.fight.level(), this.fight.mouth(KingHead.CROWN), at, this.tick(FIRE + 0.25D)));
                this.sound(SoundEvents.LIGHTNING_BOLT_IMPACT, at, 2.5F, 1.0F);
            });
            this.until(FIRE + 0.4D);
        }
    }

    static final class CloudStrike extends Single {
        private static final double FIRE = 1.3D;
        private static final int REACH_UP = 90;

        @Nullable
        private Vec3 cloud;

        CloudStrike(KingFight fight, LivingEntity target) {
            super(fight, target, KingHead.CROWN);
        }

        @Override
        double warning() {
            return FIRE;
        }

        @Override
        boolean fits() {
            if (!super.fits() || this.boss.stage() < 2) {
                return false;
            }
            this.cloud = this.fight.tree().cloudOver(this.target.position(), REACH_UP);
            return this.cloud != null;
        }

        @Override
        protected void script() {
            Vec3 at = aimFor(this, KingHead.CROWN, this.target, FIRE);
            Vec3 cloud = this.cloud != null ? this.cloud : at.add(0.0D, 30.0D, 0.0D);
            this.play(KingTrack.CROWN, KingMove.SHOOT, 0.0D);
            for (double t = 0.0D; t < FIRE; t += 0.2D) {
                this.at(t, () -> this.effects().sparks(cloud, 10, 2.0D));
            }
            this.strike(this.circle(at, SHOT_RADIUS, 0.0D, FIRE, 0.0D), KingHit.CLOUD, () -> {
                this.effects().bolt(at);
                this.prop(KingPropEntity.bolt(this.fight.level(), cloud, at, this.tick(FIRE + 0.25D)));
            });
            this.until(FIRE + 0.4D);
        }
    }

    static final class Burn extends Single {
        private static final double ROOF_BURNS = 0.9D;
        private static final double SPREAD = 0.5D;
        private static final double RADIUS = 4.5D;
        private static final double SECOND_FROM = 1.5D;
        private static final int ROOF_REACH = 8;

        @Nullable
        private BlockPos roof;

        Burn(KingFight fight, LivingEntity target) {
            super(fight, target, KingHead.FIRE);
        }

        @Override
        protected double pace() {
            return fairPace(this.fight);
        }

        @Override
        double warning() {
            return ROOF_BURNS;
        }

        @Override
        boolean fits() {
            if (!super.fits() || !this.fight.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
                return false;
            }
            this.roof = roofOver(this.fight.level(), this.target.blockPosition(), ROOF_REACH);
            return this.roof != null && this.target.distanceTo(this.boss) < 56.0D;
        }

        static boolean hiding(ServerLevel level, LivingEntity target) {
            return roofOver(level, target.blockPosition(), ROOF_REACH) != null;
        }

        @Nullable
        static BlockPos roofOver(ServerLevel level, BlockPos feet, int reach) {
            for (int up = 2; up <= reach; up++) {
                BlockPos pos = feet.above(up);
                if (level.getBlockState(pos).is(BlockTags.LEAVES)) {
                    return pos;
                }
                if (!level.getBlockState(pos).isAir()) {
                    return null;
                }
            }
            return null;
        }

        @Override
        protected void script() {
            BlockPos roof = this.roof;
            if (roof == null) {
                this.until(0.0D);
                return;
            }
            Vec3 roofAt = Vec3.atCenterOf(roof);
            this.face(roofAt);
            this.play(KingTrack.FIRE, KingMove.SHOOT, 0.0D);
            this.at(KingMove.WHIP, () -> {
                this.prop(KingShotEntity.fire(this.fight.level(), this.fight.mouth(KingHead.FIRE), roofAt, this.tick(KingMove.WHIP), this.tick(ROOF_BURNS),
                        false, this.boss.isGlimmerEcho()));
                this.sound(AntarchySoundEvents.KING_FIREBALL_SHOOT.get(), this.fight.mouth(KingHead.FIRE), 3.0F, 0.85F);
            });
            List<BlockPos> leaves = new ArrayList<>();
            ServerLevel level = this.fight.level();
            int r = Mth.ceil(RADIUS);
            for (BlockPos pos : BlockPos.betweenClosed(roof.offset(-r, -2, -r), roof.offset(r, 3, r))) {
                if (pos.distSqr(roof) <= RADIUS * RADIUS && level.getBlockState(pos).is(BlockTags.LEAVES)) {
                    leaves.add(pos.immutable());
                }
            }
            for (BlockPos pos : leaves) {
                double when = ROOF_BURNS + Math.sqrt(pos.distSqr(roof)) / RADIUS * SPREAD;
                this.at(when, () -> {
                    if (level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING) && level.getBlockState(pos).is(BlockTags.LEAVES)) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                        this.effects().flames(Vec3.atCenterOf(pos), 3, 0.4D);
                    }
                });
            }
            this.at(ROOF_BURNS, () -> this.sound(SoundEvents.FIRECHARGE_USE, roofAt, 2.5F, 0.7F));
            this.at(SECOND_FROM, () -> {
                Vec3 at = aimFor(this, KingHead.FIRE, this.target, Shot.LANDS);
                this.play(KingTrack.FIRE, KingMove.SHOOT, SECOND_FROM);
                this.face(at);
                throwAt(this, KingHead.FIRE, at, SECOND_FROM, SECOND_FROM + Shot.LANDS);
            });
            this.until(SECOND_FROM + Shot.LANDS + 0.3D);
        }
    }

    static final class Barrage extends KingAttack {
        private static final double GAP = 0.9D;
        private static final double REACH = 48.0D;
        private final List<KingHead> heads = new ArrayList<>();

        @Override
        protected double pace() {
            return fairPace(this.fight);
        }

        Barrage(KingFight fight, LivingEntity target) {
            super(fight, target);
            for (KingHead head : new KingHead[]{KingHead.FIRE, KingHead.ICE, KingHead.CROWN}) {
                if (!this.boss.broken(head)) {
                    this.heads.add(head);
                }
            }
        }

        @Override
        Set<KingTrack> tracks() {
            Set<KingTrack> tracks = EnumSet.noneOf(KingTrack.class);
            for (KingHead head : this.heads) {
                tracks.add(KingTrack.of(head));
            }
            return tracks;
        }

        @Override
        double warning() {
            return Shot.LANDS;
        }

        @Override
        boolean fits() {
            return super.fits() && this.heads.size() >= 2 && this.target.distanceTo(this.boss) < REACH && this.target.distanceTo(this.boss) > 12.0D;
        }

        @Override
        protected void script() {
            for (int i = 0; i < this.heads.size(); i++) {
                KingHead head = this.heads.get(i);
                double from = i * GAP;
                this.at(from, () -> {
                    Vec3 at = aimFor(this, head, this.target, Shot.LANDS);
                    this.face(at);
                    this.play(KingTrack.of(head), KingMove.SHOOT, from);
                    throwAt(this, head, at, from, from + Shot.LANDS);
                });
            }
            this.until((this.heads.size() - 1) * GAP + Shot.LANDS + 0.3D);
        }

        @Override
        protected void stop() {
            for (KingHead head : this.heads) {
                this.boss.endMove(KingTrack.of(head));
            }
        }
    }
}
