package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import com.craisinlord.antarchy.content.boss.ground.GroundSurface;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class ClawCageAttack extends EmperorAttack {
    static final double OPENS = 8.0D;
    static final double CLOSES = 11.3D;
    static final double RANGE = 16.0D;
    private static final double LEAP = 2.15D;
    private static final double SLAM = 2.9D;
    private static final double TELL = 1.5D;
    private static final double LEAP_HEIGHT = 4.2D;
    private static final double BODY_HEIGHT = 3.2D;
    private static final double LANDING_GAP = 3.6D;
    private static final double[][] STABS = {{4.4D, 0.0D, 3.7D, 1.1D}, {5.45D, 0.75D, 3.3D, 1.05D}, {6.5D, -0.75D, 3.3D, 1.05D}, {7.7D, 0.7D, 3.3D, 1.15D}};
    private static final double WRIST_SIDE = 2.75D;
    private static final double WRIST_AHEAD = 1.8D;
    private static final double TIP_SIDE = 0.75D;
    private static final double TIP_AHEAD = 4.95D;
    private static final double CLAW_HALF = 0.6D;
    private static final double CLAW_LENGTH = 3.75D;
    private static final double STAB_RADIUS = 0.6D;
    private static final int WALL_PIECES = 6;
    private static final int EMPTY_TICKS = 5;

    private final List<ClawWallEntity> walls = new ArrayList<>();
    private Vec3 landing = Vec3.ZERO;
    private double angle;
    private boolean airborne;
    private boolean shut;
    private int emptyTicks;
    @Nullable
    private Player lastInside;

    ClawCageAttack(EmperorFight fight) {
        super(fight);
    }

    @Override
    protected EmperorAction action() {
        return EmperorAction.CLAW_CAGE;
    }

    @Override
    boolean interruptible() {
        return !this.airborne;
    }

    @Override
    boolean fits() {
        return this.fight.target() instanceof Player player && player.distanceTo(this.boss) <= RANGE && this.plan(player);
    }

    private boolean plan(LivingEntity foe) {
        Vec3 from = this.ground();
        Vec3 spot = this.fight.spotOf(foe);
        double toward = EmperorFight.angleTo(from, spot);
        Vec3 land = EmperorFight.off(spot, toward, -LANDING_GAP);
        if (!this.roomAt(land) || !this.fight.floor().open(spot.x, spot.z)) {
            return false;
        }
        Vec3 eye = from.add(0.0D, 1.6D, 0.0D);
        HitResult wall = this.fight.level().clip(new ClipContext(eye, spot.add(0.0D, 1.2D, 0.0D), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.boss));
        if (wall.getType() != HitResult.Type.MISS) {
            return false;
        }
        this.angle = toward;
        this.landing = this.fight.onFloor(land);
        return true;
    }

    private boolean roomAt(Vec3 at) {
        for (int i = 0; i < 8; i++) {
            Vec3 edge = EmperorFight.off(at, i * Math.PI / 4.0D, 1.3D);
            if (!this.fight.floor().open(edge.x, edge.z)) {
                return false;
            }
        }
        EmptyShellEntity shell = this.boss.shell();
        return this.fight.floor().open(at.x, at.z) && (shell == null || shell.position().subtract(at).horizontalDistance() > 4.5D);
    }

    private double headroom() {
        double lowest = LEAP_HEIGHT;
        Vec3 from = this.ground();
        for (int i = 0; i <= 4; i++) {
            Vec3 at = this.fight.onFloor(from.lerp(this.landing, i / 4.0D));
            for (int rise = 3; rise <= 8; rise++) {
                BlockPos pos = BlockPos.containing(at.x, at.y + rise + 0.01D, at.z);
                if (!GroundSurface.shape(this.fight.level(), pos).isEmpty()) {
                    double share = Math.max(0.35D, Math.sin(i / 4.0D * Math.PI));
                    lowest = Math.min(lowest, Math.max(0.3D, (pos.getY() - at.y - BODY_HEIGHT) / share));
                    break;
                }
            }
        }
        return lowest;
    }

    @Override
    protected void script() {
        this.face(this.angle);
        this.sound(AntarchySoundEvents.EMPEROR_SCORPION_AMBIENT.get(), 1.6F, 0.8F);
        this.at(SLAM - TELL, this::pounce);
        this.at(LEAP, () -> {
            this.airborne = true;
            this.sound(AntarchySoundEvents.EMPEROR_SCORPION_ATTACK.get(), 1.6F, 0.7F);
        });
        this.at(SLAM, this::shut);
        for (double[] stab : STABS) {
            this.at(stab[0] - stab[3], () -> this.stabInside(stab));
        }
        this.at(OPENS, () -> {
            this.sound(SoundEvents.DEEPSLATE_BREAK, 2.0F, 0.6F);
            this.fight.effects().venom(EmperorFight.local(this.landing, this.angle, STABS[3][1], STABS[3][2]), 12, 0.4D);
        });
        this.at(CLOSES, this::lift);
    }

    private void pounce() {
        LivingEntity foe = this.fight.target();
        if (foe != null) {
            this.plan(foe);
        }
        this.face(this.angle);
        this.hold();
        this.boss.turnTo(this.angle, 180.0F);
        Vec3 from = this.ground();
        long start = this.tick(LEAP);
        this.boss.followPath(MotionPath.from(start, from).arc(this.tick(SLAM) - start, this.landing, MotionPath.Ease.LINEAR, this.headroom()).build());
        for (int side = -1; side <= 1; side += 2) {
            Vec3 wrist = EmperorFight.local(this.landing, this.angle, WRIST_SIDE * side, WRIST_AHEAD);
            Vec3 tip = EmperorFight.local(this.landing, this.angle, TIP_SIDE * side, TIP_AHEAD);
            this.fight.strike(new EmperorStrike(this.lane(wrist, EmperorFight.angleTo(wrist, tip), CLAW_HALF, CLAW_LENGTH, SLAM - TELL, SLAM, 0.0D),
                    EmperorStrike.Kind.CAGE_CLAW, () -> this.fight.effects().slam(EmperorFight.off(wrist, EmperorFight.angleTo(wrist, tip), 2.4D), 2.0D)).unmarked());
        }
        this.fight.strike(new EmperorStrike(this.circle(EmperorFight.off(this.landing, this.angle, -0.4D), 2.0D, SLAM - TELL, SLAM, 0.0D),
                EmperorStrike.Kind.POUNCE, null));
    }

    private void shut() {
        this.airborne = false;
        this.shut = true;
        this.boss.shake(0.6F, 8);
        this.sound(SoundEvents.DEEPSLATE_PLACE, 2.5F, 0.5F);
        this.sound(AntarchySoundEvents.EMPEROR_SCORPION_ATTACK.get(), 1.8F, 0.6F);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < WALL_PIECES; i++) {
                double part = i / (WALL_PIECES - 1.0D);
                this.wall(Mth.lerp(part, WRIST_SIDE, TIP_SIDE) * side, Mth.lerp(part, WRIST_AHEAD, TIP_AHEAD));
            }
        }
        this.wall(0.0D, TIP_AHEAD + 0.1D);
    }

    private void wall(double side, double ahead) {
        ClawWallEntity wall = ClawWallEntity.raise(this.fight.level(), this.fight.onFloor(EmperorFight.local(this.landing, this.angle, side, ahead)));
        if (wall != null) {
            this.walls.add(wall);
            this.fight.addProp(wall);
        }
    }

    private void lift() {
        this.shut = false;
        this.walls.forEach(ClawWallEntity::discard);
        this.walls.clear();
    }

    private double side(Vec3 at) {
        Vec3 to = at.subtract(this.landing);
        return -Math.cos(this.angle) * to.x + Math.sin(this.angle) * to.z;
    }

    private double ahead(Vec3 at) {
        Vec3 to = at.subtract(this.landing);
        return Math.sin(this.angle) * to.x + Math.cos(this.angle) * to.z;
    }

    private static double halfAt(double ahead) {
        return Mth.lerp(Mth.clamp((ahead - WRIST_AHEAD) / (TIP_AHEAD - WRIST_AHEAD), 0.0D, 1.0D), WRIST_SIDE, TIP_SIDE);
    }

    private boolean inside(Player player) {
        double ahead = this.ahead(player.position());
        return this.boss.canTargetEntity(player) && ahead > 0.4D && ahead < TIP_AHEAD
                && Math.abs(this.side(player.position())) < halfAt(ahead)
                && Math.abs(player.getY() - this.landing.y) < 2.5D;
    }

    @Nullable
    private Player caught() {
        Player found = null;
        for (Player player : this.fight.level().players()) {
            if (this.inside(player) && (found == null || player == this.boss.getTarget())) {
                found = player;
            }
        }
        return found;
    }

    private void stabInside(double[] stab) {
        Player victim = this.caught();
        if (victim == null) {
            return;
        }
        double ahead = Mth.clamp(this.ahead(victim.position()), 2.2D, 4.1D);
        double room = Math.max(0.0D, halfAt(ahead) - 0.65D);
        double side = Mth.clamp(this.side(victim.position()), -room, room);
        this.boss.aimTail((float) (side - stab[1]), (float) (ahead - stab[2]));
        Vec3 spot = this.fight.onFloor(EmperorFight.local(this.landing, this.angle, side, ahead));
        GroundMark mark = this.circle(spot, STAB_RADIUS, stab[0] - stab[3], stab[0], 0.0D);
        this.fight.strike(new EmperorStrike(mark, EmperorStrike.Kind.PEN_STING, () -> this.stung(spot)));
    }

    @Override
    protected void everyTick(long now) {
        if (!this.shut) {
            return;
        }
        Player inside = this.caught();
        if (inside != null) {
            this.lastInside = inside;
            this.emptyTicks = 0;
        } else if (++this.emptyTicks >= EMPTY_TICKS) {
            this.letGo();
        }
    }

    private void letGo() {
        this.lift();
        this.fight.withdraw(strike -> strike.kind == EmperorStrike.Kind.PEN_STING);
        this.sound(AntarchySoundEvents.EMPEROR_SCORPION_AMBIENT.get(), 1.6F, 0.6F);
        Player escaped = this.lastInside;
        if (escaped != null && this.boss.canTargetEntity(escaped) && escaped.level() == this.boss.level() && escaped.distanceTo(this.boss) < 12.0D) {
            this.fight.startNext(SnapAttack.reply(this.fight, escaped));
        }
        this.finishNow();
    }

    @Override
    protected void stop() {
        this.lift();
        this.boss.aimTail(0.0F, 0.0F);
    }
}
