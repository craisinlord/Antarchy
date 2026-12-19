package com.craisinlord.antarchy.content.entity.swarm;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.damage.AntarchyDamageTypes;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.antarchy.content.util.BlockBreakPermission;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class AntWave {
    private static final double HALF_WIDTH = 2.3D;
    private static final double FRONT = 2.0D;
    private static final double LEAD_TICKS = 4.0D;
    private static final double MOVING = 0.15D;
    private static final int ROLLING_TICKS = 10;
    private static final int TALL = 5;
    private static final int TALLEST_TREE = 24;
    private static final int MOST_SMASHED = 90;
    private static final int MOST_FLUNG = 4;
    private static final int MOST_CRACKS = 3;
    private static final int TRAMPLE_AGAIN_TICKS = 10;
    private static final int ASK_AGAIN_TICKS = 100;

    private final Int2IntOpenHashMap trampled = new Int2IntOpenHashMap();
    private final LongOpenHashSet refused = new LongOpenHashSet();
    @Nullable
    private Vec3 last;
    private int ticks;
    private int rolling;

    static boolean smashes(ServerPlayer rider) {
        return AntarchySettings.antzillaArmorWaveBreaksBlocks() && rider.mayBuild()
                && ((ServerLevel) rider.level()).getGameRules().get(GameRules.MOB_GRIEFING);
    }

    void roll(ServerPlayer rider, boolean smashes) {
        ServerLevel level = ((ServerLevel) rider.level());
        this.ticks++;
        if (this.ticks % ASK_AGAIN_TICKS == 0) {
            this.refused.clear();
        }
        Vec3 now = rider.position();
        Vec3 moved = this.last == null ? Vec3.ZERO : now.subtract(this.last).multiply(1.0D, 0.0D, 1.0D);
        this.last = now;
        double pace = Math.min(moved.length(), 2.0D);
        Vec3 ahead = pace > MOVING ? moved.normalize() : Vec3.directionFromRotation(0.0F, rider.getYRot());
        double floor = AntWaveGround.footing(level, now.x, now.z, now.y - AntWaveRide.HEIGHT, smashes, 4, 4);
        double base = Double.isNaN(floor) ? now.y - AntWaveRide.HEIGHT : Math.min(floor, now.y);

        this.rolling = pace > MOVING ? ROLLING_TICKS : this.rolling - 1;
        if (smashes && this.rolling > 0) {
            this.smash(level, rider, now, ahead, base, FRONT + Math.max(pace, 0.4D) * LEAD_TICKS);
        }
        this.trample(level, rider, now, ahead, base, pace);
        this.rumble(level, now, ahead, base);
    }

    private void smash(ServerLevel level, ServerPlayer rider, Vec3 at, Vec3 ahead, double base, double reach) {
        Set<BlockPos> hit = this.inTheWay(level, at, ahead, base, reach);
        List<ItemStack> loot = new ArrayList<>();
        int smashed = 0;
        int flung = 0;
        for (BlockPos pos : hit) {
            if (smashed >= MOST_SMASHED) {
                break;
            }
            BlockState state = level.getBlockState(pos);
            if (!AntWaveGround.smashable(level, pos, state) || this.refused.contains(pos.asLong()) || !level.mayInteract(rider, pos)) {
                continue;
            }
            if (!BlockBreakPermission.ask(level, rider, pos, state)) {
                this.refused.add(pos.asLong());
                continue;
            }
            if (level.getBlockState(pos) != state) {
                continue;
            }
            Block.getDrops(state, level, pos, null, rider, ItemStack.EMPTY).forEach(stack -> merge(loot, stack));
            if (smashed < MOST_CRACKS) {
                level.levelEvent(2001, pos, Block.getId(state));
            }
            if (flung < MOST_FLUNG && state.isCollisionShapeFullBlock(level, pos) && rider.getRandom().nextInt(4) == 0) {
                fling(level, rider, pos, state, ahead);
                flung++;
            } else {
                level.setBlock(pos, state.getFluidState().createLegacyBlock(), Block.UPDATE_ALL);
            }
            smashed++;
        }
        BlockPos pile = BlockPos.containing(at);
        loot.forEach(stack -> Block.popResource(level, pile, stack));
    }

    private Set<BlockPos> inTheWay(ServerLevel level, Vec3 at, Vec3 ahead, double base, double reach) {
        Set<BlockPos> hit = new LinkedHashSet<>();
        int bottom = Mth.ceil(base - 0.01D);
        for (double along = -1.0D; along <= reach; along += 0.7D) {
            for (double across = -HALF_WIDTH; across <= HALF_WIDTH; across += 0.7D) {
                int x = Mth.floor(at.x + ahead.x * along - ahead.z * across);
                int z = Mth.floor(at.z + ahead.z * along + ahead.x * across);
                for (int y = bottom; y < bottom + TALL; y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    if (AntWaveGround.smashable(level, pos, state) && hit.add(pos) && state.is(BlockTags.LOGS)) {
                        fell(level, pos, hit);
                    }
                }
            }
        }
        return hit;
    }

    private static void fell(ServerLevel level, BlockPos log, Set<BlockPos> hit) {
        BlockPos.MutableBlockPos pos = log.mutable();
        for (int i = 0; i < TALLEST_TREE; i++) {
            if (!level.getBlockState(pos.move(0, 1, 0)).is(BlockTags.LOGS)) {
                return;
            }
            hit.add(pos.immutable());
        }
    }

    private static void fling(ServerLevel level, ServerPlayer rider, BlockPos pos, BlockState state, Vec3 ahead) {
        FallingBlockEntity block = FallingBlockEntity.fall(level, pos, state);
        block.dropItem = false;
        block.disableDrop();
        double aside = rider.getRandom().nextDouble() - 0.5D;
        block.setDeltaMovement(ahead.x * 1.1D - ahead.z * aside, 0.45D + rider.getRandom().nextDouble() * 0.4D, ahead.z * 1.1D + ahead.x * aside);
        block.needsSync = true;
    }

    private static void merge(List<ItemStack> loot, ItemStack extra) {
        for (ItemStack stack : loot) {
            if (ItemStack.isSameItemSameComponents(stack, extra)) {
                int moved = Math.min(extra.getCount(), stack.getMaxStackSize() - stack.getCount());
                stack.grow(moved);
                extra.shrink(moved);
            }
            if (extra.isEmpty()) {
                return;
            }
        }
        loot.add(extra);
    }

    private void trample(ServerLevel level, ServerPlayer rider, Vec3 at, Vec3 ahead, double base, double pace) {
        this.trampled.int2IntEntrySet().removeIf(entry -> entry.getIntValue() <= this.ticks);
        if (pace <= MOVING) {
            return;
        }
        Vec3 side = new Vec3(-ahead.z, 0.0D, ahead.x);
        double reach = FRONT + pace;
        AABB area = new AABB(at.x, base - 1.0D, at.z, at.x, base + TALL, at.z).inflate(reach + 1.0D, 0.0D, reach + 1.0D);
        float damage = (float) AntarchySettings.antzillaArmorWaveDamage();
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, living -> AntSwarmEntity.canBite(rider, living))) {
            Vec3 offset = victim.position().subtract(at);
            double along = offset.dot(ahead);
            double across = offset.dot(side);
            double girth = victim.getBbWidth() / 2.0D;
            if (along < -1.5D - girth || along > reach + girth || Math.abs(across) > HALF_WIDTH + girth
                    || this.trampled.containsKey(victim.getId())) {
                continue;
            }
            this.trampled.put(victim.getId(), this.ticks + TRAMPLE_AGAIN_TICKS);
            if (damage > 0.0F) {
                victim.hurtServer(level, AntarchyDamageTypes.source(level, AntarchyDamageTypes.ANTZILLA_SWARM_BITE, rider), damage);
            }
            double give = 1.0D - Math.clamp(victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0.0D, 1.0D);
            if (give > 0.0D) {
                Vec3 toss = ahead.scale(pace * 1.1D + 0.3D).add(side.scale(Math.signum(across) * 0.5D)).scale(give);
                victim.setDeltaMovement(toss.x, 0.75D * give, toss.z);
                victim.needsSync = true;
                EntityMotionSync.mark(victim);
            }
        }
    }

    private void rumble(ServerLevel level, Vec3 at, Vec3 ahead, double base) {
        if (this.ticks % 3 == 0) {
            level.playSound(null, at.x, base, at.z, SoundEvents.SILVERFISH_STEP, SoundSource.PLAYERS, 1.4F, 0.55F + level.getRandom().nextFloat() * 0.3F);
        }
        Vec3 front = at.add(ahead.scale(FRONT));
        BlockState ground = level.getBlockState(BlockPos.containing(front.x, base - 0.1D, front.z));
        if (!ground.getFluidState().isEmpty()) {
            level.sendParticles(ParticleTypes.SPLASH, front.x, base + 0.2D, front.z, 12, 1.4D, 0.1D, 1.4D, 0.1D);
        } else if (!ground.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), front.x, base + 0.2D, front.z, 8, 1.4D, 0.2D, 1.4D, 0.1D);
        }
    }
}
