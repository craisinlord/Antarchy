package com.craisinlord.antarchy.content.block.ultimatetrial;

import com.craisinlord.antarchy.content.entity.HoverboardEntity;
import com.craisinlord.antarchy.content.entity.MobGearScaling;
import com.craisinlord.antarchy.mixins.MobEquipmentDropChanceInvoker;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

public final class UltimateTrialSpawner {
    public static final String NORMAL_CONFIG_TAG_NAME = "normal_config";
    public static final String OMINOUS_CONFIG_TAG_NAME = "ominous_config";
    public static final int DETECT_PLAYER_SPAWN_BUFFER = 40;
    private static final int DEFAULT_TARGET_COOLDOWN_LENGTH = 36000;
    private static final int DEFAULT_PLAYER_SCAN_RANGE = 14;
    private static final int MAX_MOB_TRACKING_DISTANCE_SQR = Mth.square(47);
    private static final float SPAWNING_AMBIENT_SOUND_CHANCE = 0.02F;
    private static final String HOVERBOARD_KEY = "AntarchyHoverboard";
    private static final ThreadLocal<Boolean> CHECKING_SPAWN_RULES = ThreadLocal.withInitial(() -> false);
    private final UltimateTrialSpawnerConfig normalConfig;
    private final UltimateTrialSpawnerConfig ominousConfig;
    private final UltimateTrialSpawnerData data;
    private final int requiredPlayerRange;
    private final int targetCooldownLength;
    private final StateAccessor stateAccessor;
    private final UltimatePlayerDetector playerDetector;
    private boolean isOminous;

    public Codec<UltimateTrialSpawner> codec() {
        return RecordCodecBuilder.create(instance -> instance.group(
                UltimateTrialSpawnerConfig.CODEC.optionalFieldOf(NORMAL_CONFIG_TAG_NAME, UltimateTrialSpawnerConfig.DEFAULT).forGetter(UltimateTrialSpawner::getNormalConfig),
                UltimateTrialSpawnerConfig.CODEC.optionalFieldOf(OMINOUS_CONFIG_TAG_NAME, UltimateTrialSpawnerConfig.DEFAULT).forGetter(UltimateTrialSpawner::getOminousConfigForSerialization),
                UltimateTrialSpawnerData.MAP_CODEC.forGetter(UltimateTrialSpawner::getData),
                Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("target_cooldown_length", DEFAULT_TARGET_COOLDOWN_LENGTH).forGetter(UltimateTrialSpawner::getTargetCooldownLength),
                Codec.intRange(1, 128).optionalFieldOf("required_player_range", DEFAULT_PLAYER_SCAN_RANGE).forGetter(UltimateTrialSpawner::getRequiredPlayerRange)
        ).apply(instance, (normal, ominous, data, cooldown, range) ->
                new UltimateTrialSpawner(normal, ominous, data, cooldown, range, this.stateAccessor, this.playerDetector)));
    }

    public UltimateTrialSpawner(StateAccessor stateAccessor, UltimatePlayerDetector playerDetector) {
        this(UltimateTrialSpawnerConfig.DEFAULT, UltimateTrialSpawnerConfig.DEFAULT, new UltimateTrialSpawnerData(), DEFAULT_TARGET_COOLDOWN_LENGTH, DEFAULT_PLAYER_SCAN_RANGE, stateAccessor, playerDetector);
    }

    public UltimateTrialSpawner(UltimateTrialSpawnerConfig normalConfig, UltimateTrialSpawnerConfig ominousConfig, UltimateTrialSpawnerData data,
                                int targetCooldownLength, int requiredPlayerRange, StateAccessor stateAccessor, UltimatePlayerDetector playerDetector) {
        this.normalConfig = normalConfig;
        this.ominousConfig = ominousConfig;
        this.data = data;
        this.targetCooldownLength = targetCooldownLength;
        this.requiredPlayerRange = requiredPlayerRange;
        this.stateAccessor = stateAccessor;
        this.playerDetector = playerDetector;
    }

    public UltimateTrialSpawnerConfig getConfig() {
        return this.isOminous ? this.ominousConfig : this.normalConfig;
    }

    public UltimateTrialSpawnerConfig getNormalConfig() {
        return this.normalConfig;
    }

    public UltimateTrialSpawnerConfig getOminousConfig() {
        return this.ominousConfig;
    }

    private UltimateTrialSpawnerConfig getOminousConfigForSerialization() {
        return !this.ominousConfig.equals(this.normalConfig) ? this.ominousConfig : UltimateTrialSpawnerConfig.DEFAULT;
    }

