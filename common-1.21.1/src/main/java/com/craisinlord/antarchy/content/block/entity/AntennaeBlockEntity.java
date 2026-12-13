package com.craisinlord.antarchy.content.block.entity;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.block.AntennaeBlock;
import com.craisinlord.antarchy.content.block.TallAntennaeBlock;
import com.craisinlord.antarchy.content.horde.CavarynHordeManager;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public class AntennaeBlockEntity extends BlockEntity {
    public static final double TRACK_RANGE = 8.0D;
    public static final double RETRACT_RANGE = 2.0D;
    private static final double SENSE_RANGE = 6.0D;
    private static final int SIGNAL_HOLD_TICKS = 10;
    /** How long an antenna waits after reporting. Its nerve stays dimly lit for this long (NervePulses). */
    public static final int ATTENTION_COOLDOWN = 20 * 10;
    private static final int FLICK_COOLDOWN = 30;
    private static final int REPORT_EVENT = 1;
    private static final DustParticleOptions REPORT_DUST = new DustParticleOptions(new Vector3f(0.84F, 0.2F, 0.12F), 1.2F);

    private int signal;
    private int heldStrength;
    private int signalTicks;
    private int attentionCooldown;
    private final float seed;
    private float lean;
    private float leanO;
    private float retract;
    private float retractO;
    private float flick;
    private float flickVelocity;
    private float flickO;
    private int flickDelay = -1;
    private int flickCooldown;
    private int startledTicks;
    @Nullable
    private Vec3 lastTrackedPos;
    private float trackYaw;
    private float trackYawO;

    public AntennaeBlockEntity(BlockPos pos, BlockState state) {
        super(AntarchyObjects.ANTENNAE_BLOCK_ENTITY.get(), pos, state);
        this.seed = (pos.hashCode() & 1023) / 1023.0F * 100.0F;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AntennaeBlockEntity antennae) {
        if (level instanceof ServerLevel serverLevel) {
            antennae.tickServer(serverLevel, pos, state);
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, AntennaeBlockEntity antennae) {
        antennae.tickClient(level, pos);
    }

    public int signal() {
        return this.signal;
    }

    private void tickServer(ServerLevel level, BlockPos pos, BlockState state) {
        if (this.attentionCooldown > 0) {
            this.attentionCooldown--;
        }
        if (Math.floorMod(level.getGameTime() + pos.hashCode(), 4L) == 0L) {
            AABB area = new AABB(pos).inflate(SENSE_RANGE);
            Vec3 center = Vec3.atCenterOf(pos);
            List<LivingEntity> moving = level.getEntitiesOfClass(LivingEntity.class, area, entity -> entity.isAlive() && !entity.isSpectator() && entity.distanceToSqr(center) <= SENSE_RANGE * SENSE_RANGE && isMoving(entity));
            if (!moving.isEmpty()) {
                double closest = SENSE_RANGE;
                for (LivingEntity entity : moving) {
                    closest = Math.min(closest, Math.sqrt(entity.distanceToSqr(center)));
                }
                int strength = Mth.clamp(15 - (int) Math.floor(closest * 2.0D), 1, 15);
                if (this.signalTicks <= 0 || strength > this.heldStrength) {
                    this.heldStrength = strength;
                }
                this.signalTicks = SIGNAL_HOLD_TICKS;
            }
            if (this.attentionCooldown <= 0 && CavarynHordeManager.isCavaryn(level)) {
                for (LivingEntity entity : moving) {
                    if (entity instanceof ServerPlayer player && !player.isCreative() && !player.isShiftKeyDown() && !player.isInvisible()
                            && player.distanceToSqr(Vec3.atCenterOf(pos)) <= SENSE_RANGE * SENSE_RANGE
                            && level.clip(new net.minecraft.world.level.ClipContext(player.getEyePosition(), Vec3.atCenterOf(pos),
                                    net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, player))
                                    .getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
                        // a nerve carries what it hears to its womb (NervePulses); an antenna never on a nerve calls the horde
                        var start = com.craisinlord.antarchy.content.brood.NervePulses.start(level, pos, player);
                        this.attentionCooldown = ATTENTION_COOLDOWN;
                        boolean unlinked = start == com.craisinlord.antarchy.content.brood.NervePulses.Start.UNLINKED;
                        if (unlinked) {
                            CavarynHordeManager.addActionAttention(player, 1);
                        }
                        level.blockEvent(pos, state.getBlock(), REPORT_EVENT, unlinked ? 1 : 0);
                        // the report has its own wet snap, so it can't be mistaken for the sculk-like twitch
                        // (the clicking below, which any moving creature sets off)
                        level.playSound(null, pos, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.BLOCKS, 1.1F, 0.55F);
                        level.playSound(null, pos, SoundEvents.SILVERFISH_AMBIENT, SoundSource.BLOCKS, 0.8F, 0.6F);
                        break;
                    }
                }
            }
        }
        if (this.signalTicks > 0) {
            this.signalTicks--;
        }
        boolean powered = this.signalTicks > 0;
        int strength = powered ? this.heldStrength : 0;
        if (strength != this.signal) {
            this.signal = strength;
            if (powered != state.getValue(AntennaeBlock.POWERED)) {
                level.playSound(null, pos, powered ? SoundEvents.SCULK_CLICKING : SoundEvents.SCULK_CLICKING_STOP, SoundSource.BLOCKS, 0.5F, 1.3F);
                level.setBlock(pos, state.setValue(AntennaeBlock.POWERED, powered), Block.UPDATE_ALL);
            } else {
                level.updateNeighborsAt(pos, state.getBlock());
            }
            level.updateNeighborsAt(pos.relative(state.getValue(AntennaeBlock.FACING).getOpposite()), state.getBlock());
        }
    }

    private static boolean isMoving(Entity entity) {
        return entity.getDeltaMovement().horizontalDistanceSqr() > 0.0025D
                || Math.abs(entity.getX() - entity.xo) + Math.abs(entity.getZ() - entity.zo) + Math.abs(entity.getY() - entity.yo) > 0.02D;
    }

    private void tickClient(Level level, BlockPos pos) {
        this.leanO = this.lean;
        this.retractO = this.retract;
        this.flickO = this.flick;
        this.trackYawO = this.trackYaw;
        Vec3 center = Vec3.atCenterOf(pos);
        Player nearest = level.getNearestPlayer(center.x, center.y, center.z, TRACK_RANGE, entity -> !entity.isSpectator() && !entity.isShiftKeyDown() && !entity.isInvisible());
        float targetLean = 0.0F;
        float targetRetract = this.startledTicks > 0 ? 1.0F : 0.0F;
        if (this.startledTicks > 0) {
            this.startledTicks--;
        }
        if (nearest != null) {
            double distance = Math.sqrt(nearest.distanceToSqr(center));
            targetLean = (float) Mth.clamp(1.0D - distance / TRACK_RANGE, 0.0D, 1.0D);
            if (distance <= RETRACT_RANGE) {
                targetRetract = 1.0F;
            }
            Vec3 at = nearest.position();
            float yaw = (float) Math.toDegrees(Math.atan2(at.z - center.z, at.x - center.x));
            this.trackYaw = rotLerp(this.trackYaw, yaw, 0.15F);
            if (this.lastTrackedPos != null && at.distanceToSqr(this.lastTrackedPos) > 0.0025D && this.flickCooldown <= 0 && this.flickDelay < 0) {
                this.flickDelay = (int) (distance * 1.5D);
            }
            this.lastTrackedPos = at;
        } else {
            this.lastTrackedPos = null;
        }
        if (this.flickCooldown > 0) {
            this.flickCooldown--;
        }
        if (this.flickDelay >= 0 && this.flickDelay-- == 0) {
            this.flickVelocity += 0.55F;
            this.flickCooldown = FLICK_COOLDOWN;
        }
        this.flickVelocity += -this.flick * 0.35F;
        this.flickVelocity *= 0.72F;
        this.flick += this.flickVelocity;
        this.lean += (targetLean - this.lean) * 0.1F;
        float retractSpeed = targetRetract > this.retract ? 0.45F : 0.03F;
        this.retract += (targetRetract - this.retract) * retractSpeed;
    }

    private static float rotLerp(float from, float to, float amount) {
        return from + Mth.wrapDegrees(to - from) * amount;
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id != REPORT_EVENT) {
            return super.triggerEvent(id, param);
        }
        this.flickVelocity += 1.4F;
        this.flickCooldown = FLICK_COOLDOWN;
        if (this.level != null && this.level.isClientSide) {
            Direction facing = this.getBlockState().hasProperty(AntennaeBlock.FACING) ? this.getBlockState().getValue(AntennaeBlock.FACING) : Direction.UP;
            double reach = this.getBlockState().getBlock() instanceof TallAntennaeBlock ? 1.7D : 0.85D;
            Vec3 tip = Vec3.atCenterOf(this.worldPosition).add(facing.getStepX() * (reach - 0.5D), facing.getStepY() * (reach - 0.5D), facing.getStepZ() * (reach - 0.5D));
            for (int i = 0; i < 14; i++) {
                this.level.addParticle(REPORT_DUST,
                        tip.x + (this.level.random.nextDouble() - 0.5D) * 0.6D,
                        tip.y + (this.level.random.nextDouble() - 0.5D) * 0.6D,
                        tip.z + (this.level.random.nextDouble() - 0.5D) * 0.6D,
                        0.0D, 0.0D, 0.0D);
            }
            if (param == 1) {
                for (int i = 1; i <= 10; i++) {
                    this.level.addParticle(REPORT_DUST, tip.x, tip.y + i * 0.4D, tip.z, 0.0D, 0.0D, 0.0D);
                }
            }
        }
        return true;
    }

    public void startle() {
        this.startledTicks = 40;
    }

    public float seed() {
        return this.seed;
    }

    public float lean(float partialTick) {
        return Mth.lerp(partialTick, this.leanO, this.lean);
    }

    public float retract(float partialTick) {
        return Mth.lerp(partialTick, this.retractO, this.retract);
    }

    public float flick(float partialTick) {
        return Mth.lerp(partialTick, this.flickO, this.flick);
    }

    public float trackYaw(float partialTick) {
        return this.trackYawO + Mth.wrapDegrees(this.trackYaw - this.trackYawO) * partialTick;
    }
}
