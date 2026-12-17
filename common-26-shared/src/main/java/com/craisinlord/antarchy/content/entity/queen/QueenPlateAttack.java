package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageLayout;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCagePlates;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

abstract class QueenPlateAttack extends QueenAttack {
    private static final int SHAKE_EVERY = 4;
    private static final double FACING_SNAP = 0.5D;
    @Nullable
    protected final QueenCagePlates plates;
    @Nullable
    protected final QueenCageLayout cage;
    private final List<Integer> levered = new ArrayList<>();
    private final List<Integer> crowned = new ArrayList<>();
    private int shaking = -1;
    private long shakingUntil;

    QueenPlateAttack(QueenFight fight, @Nullable LivingEntity target) {
        super(fight, target);
        this.plates = fight.plates();
        this.cage = fight.cage();
    }

    @Override
    Set<QueenTrack> tracks() {
        return tracks(QueenTrack.ALL);
    }

    @Override
    double warning() {
        return 0.0D;
    }

    @Override
    boolean fits() {
        return super.fits() && this.plates != null;
    }

    protected final double real(double seconds) {
        return seconds * this.speed();
    }

    protected final void crown(int plate, double until) {
        this.plates.show(plate, QueenCagePlates.Rune.CROWN, this.fight.now(), this.tick(until));
        this.crowned.add(plate);
        this.sound(SoundEvents.AMETHYST_BLOCK_RESONATE, this.plates.middle(plate), 3.0F, 0.6F);
    }

    protected final void shake(int plate, double until) {
        this.shaking = plate;
        this.shakingUntil = this.tick(until);
    }

    protected final boolean lever(int plate, boolean hingeFar, float angle, double seconds) {
        boolean opened = this.plates.lever(plate, hingeFar, angle, this.span(seconds));
        if (opened) {
            this.levered.add(plate);
        }
        return opened;
    }

    protected final void opens(int plate) {
        this.levered.add(plate);
    }

    protected final void shut(int plate, double seconds) {
        this.plates.swing(plate, 0.0F, this.span(seconds));
        this.levered.remove((Integer) plate);
    }

    protected final Vec3 under(Vec3 at, double depth) {
        return new Vec3(at.x, (1.0D + depth) * this.fight.up(), at.z);
    }

    protected final void lookAlong(Vec3 direction) {
        this.fight.face(this.boss.position().add(direction.scale(10.0D)));
    }

    protected static Vec3 square(Vec3 direction) {
        return Math.abs(direction.x) > Math.abs(direction.z) + FACING_SNAP * 0.01D
                ? new Vec3(Math.signum(direction.x), 0.0D, 0.0D) : new Vec3(0.0D, 0.0D, direction.z < 0.0D ? -1.0D : 1.0D);
    }

    protected final void playHead(QueenHead head, QueenMove move, double from) {
        this.play(QueenTrack.of(head), move, from);
    }

    protected final void withdraw(QueenHead head, double now) {
        this.playHead(head, QueenMove.PLUNGE, now - QueenMove.PLUNGE_BITE - 0.15D);
    }

    protected final boolean occupied(int plate) {
        for (LivingEntity foe : this.fight.foes()) {
            if (this.fight.plateUnder(foe) == plate) {
                return true;
            }
        }
        return false;
    }

    protected final List<QueenHead> heads() {
        List<QueenHead> heads = new ArrayList<>();
        for (QueenHead head : QueenHead.values()) {
            if (!this.boss.broken(head)) {
                heads.add(head);
            }
        }
        return heads;
    }

    @Override
    protected void everyTick(long now) {
        if (this.shaking < 0 || now >= this.shakingUntil || now % SHAKE_EVERY != 0L) {
            return;
        }
        Vec3 middle = this.plates.middle(this.shaking);
        BlockState floor = this.fight.level().getBlockState(BlockPos.containing(middle.x + 2.0D, 0.0D, middle.z + 2.0D));
        if (!floor.isAir()) {
            this.fight.level().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), middle.x, 1.2D * this.up(), middle.z,
                    10, 3.2D, 0.1D, 3.2D, 0.1D);
        }
        this.sound(BlockSounds.vanilla("block.deepslate.hit"), middle, 2.0F, 0.5F);
    }

    @Override
    protected void stop() {
        for (int plate : this.levered) {
            this.plates.swing(plate, 0.0F, 10);
        }
        for (int plate : this.crowned) {
            this.plates.clear(plate, QueenCagePlates.Rune.CROWN);
        }
        for (QueenTrack track : this.tracks()) {
            this.boss.endMove(track);
        }
        if (this.uses(QueenTrack.BODY)) {
            this.boss.stopPath();
            this.boss.standStraight();
            this.boss.setFlying(false);
            this.boss.setStriding(false);
        }
    }
}
