package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageLayout;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class Plunge extends QueenPlateAttack {
    private static final double TELL = 1.5D;
    private static final double SETTLES = 0.7D;
    private static final double GLIDE_SPEED = 20.0D;
    private static final double RADIUS = 3.0D;
    private static final double REACH = 40.0D;
    private static final double WINDOW = 1.1D;
    private static final double EDGE = 30.0D;
    private static final double SLAMS = 0.5D;
    private static final double TURNS = 2.4D;
    private static final float OPEN = 22.0F;
    private static final float PINCHED = 0.4F;
    private static final double[] PIN = {3.0D, 2.6D, 2.8D};
    private static final int TWIN_STAGE = 3;
    private static final double TWIN_AFTER = 0.5D;
    private boolean early;
    private QueenHead head;
    @Nullable
    private QueenHead twin;
    private Vec3 twinSpot = Vec3.ZERO;
    private Vec3 spot = Vec3.ZERO;
    private Vec3 stand = Vec3.ZERO;
    private double along = 1.0D;
    private int beyond = -1;
    private int near = -1;
    private double bites;
    private boolean open;
    private boolean caught;
    private double holdsUntil = Double.MAX_VALUE;

    Plunge(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target);
        this.head = head;
        if (this.cage != null) {
            if (this.boss.stage() >= TWIN_STAGE && head != QueenHead.CENTER && fight.random().nextBoolean()) {
                QueenHead other = head == QueenHead.LEFT ? QueenHead.RIGHT : QueenHead.LEFT;
                this.twin = this.boss.broken(other) || fight.busy(QueenTrack.of(other)) ? null : other;
            }
            this.aimAtCrack(target.position());
            if (this.twin != null) {
                double right = -this.along * fight.up();
                this.twinSpot = this.spot.add(right * this.boss.cageScale() * (this.twin.plungeOut() - this.head.plungeOut()), 0.0D, 0.0D);
                if (!this.onFloor(this.twinSpot)) {
                    this.twin = null;
                }
            }
        }
    }

    private void aimAtCrack(Vec3 at) {
        Vec3 her = this.boss.position();
        int line = Math.clamp((int) Math.round((at.z - this.cage.crackLine(0, true)) / QueenCageLayout.PITCH), 1, QueenCageLayout.PLATES - 1);
        double crack = this.cage.crackLine(line, true);
        this.along = at.z <= crack ? 1.0D : -1.0D;
        double x = Math.clamp(at.x, this.cage.centerX() - EDGE, this.cage.centerX() + EDGE);
        this.spot = new Vec3(x, 0.0D, crack);
        double right = -this.along * this.fight.up();
        float scale = this.boss.cageScale();
        this.stand = this.fight.ground(new Vec3(x - right * this.head.plungeOut() * scale, 0.0D,
                crack - this.along * this.head.plungeAhead() * scale));
        this.beyond = this.cage.plateNear(x, crack + this.along * 3.0D);
        this.near = this.cage.plateNear(x, crack - this.along * 3.0D);
        this.bites = Math.max(TELL, this.stand.distanceTo(her) / GLIDE_SPEED + SETTLES);
    }

    @Override
    Set<QueenTrack> tracks() {
        if (this.twin != null) {
            return tracks(QueenTrack.BODY, QueenTrack.of(this.head), QueenTrack.of(this.twin));
        }
        return tracks(QueenTrack.BODY, QueenTrack.of(this.head));
    }

    @Override
    boolean fits() {
        return super.fits() && !this.boss.broken(this.head) && this.across() && this.plates.free(this.beyond) && this.plates.free(this.near)
                && !this.occupied(this.beyond) && this.fight.onFloor(this.stand)
                && this.stand.distanceTo(this.boss.position()) < REACH && this.fair(this.circle(this.spot, RADIUS, 0.0D, this.bites, 0.1D));
    }

    @Override
    protected void script() {
        this.lookAlong(new Vec3(0.0D, 0.0D, this.along));
        this.boss.setStriding(true);
        double arrives = this.bites - SETTLES * 0.6D;
        this.glide(0.0D, arrives, this.stand, MotionPath.Ease.SMOOTH);
        this.sound(BlockSounds.vanilla("block.deepslate.hit"), this.spot, 3.0F, 0.5F);
        this.crown(this.beyond, this.bites);
        this.shake(this.beyond, this.bites);
        double starts = this.bites - QueenMove.PLUNGE_BITE;
        this.at(starts, () -> {
            this.playHead(this.head, QueenMove.PLUNGE, starts);
            this.open = this.lever(this.beyond, this.along > 0.0D, OPEN, QueenMove.PLUNGE_BITE);
        });
        this.at(arrives, () -> this.boss.setStriding(false));
        this.strike(this.circle(this.spot, RADIUS, 0.0D, this.bites, 0.1D), QueenHit.BITE, () -> {
            this.sound(AntarchySoundEvents.QUEEN_BITE.get(), this.spot, 4.0F, 0.8F);
            this.fight.effects().puff(ParticleTypes.CRIT, this.spot.add(0.0D, 2.0D * this.up(), 0.0D), 20, 1.5D, 0.3D);
        }).tall();
        if (this.twin != null) {
            double twinBites = this.bites + TWIN_AFTER;
            this.at(twinBites - QueenMove.PLUNGE_BITE, () -> this.playHead(this.twin, QueenMove.PLUNGE, twinBites - QueenMove.PLUNGE_BITE));
            GroundMark mark = this.circle(this.twinSpot, RADIUS, TWIN_AFTER, twinBites, 0.1D);
            if (this.fair(mark)) {
                this.strike(mark, QueenHit.BITE, () -> this.sound(AntarchySoundEvents.QUEEN_BITE.get(), this.twinSpot, 4.0F, 0.9F)).tall();
            }
        }
        double closes = this.bites + WINDOW + (this.twin != null ? TWIN_AFTER : 0.0D);
        this.at(closes, () -> {
            if (!this.caught) {
                this.shut(this.beyond, 0.7D);
            }
        });
        this.at(starts + QueenMove.PLUNGE.length(), () -> {
            if (!this.caught) {
                this.drop();
            }
        });
        this.until(starts + QueenMove.PLUNGE.length() + 12.0D);
    }

    boolean caught(int plate, ServerPlayer player) {
        double now = this.time();
        if (plate != this.beyond && plate != this.near || !this.open || !this.boss.canTargetEntity(player)) {
            return false;
        }
        if (this.caught || now < this.bites) {
            return now < this.holdsUntil;
        }
        if (now > this.bites + WINDOW + (this.twin != null ? TWIN_AFTER : 0.0D)) {
            return false;
        }
        if (this.twin != null && now < this.bites + TWIN_AFTER) {
            if (!this.early) {
                this.early = true;
                this.at(this.bites + TWIN_AFTER + 0.05D, () -> this.caught(plate, player));
            }
            return true;
        }
        this.caught = true;
        if (this.twin != null) {
            this.choose(player, now);
        }
        double slams = now + this.real(SLAMS);
        double frees = slams + this.real(PIN[Math.clamp(this.boss.stage(), 1, PIN.length) - 1]);
        this.holdsUntil = frees + 1.0D;
        this.playHead(this.head, QueenMove.PINNED, now);
        this.plates.swing(this.beyond, PINCHED, this.span(this.real(SLAMS)));
        this.at(slams, () -> {
            this.boss.open(QueenOpening.of(this.head), this.tick(frees));
            this.sound(SoundEvents.ANVIL_LAND, this.spot, 3.0F, 0.5F);
            this.sound(AntarchySoundEvents.QUEEN_HURT.get(), this.spot, 4.0F, 0.8F);
            this.fight.effects().shake(0.9F, 10);
            this.fight.effects().crash(this.spot.add(0.0D, this.up(), 0.0D), 3.0D);
        });
        double turns = frees + this.real(TURNS);
        this.at(frees, () -> {
            this.withdraw(this.head, frees);
            this.shut(this.beyond, 0.5D);
            this.roar(this.spot, 3.0F, 1.2F);
        });
        this.at(frees + 1.0D, () -> {
            this.plates.warnTurn(this.beyond, this.tick(turns + 1.0D));
            this.drop();
        });
        return true;
    }

    private void choose(ServerPlayer player, double now) {
        if (Math.abs(player.getX() - this.twinSpot.x) < Math.abs(player.getX() - this.spot.x)) {
            QueenHead other = this.twin;
            Vec3 otherSpot = this.twinSpot;
            this.twin = this.head;
            this.twinSpot = this.spot;
            this.head = other;
            this.spot = otherSpot;
        }
        this.withdraw(this.twin, now);
    }

    @Override
    protected void stop() {
        super.stop();
        if (this.caught && this.boss.openingAt(this.fight.now()).head() == this.head) {
            this.boss.open(QueenOpening.NONE, 0L);
        }
    }
}
