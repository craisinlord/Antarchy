package com.craisinlord.antarchy.neoforge;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.compat.infinity.InfinityCompat;
import com.craisinlord.antarchy.compat.infinity.InfinityCompatVersion;
import com.craisinlord.antarchy.content.AntarchyGameRules;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.advancement.AntarchyAdvancementTriggers;
import com.craisinlord.antarchy.content.entity.UpwardFallingBlockEntity;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.portal.PermanentPortalType;
import com.craisinlord.antarchy.neoforge.compat.AlexsCavesPack;
import com.craisinlord.antarchy.neoforge.dev.BossHarness;
import com.craisinlord.antarchy.neoforge.dev.DimFuzz;
import com.craisinlord.antarchy.neoforge.dev.StructureUpgrade;
import com.craisinlord.antarchy.neoforge.registry.*;
import com.craisinlord.anthology.effect.AnthologyEffects;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(Antarchy.MODID)
public class AntarchyNeoforge {
    public AntarchyNeoforge(IEventBus modEventBus, ModContainer modContainer) {
        if (!FMLEnvironment.production && Boolean.getBoolean("antarchy.dimfuzz")) {
            DimFuzz.initIfEnabled();
        }
        if (!FMLEnvironment.production && System.getProperty("antarchy.upgradestructures") != null) {
            StructureUpgrade.initIfEnabled();
        }
        if (!FMLEnvironment.production && System.getProperty(BossHarness.PROPERTY) != null) {
            BossHarness.init();
        }
        modEventBus.addListener(AntarchyNeoforge::registerAdvancementTriggers);
        modEventBus.addListener(AlexsCavesPack::addPack);
        bootstrapGameRules();
        AntarchyConfigModuleNeoforge.init(modContainer, modEventBus);
        bindCommonObjects();
        if (isSupportedInfinityLoaded()) {
            InfinityCompat.bind(new NeoForgeInfinityCompat());
        }
        AntarchyNeoForgeEvents.register(modEventBus);
        AntarchyNeoforgeSounds.register(modEventBus);
        AntarchyNeoforgeEntities.register(modEventBus);
        AntarchyNeoforgeBlocks.register(modEventBus);
        AntarchyNeoforgeItems.register(modEventBus);
        AntarchyNeoForgeFluidTypes.register(modEventBus);
        AntarchyNeoforgeMisc.register(modEventBus);
        AntarchyNeoforgeSpawnPlacements.register(modEventBus);
        AntarchyNeoforgeCreativeModeTabs.register(modEventBus);
        AntarchyNeoforgeEntityAttributes.register(modEventBus);
        AntarchyNeoforgePayloadHandlers.register(modEventBus);
        AntarchyNetwork.bindServer(new AntarchyNeoforgeNetworkBridge());
        AntarchyNetwork.bindClient(payload -> PacketDistributor.sendToServer(payload));
        Antarchy.init();
    }

    private static void registerAdvancementTriggers(RegisterEvent event) {
        if (event.getRegistryKey().equals(Registries.TRIGGER_TYPE)) {
            AntarchyAdvancementTriggers.register((id, trigger) ->
                    event.register(Registries.TRIGGER_TYPE, id, () -> trigger));
        }
    }

    @SuppressWarnings("unchecked")
    private static void bootstrapGameRules() {
        AntarchyGameRules.bootstrap((name, category, defaultValue) -> {
            try {
                Method create = GameRules.BooleanValue.class.getDeclaredMethod("create", boolean.class);
                create.setAccessible(true);
                GameRules.Type<GameRules.BooleanValue> type =
                        (GameRules.Type<GameRules.BooleanValue>) create.invoke(null, defaultValue);
                Method register = GameRules.class.getDeclaredMethod(
                        "register",
                        String.class,
                        GameRules.Category.class,
                        GameRules.Type.class
                );
                register.setAccessible(true);
                return (GameRules.Key<GameRules.BooleanValue>) register.invoke(null, name, category, type);
            } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
                throw new IllegalStateException("Failed to register boolean gamerule " + name, e);
            }
        });
    }

    private static void bindCommonObjects() {
        UpwardFallingBlockEntity.TYPE = AntarchyNeoforgeEntities.UPWARD_FALLING_BLOCK;
        PermanentPortalType.bindBlocks(
                () -> AntarchyNeoforgeBlocks.MOSSY_OURANWOOD_WOOD.get(),
                () -> AntarchyNeoforgeBlocks.ELYTHIA_PORTAL.get(),
                () -> AntarchyNeoforgeBlocks.NYXITE.get(),
                () -> AntarchyNeoforgeBlocks.THORAXIS_PORTAL.get(),
                () -> AntarchyNeoforgeBlocks.MYRMITE.get(),
                () -> AntarchyNeoforgeBlocks.CAVARYN_PORTAL.get()
        );
        AntarchyObjects.setDread(() -> AntarchyNeoforgeMisc.DREAD);
        AntarchyObjects.setParalyzedEffect(() -> AntarchyNeoforgeMisc.PARALYZED);
        AntarchyObjects.setInvertedEffect(AnthologyEffects::inverted);
        AntarchyObjects.setStinkyEffect(() -> AntarchyNeoforgeMisc.STINKY);
        AntarchyObjects.setDoubleDamageChance(() -> AntarchyNeoforgeMisc.DOUBLE_DAMAGE_CHANCE);
        AntarchyObjects.setBloodglassMaxHearts(() -> AntarchyNeoforgeMisc.BLOODGLASS_MAX_HEARTS);
        AntarchyObjects.setBloodglassWard(() -> AntarchyNeoforgeMisc.BLOODGLASS_WARD);
        AntarchyObjects.setGlimmeringEffect(() -> AntarchyNeoforgeMisc.GLIMMERING);
        AntarchyObjects.setRemembranceEffect(() -> AntarchyNeoforgeMisc.REMEMBRANCE);
        AntarchyObjects.setRoyalVitalityPenaltyEffect(() -> AntarchyNeoforgeMisc.ROYAL_VITALITY_PENALTY);
        AntarchyObjects.setBleedingEffect(() -> AntarchyNeoforgeMisc.BLEEDING);
        AntarchyObjects.setBloodMoonEffect(() -> AntarchyNeoforgeMisc.BLOOD_MOON);
        AntarchyObjects.setSaucedEffect(() -> AntarchyNeoforgeMisc.SAUCED);
        AntarchyObjects.setEmperorVenomEffect(() -> AntarchyNeoforgeMisc.EMPEROR_VENOM);
        AntarchyObjects.setIrradiatedEffect(() -> AntarchyNeoforgeMisc.IRRADIATED);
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
