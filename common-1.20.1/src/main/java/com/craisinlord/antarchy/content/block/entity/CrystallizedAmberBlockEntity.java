package com.craisinlord.antarchy.content.block.entity;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.advancement.AntarchyAdvancements;
import com.craisinlord.antarchy.content.block.CrystallizedAmberBlock;
import com.craisinlord.antarchy.content.brood.BroodCathedralMap;
import com.craisinlord.antarchy.content.horde.CavarynHordeManager;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class CrystallizedAmberBlockEntity extends BlockEntity {
    public static final ResourceLocation CONTENTS_TABLE = Antarchy.id("amber/contents");
    private static final int BRUSHES_TO_FREE = 10;
    private static final int ITEM_ATTENTION = 2;
    private static final int CREATURE_ATTENTION = 5;
    private static final int DAZE_TICKS = 40;

    private boolean natural;
    private boolean rolled = true;
    private ItemStack contents = ItemStack.EMPTY;
    private int brushCount;
    private long brushCountResetsAtTick;
    private long coolDownEndsAtTick;
    @Nullable
    private Entity displayEntity;
    private ItemStack displayEntityFor = ItemStack.EMPTY;
    @Nullable
    private BlockPos specimenOrigin;
    private Vec3i specimenSize = Vec3i.ZERO;
    private int specimenTotal;
    private float specimenYaw;
    private ItemStack specimen = ItemStack.EMPTY;

    public CrystallizedAmberBlockEntity(BlockPos pos, BlockState state) {
        super(AntarchyObjects.CRYSTALLIZED_AMBER_BLOCK_ENTITY.get(), pos, state);
    }

    public void markNatural() {
        this.natural = true;
        this.rolled = false;
        this.contents = ItemStack.EMPTY;
    }

    public ItemStack contents() {
        return this.contents;
    }

    public void markSpecimen(BlockPos origin, Vec3i size, int total, ItemStack egg, float yaw) {
        this.natural = false;
        this.rolled = true;
        this.contents = ItemStack.EMPTY;
        this.specimenOrigin = origin.immutable();
        this.specimenSize = size;
        this.specimenTotal = total;
        this.specimen = egg.copyWithCount(1);
        this.specimenYaw = yaw;
        this.setChanged();
    }

    public boolean isSpecimen() {
        return this.specimenOrigin != null && !this.specimen.isEmpty();
    }

    @Nullable
    public BlockPos specimenOrigin() {
        return this.specimenOrigin;
    }

    public Vec3i specimenSize() {
        return this.specimenSize;
    }

    public float specimenYaw() {
        return this.specimenYaw;
    }

    public boolean sameSpecimen(CrystallizedAmberBlockEntity other) {
        return this.isSpecimen() && other.isSpecimen() && this.specimenOrigin.equals(other.specimenOrigin);
    }

    @Nullable
    public CrystallizedAmberBlockEntity specimenAnchor(Level level) {
        if (!this.isSpecimen()) {
            return null;
        }
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = 0; x < this.specimenSize.getX(); x++) {
            for (int y = 0; y < this.specimenSize.getY(); y++) {
                for (int z = 0; z < this.specimenSize.getZ(); z++) {
                    cursor.setWithOffset(this.specimenOrigin, x, y, z);
                    if (level.getBlockEntity(cursor) instanceof CrystallizedAmberBlockEntity member && this.sameSpecimen(member)) {
                        return member;
                    }
                }
            }
        }
        return null;
    }

    public boolean holdsCreature() {
        return this.contents.getItem() instanceof SpawnEggItem;
    }

    private void ensureRolled() {
        if (this.rolled || !(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        this.rolled = true;
        if (this.natural) {
            LootTable table = serverLevel.getServer().getLootData().getLootTable(CONTENTS_TABLE);
            LootParams params = new LootParams.Builder(serverLevel)
                    .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(this.worldPosition))
                    .create(LootContextParamSets.CHEST);
            long seed = serverLevel.getSeed() ^ (this.worldPosition.asLong() * 0x9E3779B97F4A7C15L);
            List<ItemStack> rolledItems = table.getRandomItems(params, seed);
            this.contents = ItemStack.EMPTY;
            for (ItemStack stack : rolledItems) {
                if (!stack.isEmpty()) {
                    this.contents = stack.copy();
                    break;
                }
            }
        }
        this.setChanged();
    }

    public boolean brush(long gameTime, Player player, Direction direction, int cooldown) {
        this.ensureRolled();
        this.brushCountResetsAtTick = gameTime + 40L;
        if (gameTime < this.coolDownEndsAtTick || !(this.level instanceof ServerLevel serverLevel)) {
            return false;
        }
        this.coolDownEndsAtTick = gameTime + cooldown;
        if (this.isSpecimen()) {
            this.brushCount++;
            if (this.brushCount >= BRUSHES_TO_FREE) {
                this.breakSpecimenMember(serverLevel, player);
                awardBrushing(player);
                return true;
            }
            this.crackFromBrush(serverLevel);
            return false;
        }
        if (this.contents.isEmpty()) {
            return false;
        }
        this.brushCount++;
        if (this.brushCount >= BRUSHES_TO_FREE) {
            this.release(serverLevel, player, direction);
            awardBrushing(player);
            return true;
        }
        this.crackFromBrush(serverLevel);
        return false;
    }

    private static void awardBrushing(Player player) {
        if (player instanceof ServerPlayer serverPlayer && !player.isCreative() && !player.isSpectator()) {
            AntarchyAdvancements.award(serverPlayer,
                    Antarchy.id("delicate_touch"));
        }
    }

    private void crackFromBrush(ServerLevel serverLevel) {
        serverLevel.scheduleTick(this.worldPosition, this.getBlockState().getBlock(), 2);
        int before = stageFor(this.brushCount - 1);
        this.updateStage();
        if (stageFor(this.brushCount) > before) {
            serverLevel.playSound(null, this.worldPosition, AntarchySoundEvents.AMBER_CRACK.get(), SoundSource.BLOCKS, 0.8F, 0.9F + stageFor(this.brushCount) * 0.05F);
        }
        this.setChanged();
    }

    private void breakSpecimenMember(ServerLevel level, Player player) {
        BlockPos pos = this.worldPosition;
        BlockPos origin = this.specimenOrigin;
        Vec3i size = this.specimenSize;
        ItemStack egg = this.specimen.copy();
        float yaw = this.specimenYaw;
        level.levelEvent(2001, pos, Block.getId(this.getBlockState()));
        level.removeBlock(pos, false);
        shatterSpecimen(level, origin, size, egg, yaw, player, pos);
    }

    private static void shatterSpecimen(ServerLevel level, BlockPos origin, Vec3i size, ItemStack egg, float yaw, @Nullable Player player, BlockPos removed) {
        List<BlockPos> remaining = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = 0; x < size.getX(); x++) {
            for (int y = 0; y < size.getY(); y++) {
                for (int z = 0; z < size.getZ(); z++) {
                    cursor.setWithOffset(origin, x, y, z);
                    if (cursor.equals(removed)) {
                        continue;
                    }
                    if (level.getBlockEntity(cursor) instanceof CrystallizedAmberBlockEntity member && member.isSpecimen() && origin.equals(member.specimenOrigin)) {
                        remaining.add(cursor.immutable());
                    }
                }
            }
        }
        for (BlockPos member : remaining) {
            BlockState state = level.getBlockState(member);
            if (level.getBlockEntity(member) instanceof CrystallizedAmberBlockEntity amber) {
                amber.specimen = ItemStack.EMPTY;
                amber.specimenOrigin = null;
            }
            level.levelEvent(2001, member, Block.getId(state));
            level.removeBlock(member, false);
        }
        Vec3 center = new Vec3(origin.getX() + size.getX() / 2.0D, origin.getY(), origin.getZ() + size.getZ() / 2.0D);
        level.playSound(null, BlockPos.containing(center), AntarchySoundEvents.AMBER_SHATTER.get(), SoundSource.BLOCKS, 1.4F, 0.8F);
        wake(level, egg, center, yaw, origin, player);
    }

    public void checkReset() {
        if (this.level == null) {
            return;
        }
        if (this.brushCount != 0 && this.level.getGameTime() >= this.brushCountResetsAtTick) {
            this.brushCount = Math.max(0, this.brushCount - 2);
            this.updateStage();
            this.brushCountResetsAtTick = this.level.getGameTime() + 4L;
        }
        if (this.brushCount == 0) {
            this.brushCountResetsAtTick = 0L;
            this.coolDownEndsAtTick = 0L;
        } else {
            this.level.scheduleTick(this.worldPosition, this.getBlockState().getBlock(), 2);
        }
    }

    public void shatter(ServerLevel level, Player player) {
        if (this.isSpecimen()) {
            BlockPos origin = this.specimenOrigin;
            ItemStack egg = this.specimen.copy();
            this.specimen = ItemStack.EMPTY;
            this.specimenOrigin = null;
            shatterSpecimen(level, origin, this.specimenSize, egg, this.specimenYaw, player, this.worldPosition);
            return;
        }
        this.ensureRolled();
        if (this.holdsCreature()) {
            this.spawnCreature(level, Vec3.atCenterOf(this.worldPosition), player, false);
        }
        this.contents = ItemStack.EMPTY;
    }

    private void release(ServerLevel level, Player player, Direction direction) {
        Vec3 face = Vec3.atCenterOf(this.worldPosition).add(direction.getStepX() * 0.85D, direction.getStepY() * 0.85D, direction.getStepZ() * 0.85D);
        if (this.holdsCreature()) {
            this.spawnCreature(level, face, player, true);
        } else {
            ItemEntity item = new ItemEntity(level, face.x, face.y - 0.2D, face.z, this.freedItem(level));
            item.setDeltaMovement(direction.getStepX() * 0.08D, 0.1D, direction.getStepZ() * 0.08D);
            level.addFreshEntity(item);
            if (player instanceof ServerPlayer serverPlayer) {
                CavarynHordeManager.addActionAttention(serverPlayer, ITEM_ATTENTION);
            }
        }
        this.contents = ItemStack.EMPTY;
        BlockState state = this.getBlockState();
        level.levelEvent(2001, this.worldPosition, Block.getId(state));
        level.playSound(null, this.worldPosition, AntarchySoundEvents.AMBER_SHATTER.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        level.removeBlock(this.worldPosition, false);
    }

    private ItemStack freedItem(ServerLevel level) {
        if (!this.contents.is(Items.MAP)) {
            return this.contents.copy();
        }
        ItemStack map = BroodCathedralMap.draw(level, this.worldPosition);
        return map == null ? new ItemStack(BuiltInRegistries.ITEM.get(Antarchy.id("tigers_eye"))) : map;
    }

    private void spawnCreature(ServerLevel level, Vec3 at, Player player, boolean dazed) {
        Entity entity = createCreature(level, this.contents, new Vec3(at.x, at.y - 0.4D, at.z), level.random.nextFloat() * 360.0F, this.worldPosition);
        if (entity == null) {
            return;
        }
        if (dazed && entity instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(AntarchyObjects.PARALYZED_EFFECT.get(), DAZE_TICKS, 0, false, false, true));
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, DAZE_TICKS, 4, false, false, false));
        }
        level.addFreshEntity(entity);
        if (player instanceof ServerPlayer serverPlayer) {
            CavarynHordeManager.addActionAttention(serverPlayer, CREATURE_ATTENTION);
        }
    }

    @Nullable
    private static Entity createCreature(ServerLevel level, ItemStack stack, Vec3 at, float yaw, BlockPos difficultyAt) {
        if (!(stack.getItem() instanceof SpawnEggItem egg)) {
            return null;
        }
        Entity entity = egg.getType(stack.getTag()).create(level);
        if (entity == null) {
            return null;
        }
        entity.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        if (entity instanceof Mob mob) {
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(difficultyAt), MobSpawnType.TRIGGERED, null, null);
        }
        return entity;
    }

    private static void wake(ServerLevel level, ItemStack egg, Vec3 at, float yaw, BlockPos origin, @Nullable Player player) {
        Entity entity = createCreature(level, egg, at, yaw, origin);
        if (entity == null) {
            return;
        }
        if (entity instanceof LivingEntity living) {
            living.setYBodyRot(yaw);
            living.setYHeadRot(yaw);
            living.addEffect(new MobEffectInstance(AntarchyObjects.PARALYZED_EFFECT.get(), DAZE_TICKS, 0, false, false, true));
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, DAZE_TICKS, 4, false, false, false));
        }
        level.addFreshEntity(entity);
        if (player instanceof ServerPlayer serverPlayer) {
            CavarynHordeManager.addActionAttention(serverPlayer, CREATURE_ATTENTION * 2);
        }
    }

    private void updateStage() {
        if (this.level == null) {
            return;
        }
        BlockState state = this.getBlockState();
        if (!state.hasProperty(CrystallizedAmberBlock.STAGE)) {
            return;
        }
        int stage = stageFor(this.brushCount);
        if (state.getValue(CrystallizedAmberBlock.STAGE) != stage) {
            this.level.setBlock(this.worldPosition, state.setValue(CrystallizedAmberBlock.STAGE, stage), Block.UPDATE_ALL);
        }
        if (!this.isSpecimen()) {
            return;
        }
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = 0; x < this.specimenSize.getX(); x++) {
            for (int y = 0; y < this.specimenSize.getY(); y++) {
                for (int z = 0; z < this.specimenSize.getZ(); z++) {
                    cursor.setWithOffset(this.specimenOrigin, x, y, z);
                    if (cursor.equals(this.worldPosition) || !(this.level.getBlockEntity(cursor) instanceof CrystallizedAmberBlockEntity member) || !this.sameSpecimen(member)) {
                        continue;
                    }
                    BlockState memberState = member.getBlockState();
                    if (memberState.hasProperty(CrystallizedAmberBlock.STAGE) && memberState.getValue(CrystallizedAmberBlock.STAGE) != stage) {
                        this.level.setBlock(cursor, memberState.setValue(CrystallizedAmberBlock.STAGE, stage), Block.UPDATE_ALL);
                    }
                }
            }
        }
    }

    private static int stageFor(int count) {
        if (count <= 0) {
            return 0;
        }
        if (count < 3) {
            return 1;
        }
        if (count < 5) {
            return 2;
        }
        if (count < 8) {
            return 3;
        }
        return 4;
    }

    @Nullable
    public Entity displayEntity(Level level) {
        ItemStack shown = this.isSpecimen() ? this.specimen : this.contents;
        if (!(shown.getItem() instanceof SpawnEggItem egg)) {
            this.displayEntity = null;
            this.displayEntityFor = ItemStack.EMPTY;
            return null;
        }
        if (this.displayEntity == null || !ItemStack.isSameItem(this.displayEntityFor, shown)) {
            this.displayEntityFor = shown.copy();
            this.displayEntity = egg.getType(shown.getTag()).create(level);
        }
        return this.displayEntity;
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.natural = tag.getBoolean("Natural");
        this.rolled = !tag.contains("Rolled") || tag.getBoolean("Rolled");
        this.brushCount = tag.getInt("BrushCount");
        this.contents = tag.contains("Contents") ? ItemStack.of(tag.getCompound("Contents")) : ItemStack.EMPTY;
        if (tag.contains("Specimen")) {
            CompoundTag spec = tag.getCompound("Specimen");
            this.specimenOrigin = spec.contains("Origin") ? NbtUtils.readBlockPos(spec.getCompound("Origin")) : null;
            this.specimenSize = new Vec3i(spec.getInt("SizeX"), spec.getInt("SizeY"), spec.getInt("SizeZ"));
            this.specimenTotal = spec.getInt("Total");
            this.specimenYaw = spec.getFloat("Yaw");
            this.specimen = spec.contains("Egg") ? ItemStack.of(spec.getCompound("Egg")) : ItemStack.EMPTY;
        } else {
            this.specimenOrigin = null;
            this.specimen = ItemStack.EMPTY;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("Natural", this.natural);
        tag.putBoolean("Rolled", this.rolled);
        tag.putInt("BrushCount", this.brushCount);
        if (!this.contents.isEmpty()) {
            tag.put("Contents", this.contents.save(new CompoundTag()));
        }
        if (this.specimenOrigin != null && !this.specimen.isEmpty()) {
            CompoundTag spec = new CompoundTag();
            spec.put("Origin", NbtUtils.writeBlockPos(this.specimenOrigin));
            spec.putInt("SizeX", this.specimenSize.getX());
            spec.putInt("SizeY", this.specimenSize.getY());
            spec.putInt("SizeZ", this.specimenSize.getZ());
            spec.putInt("Total", this.specimenTotal);
            spec.putFloat("Yaw", this.specimenYaw);
            spec.put("Egg", this.specimen.save(new CompoundTag()));
            tag.put("Specimen", spec);
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        this.ensureRolled();
        CompoundTag tag = new CompoundTag();
        if (!this.contents.isEmpty()) {
            tag.put("Contents", this.contents.save(new CompoundTag()));
        }
        if (this.specimenOrigin != null && !this.specimen.isEmpty()) {
            CompoundTag spec = new CompoundTag();
            spec.put("Origin", NbtUtils.writeBlockPos(this.specimenOrigin));
            spec.putInt("SizeX", this.specimenSize.getX());
            spec.putInt("SizeY", this.specimenSize.getY());
            spec.putInt("SizeZ", this.specimenSize.getZ());
            spec.putInt("Total", this.specimenTotal);
            spec.putFloat("Yaw", this.specimenYaw);
            spec.put("Egg", this.specimen.save(new CompoundTag()));
            tag.put("Specimen", spec);
        }
        return tag;
    }

    @Override
    public AABB getRenderBoundingBox() {
        if (this.isSpecimen()) {
            return new AABB(this.specimenOrigin.getX(), this.specimenOrigin.getY(), this.specimenOrigin.getZ(),
                    this.specimenOrigin.getX() + this.specimenSize.getX(), this.specimenOrigin.getY() + this.specimenSize.getY(), this.specimenOrigin.getZ() + this.specimenSize.getZ());
        }
        return new AABB(this.worldPosition);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
