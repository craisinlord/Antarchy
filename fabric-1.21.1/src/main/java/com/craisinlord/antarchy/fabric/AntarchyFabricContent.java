package com.craisinlord.antarchy.fabric;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.compat.infinity.InfinityCompat;
import com.craisinlord.antarchy.compat.infinity.InfinityCompatVersion;
import com.craisinlord.antarchy.compat.infinity.InfinityConfigRefresh;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.block.*;
import com.craisinlord.antarchy.content.dispenser.EyeOfTheStormDispenseBehavior;
import com.craisinlord.antarchy.content.dispenser.VortexChargeDispenseBehavior;
import com.craisinlord.antarchy.content.entity.UpwardFallingBlockEntity;
import com.craisinlord.antarchy.content.entity.lucid.LucidBoltEntity;
import com.craisinlord.antarchy.content.entity.lucid.LucidEntity;
import com.craisinlord.antarchy.content.entity.lucid.LucidEyeProjectileEntity;
import com.craisinlord.antarchy.content.entity.vortex.VortexChargeProjectileEntity;
import com.craisinlord.antarchy.content.entity.vortex.VortexEntity;
import com.craisinlord.antarchy.content.portal.PermanentPortalType;
import com.craisinlord.antarchy.fabric.registry.AntarchyFabricBlocks;
import com.craisinlord.antarchy.fabric.registry.AntarchyFabricEntities;
import com.craisinlord.antarchy.fabric.registry.AntarchyFabricItems;
import com.craisinlord.antarchy.fabric.registry.AntarchyFabricMisc;
import com.craisinlord.antarchy.fabric.registry.AntarchyFabricRegistries;
import com.craisinlord.antarchy.fabric.registry.DeferredHolder;
import com.craisinlord.anthology.effect.AnthologyEffects;
import net.fabricmc.fabric.api.registry.FabricBrewingRecipeRegistryBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.FlowingFluid;

public final class AntarchyFabricContent {

    public static Holder<Potion> potionHolder(DeferredHolder<Potion, ? extends Potion> potion) {
        return BuiltInRegistries.POTION.wrapAsHolder(potion.get());
    }

    private static boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    public static FlowingFluid lookupFlowingFluid(String path) {
        return (FlowingFluid) BuiltInRegistries.FLUID.get(Antarchy.id(path));
    }

    public static Item lookupItem(String path) {
        return BuiltInRegistries.ITEM.get(Antarchy.id(path));
    }

    public static LiquidBlock lookupLiquidBlock(String path) {
        return (LiquidBlock) BuiltInRegistries.BLOCK.get(Antarchy.id(path));
    }

    public static void register() {
        UpwardFallingBlockEntity.TYPE = AntarchyFabricEntities.UPWARD_FALLING_BLOCK;
        registerBrewingRecipes();
        AntarchyFabricRegistries.registerAll();
        bindCommonContent();
        registerEventsAndCompat();
    }

