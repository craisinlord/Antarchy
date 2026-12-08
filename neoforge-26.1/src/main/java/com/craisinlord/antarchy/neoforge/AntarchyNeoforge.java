package com.craisinlord.antarchy.neoforge;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyGameRules;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.advancement.AntarchyAdvancementTriggers;
import com.craisinlord.antarchy.content.entity.UpwardFallingBlockEntity;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.portal.PermanentPortalType;
import com.craisinlord.antarchy.neoforge.compat.AlexsCavesPack;
import com.craisinlord.antarchy.neoforge.registry.*;
import com.craisinlord.anthology.effect.AnthologyEffects;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(Antarchy.MODID)
public class AntarchyNeoforge {
    public static IEventBus modEventBusTempHolder = null;

    public AntarchyNeoforge(IEventBus modEventBus, ModContainer modContainer) {
        modEventBusTempHolder = modEventBus;
        modEventBus.addListener(AntarchyNeoforge::registerAdvancementTriggers);
        modEventBus.addListener(AlexsCavesPack::addPack);
        modEventBus.addListener(AntarchyNeoforge::registerGameRules);
        AntarchyConfigModuleNeoforge.init(modContainer);
        bindCommonObjects();
        AntarchyNeoForgeAttachments.register(modEventBus);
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
        Antarchy.init();
    }

    private static void registerAdvancementTriggers(RegisterEvent event) {
        if (event.getRegistryKey().equals(Registries.TRIGGER_TYPE)) {
            AntarchyAdvancementTriggers.register((id, trigger) ->
                    event.register(Registries.TRIGGER_TYPE, id, () -> trigger));
        }
    }

    private static void registerGameRules(RegisterEvent event) {
        event.register(Registries.GAME_RULE, helper -> AntarchyGameRules.bootstrap((name, rule) -> {
            helper.register(Antarchy.id(name), rule);
            return rule;
        }));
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
    }

    private static boolean isModLoaded(String modId) {
        try {
            return ModList.get().isLoaded(modId);
        } catch (Throwable ignored) {
            return false;
        }
    }
}
