package com.craisinlord.antarchy.content.block.entity;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyObjects;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class StatueBlockEntity extends BlockEntity {
    public static final String ENTITY_TYPE_TAG = "EntityType";
    public static final String ENTITY_DATA_TAG = "EntityData";
    public static final String POSE_TAG = "Pose";
    public static final String BONES_TAG = "Bones";

    private static final double MIN_SHAPE_SIZE = 0.25D;
    private static final double MAX_SHAPE_HEIGHT = 1.5D;
    private static final String[] STRIPPED_ENTITY_KEYS = {
            "UUID", "Motion", "Fire", "Air", "FallDistance", "HurtTime", "DeathTime", "HurtByTimestamp",
            "Passengers", "leash", "Leash", "active_effects", "Brain", "PortalCooldown", "Glowing", "OnGround"
    };

    @Nullable
    private ResourceLocation entityTypeId;
    @Nullable
    private CompoundTag entityData;
    private StatuePose pose = StatuePose.DEFAULT;
    @Nullable
    private CompoundTag bones;
    private VoxelShape shape = Shapes.block();
    private int dataVersion;

    private transient int clientVersion = -1;
    @Nullable
    private transient Entity clientDisplayEntity;

    public StatueBlockEntity(BlockPos pos, BlockState blockState) {
        super(AntarchyObjects.STATUE_BLOCK_ENTITY.get(), pos, blockState);
    }

    public static CompoundTag captureEntityData(Entity entity) {
        CompoundTag tag = new CompoundTag();
        entity.saveWithoutId(tag);
        for (String key : STRIPPED_ENTITY_KEYS) {
            tag.remove(key);
        }
        return tag;
    }

    public static CompoundTag writeStatueData(ResourceLocation entityTypeId, CompoundTag entityData, StatuePose pose, @Nullable CompoundTag bones) {
        CompoundTag tag = new CompoundTag();
        tag.putString(ENTITY_TYPE_TAG, entityTypeId.toString());
        tag.put(ENTITY_DATA_TAG, entityData.copy());
        tag.put(POSE_TAG, pose.save());
        if (bones != null) {
            tag.put(BONES_TAG, bones.copy());
        }
        return tag;
    }

    public static ItemStack createStack(ResourceLocation entityTypeId, CompoundTag entityData, StatuePose pose, @Nullable CompoundTag bones) {
        ItemStack stack = new ItemStack(AntarchyObjects.STATUE_ITEM.get());
        BlockItem.setBlockEntityData(stack, AntarchyObjects.STATUE_BLOCK_ENTITY.get(), writeStatueData(entityTypeId, entityData, pose, bones));
        return stack;
    }

    @Nullable
    public static Entity createDisplayEntity(Level level, @Nullable ResourceLocation entityTypeId, @Nullable CompoundTag entityData, StatuePose pose) {
        if (level == null || entityTypeId == null || entityData == null) {
            return null;
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(entityTypeId).orElse(null);
        if (type == null) {
            return null;
        }

        CompoundTag savedData = entityData.copy();
        savedData.putString("id", entityTypeId.toString());
        Entity entity;
        try {
            entity = EntityType.loadEntityRecursive(savedData, level, loaded -> loaded);
        } catch (RuntimeException exception) {
            Antarchy.LOGGER.warn("Could not load {} for a statue", entityTypeId, exception);
            return null;
        }
        if (entity == null) {
            return null;
        }

        entity.setUUID(UUID.randomUUID());
        entity.setNoGravity(true);
        entity.noPhysics = true;
        entity.setSilent(true);
        entity.clearFire();
        entity.setGlowingTag(false);
        entity.setCustomNameVisible(false);
        if (entity instanceof Mob mob) {
            mob.setNoAi(true);
        }
        pose.applyFrozenState(entity);
        return entity;
    }

    public void setStatue(ResourceLocation entityTypeId, CompoundTag entityData, StatuePose pose, @Nullable CompoundTag bones) {
        this.entityTypeId = entityTypeId;
        this.entityData = entityData.copy();
        this.pose = pose;
        this.bones = bones == null ? null : bones.copy();
        this.refreshDerivedState();
        this.syncToClients();
    }

    public void setBones(CompoundTag bones) {
        this.bones = bones.copy();
        this.refreshDerivedState();
        this.syncToClients();
    }

    private void syncToClients() {
        this.setChanged();
        if (this.level != null) {
            BlockState state = this.getBlockState();
            this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    public ItemStack toItemStack() {
        if (this.entityTypeId == null || this.entityData == null) {
            return new ItemStack(AntarchyObjects.STATUE_ITEM.get());
        }
        return createStack(this.entityTypeId, this.entityData, this.pose, this.bones);
    }

    public StatuePose pose() {
        return this.pose;
    }

    @Nullable
    public CompoundTag bones() {
        return this.bones;
    }

    public VoxelShape shape() {
        return this.shape;
    }

    public AABB renderBounds() {
        double halfWidth = Math.max(0.5D, this.pose.width() * 0.5D + 0.5D);
        double height = Math.max(1.0D, this.pose.height() + 0.5D);
        double x = this.worldPosition.getX() + 0.5D;
        double z = this.worldPosition.getZ() + 0.5D;
        double y = this.worldPosition.getY();
        return new AABB(x - halfWidth, y - 0.5D, z - halfWidth, x + halfWidth, y + height, z + halfWidth);
    }

    @Nullable
    public Entity getOrCreateClientDisplayEntity(Level level) {
        if (level == null || !level.isClientSide) {
            return null;
        }
        if (this.clientDisplayEntity != null && this.clientVersion == this.dataVersion) {
            return this.clientDisplayEntity;
        }
        this.clientVersion = this.dataVersion;
        this.clientDisplayEntity = createDisplayEntity(level, this.entityTypeId, this.entityData, this.pose);
        return this.clientDisplayEntity;
    }

    private void refreshDerivedState() {
        double width = Mth.clamp(this.pose.width(), MIN_SHAPE_SIZE, 1.0D);
        double height = Mth.clamp(this.pose.height(), MIN_SHAPE_SIZE, MAX_SHAPE_HEIGHT);
        double inset = (1.0D - width) * 0.5D;
        this.shape = Shapes.box(inset, 0.0D, inset, 1.0D - inset, height, 1.0D - inset);
        this.clientDisplayEntity = null;
        this.dataVersion++;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (this.entityTypeId != null && this.entityData != null) {
            tag.merge(writeStatueData(this.entityTypeId, this.entityData, this.pose, this.bones));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.entityTypeId = tag.contains(ENTITY_TYPE_TAG, Tag.TAG_STRING) ? ResourceLocation.tryParse(tag.getString(ENTITY_TYPE_TAG)) : null;
        this.entityData = tag.contains(ENTITY_DATA_TAG, Tag.TAG_COMPOUND) ? tag.getCompound(ENTITY_DATA_TAG).copy() : null;
        this.pose = tag.contains(POSE_TAG, Tag.TAG_COMPOUND) ? StatuePose.load(tag.getCompound(POSE_TAG)) : StatuePose.DEFAULT;
        this.bones = tag.contains(BONES_TAG, Tag.TAG_COMPOUND) ? StatueBones.sanitize(tag.getCompound(BONES_TAG)) : null;
        this.refreshDerivedState();
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
