package com.craisinlord.antarchy.content.fossil;

import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.block.Fossils;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import org.jetbrains.annotations.Nullable;

public final class FossilPools {
    private static final String[] TENTACLE_WORDS = {"squid", "octopus", "jelly", "kraken", "tentacle"};
    private static final String[] SHELL_WORDS = {"turtle", "tortoise", "snail", "shell", "armadillo", "nautilus", "shulker"};
    private static final String[] FEATHER_WORDS = {"bird", "parrot", "owl", "chicken"};
    private static final String[] CLAW_WORDS = {"spider", "scorpion", "crab", "mantis", "beetle", "ant"};
    private static final String[] SCALE_WORDS = {"lizard", "snake", "croc", "dragon", "basilisk", "serpent"};
    private static final String[] HORN_WORDS = {"goat", "cow", "ox", "ram", "bull", "rhino", "deer", "horn"};
    private static final Map<EntityType<?>, Boolean> FLIERS = new ConcurrentHashMap<>();
    private static final int COMMON_BIOME_COUNT = 8;
    private static final int COMMON_MIN_WEIGHT = 3;
    private static volatile SpawnCache spawnCache;
    private static volatile PoolCache poolCache;

    private FossilPools() {
    }

    public static Map<FossilType, List<EntityType<?>>> all(@Nullable Level level) {
        Map<FossilType, List<EntityType<?>>> pools = new EnumMap<>(FossilType.class);
        if (level != null) {
            for (Map.Entry<FossilType, List<EntityType<?>>> entry : cachedPools(level).entrySet()) {
                pools.put(entry.getKey(), new ArrayList<>(entry.getValue()));
            }
            return pools;
        }
        for (FossilType type : FossilType.values()) {
            pools.put(type, new ArrayList<>());
        }
        for (Identifier id : Fossils.entities()) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(id);
            FossilType pool = classify(type, null);
            if (pool != null) {
                pools.get(pool).add(type);
            }
        }
        return pools;
    }

    public static List<EntityType<?>> pool(FossilType fossil, @Nullable Level level) {
        if (level != null) {
            return new ArrayList<>(cachedPools(level).get(fossil));
        }
        List<EntityType<?>> members = new ArrayList<>();
        for (Identifier id : Fossils.entities()) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(id);
            if (classify(type, null) == fossil) {
                members.add(type);
            }
        }
        return members;
    }

    public static void clearCache() {
        poolCache = null;
    }

    private static Map<FossilType, List<EntityType<?>>> cachedPools(Level level) {
        List<Identifier> entities = Fossils.entities();
        PoolCache cache = poolCache;
        if (cache != null && cache.entities() == entities) {
            return cache.pools();
        }
        Map<FossilType, List<EntityType<?>>> found = new EnumMap<>(FossilType.class);
        for (FossilType type : FossilType.values()) {
            found.put(type, new ArrayList<>());
        }
        for (Identifier id : entities) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(id);
            FossilType pool = classify(type, level);
            if (pool != null) {
                found.get(pool).add(type);
            }
        }
        Map<FossilType, List<EntityType<?>>> pools = new EnumMap<>(FossilType.class);
        for (Map.Entry<FossilType, List<EntityType<?>>> entry : found.entrySet()) {
            pools.put(entry.getKey(), List.copyOf(entry.getValue()));
        }
        poolCache = new PoolCache(entities, pools);
        return pools;
    }

    @Nullable
    public static EntityType<?> pick(FossilType fossil, FossilRarity rarity, Level level, RandomSource random) {
        List<EntityType<?>> members = cachedPools(level).get(fossil);
        if (members.isEmpty()) {
            return null;
        }
        if (!fossil.hasRarity()) {
            return members.get(random.nextInt(members.size()));
        }
        Map<FossilRarity, List<EntityType<?>>> byRarity = byMobRarity(members, level.registryAccess());
        FossilRarity wanted = rarity.rollMobRarity(random);
        List<EntityType<?>> group = nearestGroup(byRarity, wanted);
        return group.get(random.nextInt(group.size()));
    }

    public static Map<FossilRarity, List<EntityType<?>>> byMobRarity(List<EntityType<?>> members, @Nullable RegistryAccess access) {
        Map<FossilRarity, List<EntityType<?>>> groups = new EnumMap<>(FossilRarity.class);
        for (FossilRarity rarity : FossilRarity.values()) {
            groups.put(rarity, new ArrayList<>());
        }
        for (EntityType<?> member : members) {
            FossilRarity mobRarity = mobRarity(member, access);
            groups.get(mobRarity == null ? FossilRarity.COMMON : mobRarity).add(member);
        }
        return groups;
    }

    public static float chance(EntityType<?> mob, FossilRarity fossilRarity, Map<FossilRarity, List<EntityType<?>>> groups) {
        float total = 0.0F;
        for (FossilRarity wanted : FossilRarity.values()) {
            List<EntityType<?>> group = nearestGroup(groups, wanted);
            if (group.contains(mob)) {
                total += fossilRarity.mobOdds(wanted) / 100.0F / group.size();
            }
        }
        return total;
    }

    private static List<EntityType<?>> nearestGroup(Map<FossilRarity, List<EntityType<?>>> groups, FossilRarity wanted) {
        FossilRarity[] all = FossilRarity.values();
        for (int distance = 0; distance < all.length; distance++) {
            int down = wanted.ordinal() - distance;
            if (down >= 0 && !groups.get(all[down]).isEmpty()) {
                return groups.get(all[down]);
            }
            int up = wanted.ordinal() + distance;
            if (up < all.length && !groups.get(all[up]).isEmpty()) {
                return groups.get(all[up]);
            }
        }
        return List.of();
    }

    @Nullable
    public static FossilRarity mobRarity(EntityType<?> type, @Nullable RegistryAccess access) {
        for (FossilRarity rarity : FossilRarity.values()) {
            if (type.builtInRegistryHolder().is(rarity.mobTag())) {
                return rarity;
            }
        }
        if (access == null) {
            return null;
        }
        int[] stats = spawnStats(access).get(type);
        if (stats == null) {
            return FossilRarity.RARE;
        }
        return stats[0] >= COMMON_BIOME_COUNT && stats[1] >= COMMON_MIN_WEIGHT ? FossilRarity.COMMON : FossilRarity.UNCOMMON;
    }

    private static Map<EntityType<?>, int[]> spawnStats(RegistryAccess access) {
        Registry<Biome> biomes = access.lookupOrThrow(Registries.BIOME);
        SpawnCache cache = spawnCache;
        if (cache != null && cache.biomes() == biomes) {
            return cache.stats();
        }
        Map<EntityType<?>, int[]> stats = new HashMap<>();
        for (Biome biome : biomes) {
            Map<EntityType<?>, Integer> best = new HashMap<>();
            for (MobCategory category : MobCategory.values()) {
                for (var weighted : biome.getAttributes().applyModifier(net.minecraft.world.attribute.EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY).getMobsToSpawn(category).unwrap()) {
                    best.merge(weighted.value().type(), weighted.weight(), Math::max);
                }
            }
            for (Map.Entry<EntityType<?>, Integer> entry : best.entrySet()) {
                int[] entityStats = stats.computeIfAbsent(entry.getKey(), key -> new int[2]);
                entityStats[0]++;
                entityStats[1] = Math.max(entityStats[1], entry.getValue());
            }
        }
        spawnCache = new SpawnCache(biomes, stats);
        return stats;
    }

    private record SpawnCache(Registry<Biome> biomes, Map<EntityType<?>, int[]> stats) {
    }

    private record PoolCache(List<Identifier> entities, Map<FossilType, List<EntityType<?>>> pools) {
    }

    @Nullable
    public static FossilType classify(EntityType<?> type, @Nullable Level level) {
        if (type.builtInRegistryHolder().is(AntarchyTags.Entities.FOSSIL_BLACKLIST)) {
            return null;
        }
        for (FossilType fossil : FossilType.values()) {
            if (type.builtInRegistryHolder().is(fossil.poolTag())) {
                return fossil;
            }
        }
        String name = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath().toLowerCase(Locale.ROOT);
        if (contains(name, TENTACLE_WORDS)) {
            return FossilType.TENTACLE;
        }
        MobCategory category = type.getCategory();
        if (type.builtInRegistryHolder().is(EntityTypeTags.AQUATIC)
                || category == MobCategory.WATER_CREATURE
                || category == MobCategory.UNDERGROUND_WATER_CREATURE
                || category == MobCategory.WATER_AMBIENT
                || category == MobCategory.AXOLOTLS) {
            return FossilType.FIN;
        }
        if (contains(name, SHELL_WORDS)) {
            return FossilType.SHELL;
        }
        if (contains(name, FEATHER_WORDS) || flies(type, level)) {
            return FossilType.FEATHER;
        }
        if (type.builtInRegistryHolder().is(EntityTypeTags.UNDEAD)) {
            return FossilType.SKULL;
        }
        if (type.builtInRegistryHolder().is(EntityTypeTags.ARTHROPOD) || contains(name, CLAW_WORDS)) {
            return FossilType.CLAW;
        }
        if (contains(name, SCALE_WORDS)) {
            return FossilType.SCALE;
        }
        if (contains(name, HORN_WORDS)) {
            return FossilType.HORN;
        }
        return FossilType.LIMB;
    }

    private static boolean contains(String name, String[] words) {
        for (String part : name.split("_")) {
            for (String word : words) {
                if (part.equals(word) || part.equals(word + "s")) {
                    return true;
                }
            }
        }
        for (String word : words) {
            if (word.length() > 3 && name.contains(word)) {
                return true;
            }
        }
        return false;
    }

    private static boolean flies(EntityType<?> type, @Nullable Level level) {
        Boolean cached = FLIERS.get(type);
        if (cached != null) {
            return cached;
        }
        if (level == null) {
            return false;
        }
        boolean result = false;
        try {
            Entity entity = type.create(level, net.minecraft.world.entity.EntitySpawnReason.LOAD);
            if (entity != null) {
                result = java.util.Set.of("minecraft:ghast", "minecraft:phantom").contains(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString())
                        || entity instanceof AmbientCreature
                        || (entity instanceof Mob mob && mob.getNavigation() instanceof FlyingPathNavigation);
                entity.discard();
            }
        } catch (RuntimeException ignored) {
            result = false;
        }
        FLIERS.put(type, result);
        return result;
    }
}
