package com.craisinlord.antarchy.fabric;

import com.craisinlord.antarchy.Antarchy;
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
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.material.FlowingFluid;

public final class AntarchyFabricContent {

    public static Holder<Potion> potionHolder(DeferredHolder<Potion, ? extends Potion> potion) {
        return BuiltInRegistries.POTION.wrapAsHolder(potion.get());
    }

    private static boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    public static FlowingFluid lookupFlowingFluid(String path) {
        return (FlowingFluid) BuiltInRegistries.FLUID.getValue(Antarchy.id(path));
    }

    public static Item lookupItem(String path) {
        return BuiltInRegistries.ITEM.getValue(Antarchy.id(path));
    }

    public static void register() {
        UpwardFallingBlockEntity.TYPE = AntarchyFabricEntities.UPWARD_FALLING_BLOCK;

        AntarchyFabricRegistries.registerAll();
        bindCommonContent();
        AntarchyFabricEvents.register();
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
        AntarchyObjects.setIrradiatedEffect(() -> AntarchyFabricMisc.mobEffectHolder(AntarchyFabricMisc.IRRADIATED));
        AntarchyObjects.setSaucedEffect(() -> AntarchyFabricMisc.mobEffectHolder(AntarchyFabricMisc.SAUCED));
        AntarchyObjects.setEmperorVenomEffect(() -> AntarchyFabricMisc.mobEffectHolder(AntarchyFabricMisc.EMPEROR_VENOM));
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

}
