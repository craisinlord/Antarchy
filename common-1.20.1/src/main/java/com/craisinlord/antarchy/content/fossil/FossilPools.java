package com.craisinlord.antarchy.content.fossil;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.block.Fossils;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.animal.Turtle;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.level.Level;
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
    private static final Set<String> SUFFIXES = Set.of("fish", "fly", "bird", "worm", "bug", "shark");
    private static final Map<EntityType<?>, Body> BODIES = new ConcurrentHashMap<>();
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
        for (ResourceLocation id : Fossils.entities()) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(id);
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
        for (ResourceLocation id : Fossils.entities()) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(id);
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
        List<ResourceLocation> entities = Fossils.entities();
        PoolCache cache = poolCache;
        if (cache != null && cache.entities() == entities) {
            return cache.pools();
        }
        Map<FossilType, List<EntityType<?>>> found = new EnumMap<>(FossilType.class);
        for (FossilType type : FossilType.values()) {
            found.put(type, new ArrayList<>());
        }
        for (ResourceLocation id : entities) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(id);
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
    public static EntityType<?> pick(FossilType fossil, Level level, RandomSource random) {
        List<EntityType<?>> members = cachedPools(level).get(fossil);
        if (members.isEmpty()) {
            return null;
        }
        return members.get(random.nextInt(members.size()));
    }

    private record PoolCache(List<ResourceLocation> entities, Map<FossilType, List<EntityType<?>>> pools) {
    }

    @Nullable
    public static FossilType classify(EntityType<?> type, @Nullable Level level) {
        if (type.is(AntarchyTags.Entities.FOSSIL_BLACKLIST)) {
            return null;
        }
        for (FossilType fossil : FossilType.values()) {
            if (type.is(fossil.poolTag())) {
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
        MobType mobType = body(type, level).mobType();
        if (mobType == MobType.UNDEAD || type.is(tag("undead")) || type.is(tag("sensitive_to_smite"))) {
            return FossilType.SKULL;
        }
        if (mobType == MobType.ARTHROPOD || type.is(tag("arthropod")) || type.is(tag("sensitive_to_bane_of_arthropods"))) {
            return body(type, level).flies() ? FossilType.FEATHER : FossilType.CLAW;
        }
        MobCategory category = type.getCategory();
        if (mobType == MobType.WATER || type.is(tag("aquatic")) || type.is(tag("sensitive_to_impaling"))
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

    private static TagKey<EntityType<?>> tag(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("minecraft", name));
    }

    private record Body(boolean flies, @Nullable FossilType kind, MobType mobType) {
    }

    private static Body body(EntityType<?> type, @Nullable Level level) {
        Body cached = BODIES.get(type);
        if (cached != null) {
            return cached;
        }
        if (level == null) {
            return new Body(false, null, MobType.UNDEFINED);
        }
        Body result = new Body(false, null, MobType.UNDEFINED);
        try {
            Entity entity = type.create(level);
            if (entity != null) {
                boolean flies = entity instanceof FlyingAnimal
                        || entity instanceof FlyingMob
                        || entity instanceof AmbientCreature
                        || (entity instanceof Mob mob && mob.getNavigation() instanceof FlyingPathNavigation);
                FossilType kind = null;
                if (entity instanceof Squid) {
                    kind = FossilType.TENTACLE;
                } else if (entity instanceof AbstractFish) {
                    kind = FossilType.FIN;
                } else if (entity instanceof Turtle || entity instanceof Shulker) {
                    kind = FossilType.SHELL;
                } else if (entity instanceof AbstractSkeleton || entity instanceof Zombie || entity instanceof Phantom) {
                    kind = FossilType.SKULL;
                } else if (entity instanceof Spider) {
                    kind = FossilType.CLAW;
                } else if (entity instanceof Cow || entity instanceof Goat || entity instanceof Sheep
                        || entity instanceof Hoglin || entity instanceof Ravager) {
                    kind = FossilType.HORN;
                }
                result = new Body(flies, kind, entity instanceof LivingEntity living ? living.getMobType() : MobType.UNDEFINED);
                entity.discard();
            }
        } catch (RuntimeException exception) {
            Antarchy.LOGGER.warn("Could not load {} to pick its fossil", type, exception);
            result = new Body(false, null, MobType.UNDEFINED);
        }
        BODIES.put(type, result);
        return result;
    }
}