    public void applyOminous(ServerLevel level, BlockPos pos) {
        level.setBlock(pos, level.getBlockState(pos).setValue(UltimateTrialSpawnerBlock.OMINOUS, true), 3);
        UltimateTrialEvents.send(level, UltimateTrialEvents.TRIAL_SPAWNER_BECOME_OMINOUS, pos, 1);
        this.isOminous = true;
        this.data.resetAfterBecomingOminous(this, level);
    }

    public void removeOminous(ServerLevel level, BlockPos pos) {
        level.setBlock(pos, level.getBlockState(pos).setValue(UltimateTrialSpawnerBlock.OMINOUS, false), 3);
        this.isOminous = false;
    }

    public boolean isOminous() {
        return this.isOminous;
    }

    public UltimateTrialSpawnerData getData() {
        return this.data;
    }

    public int getTargetCooldownLength() {
        return this.targetCooldownLength;
    }

    public int getRequiredPlayerRange() {
        return this.requiredPlayerRange;
    }

    public UltimateTrialSpawnerState getState() {
        return this.stateAccessor.getState();
    }

    public void setState(Level level, UltimateTrialSpawnerState state) {
        this.stateAccessor.setState(level, state);
    }

    public void markUpdated() {
        this.stateAccessor.markUpdated();
    }

    public UltimatePlayerDetector getPlayerDetector() {
        return this.playerDetector;
    }

