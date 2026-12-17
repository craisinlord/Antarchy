package com.craisinlord.antarchy.forge;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.compat.infinity.InfinityCompat;
import com.craisinlord.antarchy.compat.infinity.InfinityCompatVersion;
import com.craisinlord.antarchy.content.AntarchyGameRules;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.advancement.AntarchyAdvancementTriggers;
import com.craisinlord.antarchy.content.effect.AntarchySizeScaling;
import com.craisinlord.antarchy.content.enchantment.AntarchyEnchantments;
import com.craisinlord.antarchy.content.entity.UpwardFallingBlockEntity;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.portal.PermanentPortalType;
import com.craisinlord.antarchy.forge.compat.AlexsCavesPack;
import com.craisinlord.antarchy.forge.network.AntarchyForgeNetworkBridge;
import com.craisinlord.antarchy.forge.network.AntarchyForgeNetworkCore;
import com.craisinlord.antarchy.forge.registry.*;
import com.craisinlord.anthology.effect.AnthologyEffects;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Antarchy.MODID)
public class AntarchyForge {
    public static IEventBus modEventBusTempHolder = null;

    public AntarchyForge() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        modEventBusTempHolder = modEventBus;
        modEventBus.addListener(AlexsCavesPack::addPack);
        AntarchyAdvancementTriggers.register();
        bootstrapGameRules();
        AntarchyConfigModuleForge.init();
        bindCommonObjects();
        if (isSupportedInfinityLoaded()) {
            InfinityCompat.bind(new ForgeInfinityCompat());
        }
        AntarchyForgeEvents.register(modEventBus);
        AntarchyForgeSounds.register(modEventBus);
        AntarchyForgeEntities.register(modEventBus);
        AntarchyForgeBlocks.register(modEventBus);
        AntarchyForgeItems.register(modEventBus);
        AntarchyForgeFluidTypes.register(modEventBus);
        AntarchyForgeMisc.register(modEventBus);
        AntarchyForgeSpawnPlacements.register(modEventBus);
        AntarchyForgeCreativeModeTabs.register(modEventBus);
        AntarchyForgeEntityAttributes.register(modEventBus);
        AntarchyForgePayloadHandlers.register();
        AntarchyNetwork.bindServer(new AntarchyForgeNetworkBridge());
        AntarchyNetwork.bindClient(AntarchyForgeNetworkCore::sendToServer);
        Antarchy.init();
    }

    private static void bootstrapGameRules() {
        AntarchyGameRules.bootstrap((name, category, defaultValue) -> {
            GameRules.Type<GameRules.BooleanValue> type =
                    GameRules.BooleanValue.create(defaultValue);
            return GameRules.register(name, category, type);
        });
    }

    private static void bindCommonObjects() {
        UpwardFallingBlockEntity.TYPE = AntarchyForgeEntities.UPWARD_FALLING_BLOCK;
        PermanentPortalType.bindBlocks(
                () -> AntarchyForgeBlocks.MOSSY_OURANWOOD_WOOD.get(),
                () -> AntarchyForgeBlocks.ELYTHIA_PORTAL.get(),
                () -> AntarchyForgeBlocks.NYXITE.get(),
                () -> AntarchyForgeBlocks.THORAXIS_PORTAL.get(),
                () -> AntarchyForgeBlocks.MYRMITE.get(),
                () -> AntarchyForgeBlocks.CAVARYN_PORTAL.get()
        );
        AntarchyObjects.setDread(() -> AntarchyForgeMisc.DREAD.get());
        AntarchyObjects.setParalyzedEffect(() -> AntarchyForgeMisc.PARALYZED.get());
        AntarchyObjects.setInvertedEffect(AnthologyEffects::inverted);
        AntarchyObjects.setStinkyEffect(() -> AntarchyForgeMisc.STINKY.get());
        AntarchyObjects.setDoubleDamageChance(() -> AntarchyForgeMisc.attributeHolder(AntarchyForgeMisc.DOUBLE_DAMAGE_CHANCE));
        AntarchyObjects.setBloodglassMaxHearts(() -> AntarchyForgeMisc.attributeHolder(AntarchyForgeMisc.BLOODGLASS_MAX_HEARTS));
        AntarchyObjects.setBloodglassWard(() -> AntarchyForgeMisc.BLOODGLASS_WARD.get());
        AntarchyEnchantments.bind(() -> AntarchyForgeMisc.FEATHER_RISING.get(), () -> AntarchyForgeMisc.CHRONOSPHERE.get(),
                () -> AntarchyForgeMisc.IMPLANT.get());
        AntarchySizeScaling.register(AntarchyForgeMisc.SHRINKING_EFFECT, AntarchyForgeMisc.GROWTH_EFFECT);
        AntarchyObjects.setGlimmeringEffect(() -> AntarchyForgeMisc.GLIMMERING.get());
        AntarchyObjects.setRemembranceEffect(() -> AntarchyForgeMisc.REMEMBRANCE.get());
        AntarchyObjects.setRoyalVitalityPenaltyEffect(() -> AntarchyForgeMisc.ROYAL_VITALITY_PENALTY.get());
        AntarchyObjects.setBleedingEffect(() -> AntarchyForgeMisc.BLEEDING.get());
        AntarchyObjects.setBloodMoonEffect(() -> AntarchyForgeMisc.BLOOD_MOON.get());
        AntarchyObjects.setSaucedEffect(() -> AntarchyForgeMisc.SAUCED.get());
        AntarchyObjects.setIrradiatedEffect(() -> AntarchyForgeMisc.IRRADIATED.get());
        AntarchyObjects.setEmperorVenomEffect(() -> AntarchyForgeMisc.EMPEROR_VENOM.get());
    }

    private static boolean isModLoaded(String modId) {
        try {
            return ModList.get().isLoaded(modId);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean isSupportedInfinityLoaded() {
        if (!isModLoaded("infinity")) {
            return false;
        }

        try {
            String version = ModList.get()
                    .getModContainerById("infinity")
                    .map(container -> container.getModInfo().getVersion().toString())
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
