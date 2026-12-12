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
    private static final String[][] NAME_WORDS = {
            {"zombie", "skeleton", "ghost", "wraith", "lich", "ghoul", "mummy", "spirit", "phantom", "revenant", "undead", "banshee", "specter", "spectre"},
            {"squid", "octopus", "jelly", "kraken", "tentacle", "cuttlefish", "worm", "slug", "leech"},
            {"fish", "shark", "whale", "eel", "ray", "manta", "dolphin", "orca", "seal", "carp", "salmon", "cod", "trout", "tuna", "piranha", "angler", "koi", "minnow"},
            {"turtle", "tortoise", "snail", "shell", "armadillo", "nautilus", "shulker", "clam", "oyster", "pangolin", "isopod"},
            {"bird", "parrot", "owl", "chicken", "duck", "goose", "crow", "raven", "eagle", "hawk", "penguin", "pigeon", "gull", "bat", "butterfly", "moth", "fly", "wing"},
            {"spider", "scorpion", "crab", "mantis", "beetle", "ant", "termite", "tick", "mite", "centipede", "millipede", "lobster", "shrimp", "bug", "roach", "cockroach", "cricket", "grasshopper", "locust"},
            {"lizard", "snake", "croc", "crocodile", "alligator", "gator", "dragon", "wyvern", "drake", "basilisk", "serpent", "gecko", "iguana", "komodo", "raptor", "rex", "dino", "dinosaur", "frog", "toad", "salamander", "newt"},
            {"goat", "cow", "ox", "ram", "bull", "rhino", "deer", "horn", "elk", "moose", "bison", "buffalo", "yak", "antelope", "gazelle", "reindeer", "caribou", "unicorn", "triceratops"}
    };
    private static final FossilType[] NAME_TYPES = {FossilType.SKULL, FossilType.TENTACLE, FossilType.FIN, FossilType.SHELL,
            FossilType.FEATHER, FossilType.CLAW, FossilType.SCALE, FossilType.HORN};
    private static final java.util.Set<String> SUFFIXES = java.util.Set.of("fish", "fly", "bird", "worm", "bug", "shark");
    private static final Map<EntityType<?>, Body> BODIES = new ConcurrentHashMap<>();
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
        FossilType tagged = fromVanillaTags(type, level);
        if (tagged != null) {
            return tagged;
        }
        Body body = body(type, level);
        if (body.kind() != null) {
            return body.kind();
        }
        if (body.flies()) {
            return FossilType.FEATHER;
        }
        FossilType named = fromName(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath().toLowerCase(Locale.ROOT));
        return named != null ? named : FossilType.LIMB;
    }

    @Nullable
    private static FossilType fromVanillaTags(EntityType<?> type, @Nullable Level level) {
        if (type.builtInRegistryHolder().is(EntityTypeTags.UNDEAD) || type.builtInRegistryHolder().is(EntityTypeTags.SENSITIVE_TO_SMITE)) {
            return FossilType.SKULL;
        }
        if (type.builtInRegistryHolder().is(EntityTypeTags.ARTHROPOD) || type.builtInRegistryHolder().is(EntityTypeTags.SENSITIVE_TO_BANE_OF_ARTHROPODS)) {
            return body(type, level).flies() ? FossilType.FEATHER : FossilType.CLAW;
        }
        MobCategory category = type.getCategory();
        if (type.builtInRegistryHolder().is(EntityTypeTags.AQUATIC) || type.builtInRegistryHolder().is(EntityTypeTags.SENSITIVE_TO_IMPALING)
                || category == MobCategory.WATER_CREATURE
                || category == MobCategory.UNDERGROUND_WATER_CREATURE
                || category == MobCategory.WATER_AMBIENT
                || category == MobCategory.AXOLOTLS) {
            FossilType kind = body(type, level).kind();
            return kind == FossilType.TENTACLE || kind == FossilType.SHELL ? kind : FossilType.FIN;
        }
        return null;
    }

    @Nullable
    private static FossilType fromName(String name) {
        String[] parts = name.split("_");
        for (int i = 0; i < NAME_WORDS.length; i++) {
            for (String part : parts) {
                for (String word : NAME_WORDS[i]) {
                    if (part.equals(word) || part.equals(word + "s") || part.equals(word + "es")
                            || word.length() >= 5 && part.contains(word)
                            || SUFFIXES.contains(word) && part.endsWith(word)) {
                        return NAME_TYPES[i];
                    }
                }
            }
        }
        return null;
    }

    private record Body(boolean flies, @Nullable FossilType kind) {
    }

    private static Body body(EntityType<?> type, @Nullable Level level) {
        Body cached = BODIES.get(type);
        if (cached != null) {
            return cached;
        }
        if (level == null) {
            return new Body(false, null);
        }
        Body result = new Body(false, null);
        try {
            Entity entity = type.create(level, net.minecraft.world.entity.EntitySpawnReason.LOAD);
            if (entity != null) {
                boolean flies = java.util.Set.of("minecraft:ghast", "minecraft:phantom").contains(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString())
                        || entity instanceof AmbientCreature
                        || (entity instanceof Mob mob && mob.getNavigation() instanceof FlyingPathNavigation);
                FossilType kind = null;
                if (entity instanceof net.minecraft.world.entity.animal.squid.Squid) {
                    kind = FossilType.TENTACLE;
                } else if (entity instanceof net.minecraft.world.entity.animal.fish.AbstractFish) {
                    kind = FossilType.FIN;
                } else if (entity instanceof net.minecraft.world.entity.animal.turtle.Turtle || entity instanceof net.minecraft.world.entity.animal.armadillo.Armadillo || entity instanceof net.minecraft.world.entity.monster.Shulker) {
                    kind = FossilType.SHELL;
                } else if (entity instanceof net.minecraft.world.entity.monster.skeleton.AbstractSkeleton || entity instanceof net.minecraft.world.entity.monster.zombie.Zombie || entity instanceof net.minecraft.world.entity.monster.Phantom) {
                    kind = FossilType.SKULL;
                } else if (entity instanceof net.minecraft.world.entity.monster.spider.Spider) {
                    kind = FossilType.CLAW;
                } else if (entity instanceof net.minecraft.world.entity.animal.cow.AbstractCow || entity instanceof net.minecraft.world.entity.animal.goat.Goat || entity instanceof net.minecraft.world.entity.animal.sheep.Sheep
                        || entity instanceof net.minecraft.world.entity.monster.hoglin.Hoglin || entity instanceof net.minecraft.world.entity.monster.Ravager) {
                    kind = FossilType.HORN;
                }
                result = new Body(flies, kind);
                entity.discard();
            }
        } catch (RuntimeException ignored) {
            result = new Body(false, null);
        }
        BODIES.put(type, result);
        return result;
    }
}
