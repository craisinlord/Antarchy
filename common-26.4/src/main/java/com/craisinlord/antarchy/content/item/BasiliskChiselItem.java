package com.craisinlord.antarchy.content.item;

import com.craisinlord.antarchy.content.util.BlockSounds;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.block.StatueBlock;
import com.craisinlord.antarchy.content.block.entity.StatueBlockEntity;
import com.craisinlord.antarchy.content.block.entity.StatuePose;
import com.craisinlord.antarchy.mixins.AbstractHorseInventoryAccessor;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.animal.equine.AbstractChestedHorse;
import net.minecraft.world.entity.npc.InventoryCarrier;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;

public class BasiliskChiselItem extends Item {
    private static final TagKey<EntityType<?>> BOSS_TAG = TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("c", "bosses"));
    private static final int COOLDOWN_TICKS = 20;

    public BasiliskChiselItem(Properties properties) {
        super(properties);
    }

    public static InteractionResult tryPetrify(Player player, InteractionHand hand, Entity target) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof BasiliskChiselItem) || player.isSpectator()) {
            return InteractionResult.PASS;
        }
        if (!(target instanceof Mob mob) || !mob.isAlive() || mob.isDeadOrDying()) {
            return InteractionResult.PASS;
        }
        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.FAIL;
        }
        if (isImmune(mob, player)) {
            if (!player.level().isClientSide()) {
                player.sendOverlayMessage(Component.translatable("item.antarchy.basilisk_chisel.resists", mob.getDisplayName()).withStyle(ChatFormatting.GRAY));
            }
            return InteractionResult.FAIL;
        }
        if (!player.mayBuild()) {
            return InteractionResult.PASS;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            StatueBoneSync.captureOnClient(mob);
            return InteractionResult.SUCCESS;
        }
        if (!level.mayInteract(player, mob.blockPosition())) {
            return InteractionResult.FAIL;
        }

        petrify(level, mob, player);
        player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
        player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
        stack.hurtAndBreak(1, player, hand);
        return InteractionResult.SUCCESS;
    }

    private static boolean isImmune(Mob mob, Player player) {
        if (mob.is(BOSS_TAG) || mob.is(AntarchyTags.Entities.STATUE_BLACKLIST)) {
            return true;
        }
        if (mob instanceof OwnableEntity ownable) {
            EntityReference<LivingEntity> owner = ownable.getOwnerReference();
            return owner != null && !owner.getUUID().equals(player.getUUID());
        }
        return false;
    }

    private static void dropHiddenInventory(ServerLevel level, Mob mob) {
        if (mob instanceof InventoryCarrier carrier) {
            for (ItemStack item : carrier.getInventory().removeAllItems()) {
                dropItem(level, mob, item);
            }
        }

        if (mob instanceof AbstractChestedHorse horse && horse.hasChest()) {
            SimpleContainer inventory = ((AbstractHorseInventoryAccessor) horse).antarchy$inventory();
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                dropItem(level, mob, inventory.removeItemNoUpdate(slot));
            }
        }
        if (mob instanceof Container container) {
            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                dropItem(level, mob, container.removeItemNoUpdate(slot));
            }
        }
    }

    private static void dropItem(ServerLevel level, Mob mob, ItemStack item) {
        if (!item.isEmpty()) {
            Containers.dropItemStack(level, mob.getX(), mob.getY() + 0.5D, mob.getZ(), item);
        }
    }

    private static void petrify(ServerLevel level, Mob mob, Player player) {
        Identifier typeId = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        StatuePose pose = StatuePose.capture(mob);
        int rotation = RotationSegment.convertToSegment(mob.yBodyRot);
        BlockPos pos = mob.blockPosition();
        int entityId = mob.getId();
        CompoundTag bones = StatueBoneSync.consumePending(player, entityId);
        double centerY = mob.getY() + mob.getBbHeight() * 0.5D;
        double spread = Math.max(0.25D, mob.getBbWidth() * 0.5D);

        mob.ejectPassengers();
        mob.stopRiding();
        dropHiddenInventory(level, mob);
        mob.dropLeash();
        CompoundTag entityData = StatueBlockEntity.captureEntityData(mob);

        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                mob.getX(), centerY, mob.getZ(), 40, spread, mob.getBbHeight() * 0.4D, spread, 0.1D);
        level.playSound(null, mob.getX(), centerY, mob.getZ(), BlockSounds.vanilla("block.basalt.place"), SoundSource.PLAYERS, 1.2F, 0.6F);
        mob.discard();

        BlockState statueState = AntarchyObjects.STATUE_BLOCK.get().defaultBlockState()
                .setValue(StatueBlock.ROTATION, rotation)
                .setValue(StatueBlock.WATERLOGGED, level.getFluidState(pos).getType() == Fluids.WATER);
        if (level.getBlockState(pos).canBeReplaced() && level.setBlock(pos, statueState, Block.UPDATE_ALL)
                && level.getBlockEntity(pos) instanceof StatueBlockEntity statue) {
            statue.setStatue(typeId, entityData, pose, bones);
            level.gameEvent(player, GameEvent.BLOCK_PLACE, pos);
            if (bones == null) {
                StatueBoneSync.recordStatue(player, entityId, level, pos);
            }
            return;
        }
        Block.popResource(level, pos, StatueBlockEntity.createStack(typeId, entityData, pose, bones));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("item.antarchy.basilisk_chisel.desc").withStyle(ChatFormatting.GRAY));
    }
}