    public boolean canSpawnInLevel(Level level) {
        return level.getDifficulty() != Difficulty.PEACEFUL && level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING);
    }

    public Optional<UUID> spawnMob(ServerLevel level, BlockPos pos) {
        RandomSource random = level.getRandom();
        UltimateSpawnData spawnData = this.data.getOrCreateNextSpawnData(this, level.getRandom());
        CompoundTag entityTag = spawnData.entityToSpawn();
        ListTag posTag = entityTag.getList("Pos", 6);
        Optional<EntityType<?>> type = EntityType.by(entityTag);
        if (type.isEmpty()) {
            return Optional.empty();
        }
        int size = posTag.size();
        double x = size >= 1 ? posTag.getDouble(0) : pos.getX() + (random.nextDouble() - random.nextDouble()) * this.getConfig().spawnRange() + 0.5D;
        double y = size >= 2 ? posTag.getDouble(1) : pos.getY() + random.nextInt(3) - 1;
        double z = size >= 3 ? posTag.getDouble(2) : pos.getZ() + (random.nextDouble() - random.nextDouble()) * this.getConfig().spawnRange() + 0.5D;
        if (!level.noCollision(type.get().getAABB(x, y, z))) {
            return Optional.empty();
        }
        Vec3 spawnPos = new Vec3(x, y, z);
        if (!UltimatePlayerDetector.inLineOfSight(level, pos.getCenter(), spawnPos)) {
            return Optional.empty();
        }
        BlockPos spawnBlockPos = BlockPos.containing(spawnPos);
        if (!checkSpawnRulesIgnoringLight(type.get(), level, spawnBlockPos)) {
            return Optional.empty();
        }
        if (spawnData.getCustomSpawnRules().isPresent() && !spawnData.getCustomSpawnRules().get().isValidPosition(spawnBlockPos, level)) {
            return Optional.empty();
        }
        Entity entity = EntityType.loadEntityRecursive(entityTag, level, loaded -> {
            loaded.moveTo(x, y, z, random.nextFloat() * 360.0F, 0.0F);
            return loaded;
        });
        if (entity == null) {
            return Optional.empty();
        }
        if (entity instanceof Mob mob) {
            if (!mob.checkSpawnObstruction(level)) {
                return Optional.empty();
            }
            boolean onlyId = spawnData.getEntityToSpawn().size() == 1 && spawnData.getEntityToSpawn().contains("id", 8);
            if (onlyId) {
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.SPAWNER, null, null);
            }
            mob.setPersistenceRequired();
            spawnData.getEquipment().ifPresent(table -> equip(mob, level, table));
        }
        MobGearScaling.equipTrialSpawn(entity);
        if (!level.tryAddFreshEntityWithPassengers(entity)) {
            return Optional.empty();
        }
        if (entity instanceof Mob mob) {
            float chance = this.data.nextSpawnData.map(next -> next.entityToSpawn().getFloat(HOVERBOARD_KEY)).orElse(0.0F);
            if (chance > 0.0F && mob.getRandom().nextFloat() < chance && !mob.isInWater()) {
                HoverboardEntity.mountOnNewBoard(mob, level);
            }
        }
        FlameParticle flame = this.isOminous ? FlameParticle.OMINOUS : FlameParticle.NORMAL;
        UltimateTrialEvents.send(level, UltimateTrialEvents.TRIAL_SPAWNER_SPAWN_PARTICLES, pos, flame.encode());
        UltimateTrialEvents.send(level, UltimateTrialEvents.TRIAL_SPAWNER_SPAWN_MOB_AT, spawnBlockPos, flame.encode());
        level.gameEvent(entity, GameEvent.ENTITY_PLACE, spawnBlockPos);
        return Optional.of(entity.getUUID());
    }

    public static boolean isCheckingSpawnRules() {
        return CHECKING_SPAWN_RULES.get();
    }

    private static boolean checkSpawnRulesIgnoringLight(EntityType<?> type, ServerLevel level, BlockPos pos) {
        CHECKING_SPAWN_RULES.set(true);
        try {
            return SpawnPlacements.checkSpawnRules(type, level, MobSpawnType.SPAWNER, pos, level.getRandom());
        } finally {
            CHECKING_SPAWN_RULES.set(false);
        }
    }

    static void equip(Mob mob, ServerLevel level, UltimateEquipmentTable table) {
        ResourceLocation id = table.lootTable();
        if (id.equals(BuiltInLootTables.EMPTY)) {
            return;
        }
        LootTable lootTable = level.getServer().getLootData().getLootTable(id);
        if (lootTable == LootTable.EMPTY) {
            return;
        }
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, mob.position())
                .withParameter(LootContextParams.THIS_ENTITY, mob)
                .create(LootContextParamSets.CHEST);
        Map<EquipmentSlot, Float> dropChances = table.slotDropChances();
        List<EquipmentSlot> used = new ArrayList<>();
        for (ItemStack stack : lootTable.getRandomItems(params, 0L)) {
            EquipmentSlot slot = resolveSlot(stack, used);
            if (slot != null) {
                ItemStack limited = slot.getType() == EquipmentSlot.Type.ARMOR ? stack.split(1) : stack;
                mob.setItemSlot(slot, limited);
                Float chance = dropChances.get(slot);
                if (chance != null) {
                    mob.setDropChance(slot, chance);
                }
                used.add(slot);
            }
        }
    }

    private static EquipmentSlot resolveSlot(ItemStack stack, List<EquipmentSlot> used) {
        if (stack.isEmpty()) {
            return null;
        }
        Equipable equipable = Equipable.get(stack);
        if (equipable != null) {
            EquipmentSlot slot = equipable.getEquipmentSlot();
            if (!used.contains(slot)) {
                return slot;
            }
        } else if (!used.contains(EquipmentSlot.MAINHAND)) {
            return EquipmentSlot.MAINHAND;
        }
        return null;
    }

    static void dropPreservedEquipment(Mob mob) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = mob.getItemBySlot(slot);
            if (!stack.isEmpty() && !EnchantmentHelper.hasVanishingCurse(stack)) {
                double chance = ((MobEquipmentDropChanceInvoker) mob).antarchy$getEquipmentDropChance(slot);
                if (chance > 1.0D) {
                    mob.setItemSlot(slot, ItemStack.EMPTY);
                    mob.spawnAtLocation(stack);
                }
            }
        }
    }

    public void ejectReward(ServerLevel level, BlockPos pos, ResourceLocation lootTableId) {
        LootTable lootTable = level.getServer().getLootData().getLootTable(lootTableId);
        LootParams params = new LootParams.Builder(level).create(LootContextParamSets.EMPTY);
        ObjectArrayList<ItemStack> items = lootTable.getRandomItems(params);
        if (!items.isEmpty()) {
            for (ItemStack stack : items) {
                DefaultDispenseItemBehavior.spawnItem(level, stack, 2, Direction.UP, Vec3.atBottomCenterOf(pos).relative(Direction.UP, 1.2D));
            }
            UltimateTrialEvents.send(level, UltimateTrialEvents.TRIAL_SPAWNER_EJECT_ITEM, pos, 0);
        }
    }

    public void tickClient(Level level, BlockPos pos, boolean ominous) {
        UltimateTrialSpawnerState state = this.getState();
        state.emitParticles(level, pos, ominous);
        if (state.hasSpinningMob()) {
            double delay = Math.max(0L, this.data.nextMobSpawnsAt - level.getGameTime());
            this.data.oSpin = this.data.spin;
            this.data.spin = (this.data.spin + state.spinningMobSpeed() / (delay + 200.0D)) % 360.0D;
        }
        if (state.isCapableOfSpawning()) {
            RandomSource random = level.getRandom();
            if (random.nextFloat() <= SPAWNING_AMBIENT_SOUND_CHANCE) {
                SoundEvent sound = ominous ? UltimateTrialRegistry.TRIAL_SPAWNER_AMBIENT_OMINOUS.get() : UltimateTrialRegistry.TRIAL_SPAWNER_AMBIENT.get();
                level.playLocalSound(pos, sound, SoundSource.BLOCKS, random.nextFloat() * 0.25F + 0.75F, random.nextFloat() + 0.5F, false);
            }
        }
    }

    public void tickServer(ServerLevel level, BlockPos pos, boolean ominous) {
        this.isOminous = ominous;
        UltimateTrialSpawnerState state = this.getState();
        if (this.data.currentMobs.removeIf(uuid -> shouldMobBeUntracked(level, pos, uuid))) {
            this.data.nextMobSpawnsAt = level.getGameTime() + this.getConfig().ticksBetweenSpawn();
        }
        UltimateTrialSpawnerState next = state.tickAndGetNext(pos, this, level);
        if (next != state) {
            this.setState(level, next);
        }
    }

    private static boolean shouldMobBeUntracked(ServerLevel level, BlockPos pos, UUID uuid) {
        Entity entity = level.getEntity(uuid);
        return entity == null
                || !entity.isAlive()
                || !entity.level().dimension().equals(level.dimension())
                || entity.blockPosition().distSqr(pos) > MAX_MOB_TRACKING_DISTANCE_SQR;
    }

    public static void addSpawnParticles(Level level, BlockPos pos, RandomSource random, SimpleParticleType particle) {
        for (int i = 0; i < 20; i++) {
            double x = pos.getX() + 0.5D + (random.nextDouble() - 0.5D) * 2.0D;
            double y = pos.getY() + 0.5D + (random.nextDouble() - 0.5D) * 2.0D;
            double z = pos.getZ() + 0.5D + (random.nextDouble() - 0.5D) * 2.0D;
            level.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0D, 0.0D, 0.0D);
            level.addParticle(particle, x, y, z, 0.0D, 0.0D, 0.0D);
        }
    }

    public static void addBecomeOminousParticles(Level level, BlockPos pos, RandomSource random) {
        for (int i = 0; i < 20; i++) {
            double x = pos.getX() + 0.5D + (random.nextDouble() - 0.5D) * 2.0D;
            double y = pos.getY() + 0.5D + (random.nextDouble() - 0.5D) * 2.0D;
            double z = pos.getZ() + 0.5D + (random.nextDouble() - 0.5D) * 2.0D;
            double dx = random.nextGaussian() * 0.02D;
            double dy = random.nextGaussian() * 0.02D;
            double dz = random.nextGaussian() * 0.02D;
            level.addParticle(UltimateTrialRegistry.TRIAL_OMEN_PARTICLE.get(), x, y, z, dx, dy, dz);
            level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, dx, dy, dz);
        }
    }

    public static void addDetectPlayerParticles(Level level, BlockPos pos, RandomSource random, int players, ParticleOptions particle) {
        for (int i = 0; i < 30 + Math.min(players, 10) * 5; i++) {
            double ox = (2.0F * random.nextFloat() - 1.0F) * 0.65D;
            double oz = (2.0F * random.nextFloat() - 1.0F) * 0.65D;
            double x = pos.getX() + 0.5D + ox;
            double y = pos.getY() + 0.1D + random.nextFloat() * 0.8D;
            double z = pos.getZ() + 0.5D + oz;
            level.addParticle(particle, x, y, z, 0.0D, 0.0D, 0.0D);
        }
    }

    public static void addEjectItemParticles(Level level, BlockPos pos, RandomSource random) {
        for (int i = 0; i < 20; i++) {
            double x = pos.getX() + 0.4D + random.nextDouble() * 0.2D;
            double y = pos.getY() + 0.4D + random.nextDouble() * 0.2D;
            double z = pos.getZ() + 0.4D + random.nextDouble() * 0.2D;
            double dx = random.nextGaussian() * 0.02D;
            double dy = random.nextGaussian() * 0.02D;
            double dz = random.nextGaussian() * 0.02D;
            level.addParticle(ParticleTypes.SMALL_FLAME, x, y, z, dx, dy, dz * 0.25D);
            level.addParticle(ParticleTypes.SMOKE, x, y, z, dx, dy, dz);
        }
    }

    public enum FlameParticle {
        NORMAL(ParticleTypes.FLAME),
        OMINOUS(ParticleTypes.SOUL_FIRE_FLAME);

        public final SimpleParticleType particleType;

        FlameParticle(SimpleParticleType particleType) {
            this.particleType = particleType;
        }

        public static FlameParticle decode(int value) {
            FlameParticle[] values = values();
            return value <= values.length && value >= 0 ? values[value] : NORMAL;
        }

        public int encode() {
            return this.ordinal();
        }
    }

    public interface StateAccessor {
        void setState(Level level, UltimateTrialSpawnerState state);

        UltimateTrialSpawnerState getState();

        void markUpdated();
    }
}