    private static void registerBrewingRecipes() {
        FabricBrewingRecipeRegistryBuilder.BUILD.register(builder -> {
            builder.registerPotionRecipe(Potions.AWKWARD, Ingredient.of(AntarchyFabricItems.FADED_MEMORY.get()), potionHolder(AntarchyFabricMisc.REMEMBRANCE_POTION));
            builder.registerPotionRecipe(potionHolder(AntarchyFabricMisc.REMEMBRANCE_POTION), Ingredient.of(Items.REDSTONE), potionHolder(AntarchyFabricMisc.LONG_REMEMBRANCE));
            builder.registerPotionRecipe(Potions.AWKWARD, Ingredient.of(AntarchyFabricItems.LUCID_EYE.get()), potionHolder(AntarchyFabricMisc.INVERSION));
            builder.registerPotionRecipe(potionHolder(AntarchyFabricMisc.INVERSION), Ingredient.of(Items.REDSTONE), potionHolder(AntarchyFabricMisc.LONG_INVERSION));
            builder.registerPotionRecipe(Potions.AWKWARD, Ingredient.of(AntarchyFabricItems.STINK_BUG_ITEM.get()), potionHolder(AntarchyFabricMisc.STINKY_POTION));
            builder.registerPotionRecipe(potionHolder(AntarchyFabricMisc.STINKY_POTION), Ingredient.of(Items.REDSTONE), potionHolder(AntarchyFabricMisc.LONG_STINKY));
            builder.registerPotionRecipe(Potions.AWKWARD, Ingredient.of(AntarchyFabricItems.BASILISK_FANG.get()), potionHolder(AntarchyFabricMisc.PARALYSIS));
            builder.registerPotionRecipe(potionHolder(AntarchyFabricMisc.PARALYSIS), Ingredient.of(Items.REDSTONE), potionHolder(AntarchyFabricMisc.LONG_PARALYSIS));
            builder.registerPotionRecipe(Potions.AWKWARD, Ingredient.of(AntarchyFabricItems.MOLEWORM_ITEM.get()), potionHolder(AntarchyFabricMisc.HASTE));
            builder.registerPotionRecipe(potionHolder(AntarchyFabricMisc.HASTE), Ingredient.of(Items.GLOWSTONE_DUST), potionHolder(AntarchyFabricMisc.STRONG_HASTE));
            builder.registerPotionRecipe(Potions.AWKWARD, Ingredient.of(AntarchyFabricItems.URANIUM_NUGGET.get()), potionHolder(AntarchyFabricMisc.SHRINKING));
            builder.registerPotionRecipe(potionHolder(AntarchyFabricMisc.SHRINKING), Ingredient.of(Items.GLOWSTONE_DUST), potionHolder(AntarchyFabricMisc.STRONG_SHRINKING));
            builder.registerPotionRecipe(potionHolder(AntarchyFabricMisc.STRONG_SHRINKING), Ingredient.of(Items.GLOWSTONE_DUST), potionHolder(AntarchyFabricMisc.EXTREME_SHRINKING));
            builder.registerPotionRecipe(Potions.AWKWARD, Ingredient.of(AntarchyFabricItems.TITANIUM_NUGGET.get()), potionHolder(AntarchyFabricMisc.GROWING));
            builder.registerPotionRecipe(potionHolder(AntarchyFabricMisc.GROWING), Ingredient.of(Items.GLOWSTONE_DUST), potionHolder(AntarchyFabricMisc.STRONG_GROWING));
            builder.registerPotionRecipe(potionHolder(AntarchyFabricMisc.STRONG_GROWING), Ingredient.of(Items.GLOWSTONE_DUST), potionHolder(AntarchyFabricMisc.EXTREME_GROWING));
            builder.registerPotionRecipe(Potions.AWKWARD, Ingredient.of(AntarchyFabricItems.KING_SCALE.get()), potionHolder(AntarchyFabricMisc.COMMAND));
            builder.registerPotionRecipe(potionHolder(AntarchyFabricMisc.COMMAND), Ingredient.of(Items.REDSTONE), potionHolder(AntarchyFabricMisc.LONG_COMMAND));
            builder.registerPotionRecipe(Potions.AWKWARD, Ingredient.of(AntarchyFabricItems.QUEEN_SCALE.get()), potionHolder(AntarchyFabricMisc.TIME_DILATION));
            builder.registerPotionRecipe(potionHolder(AntarchyFabricMisc.TIME_DILATION), Ingredient.of(Items.GLOWSTONE_DUST), potionHolder(AntarchyFabricMisc.LONG_TIME_DILATION));
            builder.registerPotionRecipe(potionHolder(AntarchyFabricMisc.TIME_DILATION), Ingredient.of(Items.FERMENTED_SPIDER_EYE), potionHolder(AntarchyFabricMisc.TIME_CONTRACTION));
            builder.registerPotionRecipe(potionHolder(AntarchyFabricMisc.TIME_CONTRACTION), Ingredient.of(Items.GLOWSTONE_DUST), potionHolder(AntarchyFabricMisc.LONG_TIME_CONTRACTION));
            builder.registerPotionRecipe(Potions.AWKWARD, Ingredient.of(AntarchyFabricItems.STRATOSHARK_FIN.get()), Potions.SLOW_FALLING);
            builder.registerPotionRecipe(Potions.AWKWARD, Ingredient.of(AntarchyFabricItems.SPRINGBUG_LEG.get()), Potions.LEAPING);
            builder.registerPotionRecipe(Potions.AWKWARD, Ingredient.of(AntarchyFabricItems.CORNEA_EAR.get()), Potions.NIGHT_VISION);
        });
    }

