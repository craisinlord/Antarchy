package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.horde.CavarynHordeManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class AntzillaFeeding {
    public static final int FEEDINGS = 3;
    private static final Identifier SWELL = Antarchy.id("antzilla_swell");
    private static final SoundEvent DIRT_BREAK = SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace("block.rooted_dirt.break"));
    private static final double SWELL_PER_FEEDING = 0.35D;
    private static final int DIG_TICKS = 40;
    static final int ROOM_RADIUS = 23;
    static final int ROOM_HEIGHT = 24;
    private static final int ROOM_STEP = 3;

    private final PathfinderMob ant;
    private int feedings;
    private int digging;

    public AntzillaFeeding(PathfinderMob ant) {
        this.ant = ant;
    }

    public boolean fed() {
        return this.feedings > 0;
    }

    @Nullable
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (this.digging > 0) {
            return InteractionResult.CONSUME;
        }
        boolean food = stack.is(AntarchyTags.Items.ANTZILLA_FOOD);
        if ((food || stack.is(AntarchyObjects.FISSION_HEART.get())) && !CavarynHordeManager.isCavaryn(this.ant.level())) {
            if (!this.ant.level().isClientSide()) {
                this.ant.playSound(SoundEvents.VILLAGER_NO, 1.0F, 1.6F);
                player.sendOverlayMessage(Component.translatable(food ? "message.antarchy.antzilla_food.not_in_cavaryn" : "message.antarchy.fission_heart.not_in_cavaryn"));
            }
            return this.ant.level().isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        }
        if (food) {
            if (!this.ant.level().isClientSide()) {
                this.eat(player, stack);
            }
            return this.ant.level().isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        }
        if (stack.is(AntarchyObjects.FISSION_HEART.get())) {
            if (!this.ant.level().isClientSide()) {
                if (this.feedings >= FEEDINGS) {
                    this.takeHeart(player, stack);
                } else {
                    player.sendOverlayMessage(Component.translatable("message.antarchy.fission_heart.not_ready", FEEDINGS - this.feedings));
                }
            }
            return this.ant.level().isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        }
        return stack.isEmpty() && this.fed() ? InteractionResult.PASS : null;
    }

    private void eat(Player player, ItemStack stack) {
        stack.consume(1, player);
        if (this.feedings >= FEEDINGS) {
            this.burst();
            return;
        }
        this.feedings++;
        this.swell();
        this.ant.playSound(SoundEvents.GENERIC_EAT.value(), 1.0F, 0.6F);
        this.puff(12);
        if (this.ant.level() instanceof ServerLevel level) {
            new AntzillaEffects(level).fed(this.ant.position(), this.ant.getScale());
        }
    }

    private void burst() {
        if (this.ant.level() instanceof ServerLevel level) {
            level.sendParticles(AntzillaEffects.acid(), this.ant.getX(), this.ant.getY() + 0.5D, this.ant.getZ(), 60, 0.8D, 0.6D, 0.8D, 0.05D);
        }
        this.ant.playSound(SoundEvents.SLIME_SQUISH, 1.5F, 0.5F);
        if (this.ant.level() instanceof ServerLevel level) {
            this.ant.kill(level);
        }
    }

    private void takeHeart(Player player, ItemStack stack) {
        if (this.ant.level().getDifficulty() == Difficulty.PEACEFUL) {
            this.refuse(player, "peaceful");
            return;
        }
        if (!AntzillaEntity.canBuildArena() && !this.roomAbove()) {
            this.refuse(player, "no_room");
            return;
        }
        stack.consume(1, player);
        this.digging = DIG_TICKS;
        if (this.ant.level() instanceof ServerLevel level) {
            new AntzillaEffects(level).heartTaken(this.ant.position());
        }
        this.ant.getNavigation().stop();
        this.ant.playSound(SoundEvents.WARDEN_HEARTBEAT, 2.0F, 0.7F);
    }

    private void refuse(Player player, String reason) {
        this.ant.playSound(SoundEvents.VILLAGER_NO, 1.0F, 0.5F);
        this.puff(6);
        player.sendOverlayMessage(Component.translatable("message.antarchy.fission_heart." + reason));
    }

    private boolean roomAbove() {
        return hasRoom(this.ant.level(), this.ant.blockPosition());
    }

    public static boolean hasRoom(Level level, BlockPos center) {
        for (int dx = -ROOM_RADIUS; dx <= ROOM_RADIUS; dx += ROOM_STEP) {
            for (int dz = -ROOM_RADIUS; dz <= ROOM_RADIUS; dz += ROOM_STEP) {
                if (dx * dx + dz * dz > ROOM_RADIUS * ROOM_RADIUS) {
                    continue;
                }
                for (int dy = 0; dy < ROOM_HEIGHT; dy += ROOM_STEP) {
                    BlockPos at = center.offset(dx, dy, dz);
                    if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    public void tick() {
        if (this.digging <= 0 || !(this.ant.level() instanceof ServerLevel level)) {
            return;
        }
        this.ant.getNavigation().stop();
        this.ant.setDeltaMovement(Vec3.ZERO);
        if (this.digging % 5 == 0) {
            this.ant.playSound(DIRT_BREAK, 1.0F, 0.6F);
            this.puff(8);
        }
        if (--this.digging == 0) {
            BlockPos at = this.ant.blockPosition();
            new AntzillaEffects(level).groundOpens(this.ant.position());
            this.ant.discard();
            AntzillaEntity.summon(level, at, AntzillaEntity.Arrival.SUMMONED);
        }
    }

    private void swell() {
        AttributeInstance scale = this.ant.getAttribute(Attributes.SCALE);
        if (scale != null) {
            scale.addOrReplacePermanentModifier(new AttributeModifier(SWELL, this.feedings * SWELL_PER_FEEDING, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    private void puff(int count) {
        if (this.ant.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.ant.getX(), this.ant.getY() + this.ant.getBbHeight(), this.ant.getZ(),
                    count, 0.4D, 0.3D, 0.4D, 0.0D);
            level.sendParticles(AntzillaEffects.acid(), this.ant.getX(), this.ant.getY() + 0.3D, this.ant.getZ(), count, 0.5D, 0.2D, 0.5D, 0.0D);
        }
    }

    public void save(CompoundTag tag) {
        if (this.feedings > 0) {
            tag.putInt("AntzillaFeedings", this.feedings);
        }
        if (this.digging > 0) {
            tag.putInt("AntzillaDigging", this.digging);
        }
    }

    public void load(CompoundTag tag) {
        this.feedings = Math.min(FEEDINGS, tag.getIntOr("AntzillaFeedings", 0));
        this.digging = tag.getIntOr("AntzillaDigging", 0);
    }
}
