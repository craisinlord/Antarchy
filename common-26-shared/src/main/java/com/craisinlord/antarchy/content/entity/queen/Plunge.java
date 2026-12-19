package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageLayout;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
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
    private static final float OPEN = 22.0F;
    private static final int TWIN_STAGE = 3;
    private static final int TWIN_DODGING = 2;
    private static final double SOONER = 0.15D;
    private static final double TWIN_AFTER = 0.5D;
    private final QueenHead head;
    private final int dodging;
    @Nullable
    private QueenHead twin;
    private Vec3 twinSpot = Vec3.ZERO;
    private Vec3 spot = Vec3.ZERO;
    private Vec3 stand = Vec3.ZERO;
    private double along = 1.0D;
    private int beyond = -1;
    private int near = -1;
    private double bites;

    Plunge(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target);
        this.head = head;
        this.dodging = fight.chooser().dodging();
        if (this.cage != null) {
            if ((this.boss.stage() >= TWIN_STAGE || this.dodging >= TWIN_DODGING) && head != QueenHead.CENTER && fight.random().nextBoolean()) {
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
        this.bites = Math.max(TELL - SOONER * this.dodging, this.stand.distanceTo(her) / GLIDE_SPEED + SETTLES);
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
            this.lever(this.beyond, this.along > 0.0D, OPEN, QueenMove.PLUNGE_BITE);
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
        this.at(closes, () -> this.shut(this.beyond, 0.7D));
        this.at(starts + QueenMove.PLUNGE.length(), this::drop);
        this.until(starts + QueenMove.PLUNGE.length() + 12.0D);
    }
}