    private static void bindCommonContent() {
        DispenserBlock.registerBehavior(AntarchyFabricItems.VORTEX_CHARGE.get(), new VortexChargeDispenseBehavior());
        DispenserBlock.registerBehavior(AntarchyFabricItems.EYE_OF_THE_STORM.get(), new EyeOfTheStormDispenseBehavior());

        PermanentPortalType.bindBlocks(
                () -> AntarchyFabricBlocks.MOSSY_OURANWOOD_WOOD.get(),
                () -> AntarchyFabricBlocks.ELYTHIA_PORTAL.get(),
                () -> AntarchyFabricBlocks.NYXITE.get(),
                () -> AntarchyFabricBlocks.THORAXIS_PORTAL.get(),
                () -> AntarchyFabricBlocks.MYRMITE.get(),
                () -> AntarchyFabricBlocks.CAVARYN_PORTAL.get()
        );

        AntarchyObjects.setGlimmeringEffect(() -> AntarchyFabricMisc.mobEffectHolder(AntarchyFabricMisc.GLIMMERING));
        AntarchyObjects.setRemembranceEffect(() -> AntarchyFabricMisc.mobEffectHolder(AntarchyFabricMisc.REMEMBRANCE));
        AntarchyObjects.setRoyalVitalityPenaltyEffect(() -> AntarchyFabricMisc.mobEffectHolder(AntarchyFabricMisc.ROYAL_VITALITY_PENALTY));
        AntarchyObjects.setBleedingEffect(() -> AntarchyFabricMisc.mobEffectHolder(AntarchyFabricMisc.BLEEDING));
        AntarchyObjects.setBloodMoonEffect(() -> AntarchyFabricMisc.mobEffectHolder(AntarchyFabricMisc.BLOOD_MOON));
        AntarchyObjects.setSaucedEffect(() -> AntarchyFabricMisc.mobEffectHolder(AntarchyFabricMisc.SAUCED));
        AntarchyObjects.setEmperorVenomEffect(() -> AntarchyFabricMisc.mobEffectHolder(AntarchyFabricMisc.EMPEROR_VENOM));
        AntarchyObjects.setIrradiatedEffect(() -> AntarchyFabricMisc.mobEffectHolder(AntarchyFabricMisc.IRRADIATED));
        AntarchyObjects.setDread(() -> AntarchyFabricMisc.mobEffectHolder(AntarchyFabricMisc.DREAD));
        AntarchyObjects.setParalyzedEffect(() -> AntarchyFabricMisc.mobEffectHolder(AntarchyFabricMisc.PARALYZED));
        AntarchyObjects.setInvertedEffect(AnthologyEffects::inverted);
        AntarchyObjects.setStinkyEffect(() -> AntarchyFabricMisc.mobEffectHolder(AntarchyFabricMisc.STINKY));
        AntarchyObjects.setDoubleDamageChance(() -> AntarchyFabricMisc.attributeHolder(AntarchyFabricMisc.DOUBLE_DAMAGE_CHANCE));
        AntarchyObjects.setBloodglassMaxHearts(() -> AntarchyFabricMisc.attributeHolder(AntarchyFabricMisc.BLOODGLASS_MAX_HEARTS));
        AntarchyObjects.setBloodglassWard(() -> AntarchyFabricMisc.mobEffectHolder(AntarchyFabricMisc.BLOODGLASS_WARD));

        LucidEyeProjectileEntity.defaultItemSupplier = () -> AntarchyFabricItems.LUCID_PEARL.get();
        LucidEntity.invertedEffectSupplier = AnthologyEffects::inverted;
        LucidEntity.boltEntityTypeSupplier = () -> AntarchyFabricEntities.LUCID_BOLT.get();
        LucidBoltEntity.invertedEffectSupplier = AnthologyEffects::inverted;
        LucidEyeProjectileEntity.invertedEffectSupplier = AnthologyEffects::inverted;
        VortexEntity.windVortexTypeSupplier = () -> AntarchyFabricEntities.WIND_VORTEX.get();
        VortexChargeProjectileEntity.defaultItemSupplier = () -> AntarchyFabricItems.VORTEX_CHARGE.get();
        VortexChargeProjectileEntity.projectileTypeSupplier = () -> AntarchyFabricEntities.VORTEX_CHARGE_PROJECTILE.get();
        VortexChargeProjectileEntity.windVortexTypeSupplier = () -> AntarchyFabricEntities.WIND_VORTEX.get();

    }

    private static void registerEventsAndCompat() {
        AntarchyFabricEvents.register();

        if (isSupportedInfinityLoaded()) {
            InfinityCompat.bind(new FabricInfinityCompat());
            InfinityConfigRefresh.refreshIfStale(FabricLoader.getInstance().getConfigDir());
        }
    }

    private static boolean isSupportedInfinityLoaded() {
        if (!FabricInfinityCompat.isAvailableOnClasspath()) {
            return false;
        }

        try {
            String version = FabricLoader.getInstance()
                    .getModContainer("infinity")
                    .map(container -> container.getMetadata().getVersion().getFriendlyString())
                    .orElse(null);
            if (InfinityCompatVersion.isSupported(version)) {
                return true;
            }

            Antarchy.LOGGER.warn(
                    "Skipping Infinity integration because version {} is below the supported minimum {}",
                    version,
                    InfinityCompatVersion.requiredVersion()
            );
        } catch (Throwable throwable) {
            Antarchy.LOGGER.warn("Skipping Infinity integration because the installed Infinity version could not be verified", throwable);
        }
        return false;
    }

}
