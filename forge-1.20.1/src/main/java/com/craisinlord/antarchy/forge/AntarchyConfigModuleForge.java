package com.craisinlord.antarchy.forge;

import com.craisinlord.antarchy.config.AntarchyConfigCatalog.Section;
import com.craisinlord.antarchy.config.AntarchyOptions;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.config.ConfigOption;
import com.craisinlord.antarchy.config.ConfigOption.BooleanOption;
import com.craisinlord.antarchy.config.ConfigOption.DoubleOption;
import com.craisinlord.antarchy.config.ConfigOption.FloatOption;
import com.craisinlord.antarchy.config.ConfigOption.IntOption;
import com.craisinlord.antarchy.config.ConfigOption.StringOption;
import com.craisinlord.antarchy.config.ConfigResetGuard;
import com.craisinlord.antarchy.config.EarlyConfigRead;
import com.craisinlord.antarchy.Antarchy;
import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.toml.TomlParser;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.loading.FMLPaths;

public final class AntarchyConfigModuleForge {
    private static final Map<ConfigOption<?>, ForgeConfigSpec.ConfigValue<?>> VALUES = new IdentityHashMap<>();

    private AntarchyConfigModuleForge() {}

    public static void init() {
        AntarchySettings.useTomlToreterrorSpinDefault();
        AntarchySettings.setPrimordialGrassSaver(() -> save(AntarchyMiscConfig.SPEC,
                AntarchyOptions.PRIMORDIAL_GRASS_DYNAMIC, AntarchyOptions.PRIMORDIAL_GRASS_QUALITY));
        Path configDir = FMLPaths.CONFIGDIR.get().resolve("antarchy");
        ConfigResetGuard.migrateIfNeeded(
                configDir,
                configDir.resolve("antarchy_mobs.toml"),
                configDir.resolve("antarchy_tools.toml"),
                configDir.resolve("antarchy_misc.toml")
        );
        readEarly(configDir.resolve("antarchy_mobs.toml"), Section.MOBS);
        readEarly(configDir.resolve("antarchy_tools.toml"), Section.TOOLS);
        readEarly(configDir.resolve("antarchy_misc.toml"), Section.MISC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, AntarchyMobsConfig.SPEC,  "antarchy/antarchy_mobs.toml");
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, AntarchyToolsConfig.SPEC, "antarchy/antarchy_tools.toml");
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, AntarchyMiscConfig.SPEC,  "antarchy/antarchy_misc.toml");
        AntarchyForge.modEventBusTempHolder.addListener(AntarchyConfigModuleForge::onConfigChange);
    }

    private static void readEarly(Path file, Section section) {
        if (!Files.isRegularFile(file)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(file)) {
            CommentedConfig toml = new TomlParser().parse(reader);
            EarlyConfigRead.apply(section, toml::get);
        } catch (Exception e) {
            Antarchy.LOGGER.warn("Could not read {} before registration; mob stats use built-in defaults", file, e);
        }
    }

    static ForgeConfigSpec buildSpec(Section section) {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        List<String> pushed = new ArrayList<>();
        for (ConfigOption<?> option : AntarchyOptions.options()) {
            if (option.section() != section || !option.inToml()) {
                continue;
            }
            List<String> path = option.path();
            List<String> group = path.subList(0, path.size() - 1);
            int shared = 0;
            while (shared < pushed.size() && shared < group.size() && pushed.get(shared).equals(group.get(shared))) {
                shared++;
            }
            if (shared < pushed.size()) {
                b.pop(pushed.size() - shared);
                pushed = new ArrayList<>(pushed.subList(0, shared));
            }
            for (String level : group.subList(shared, group.size())) {
                b.push(level);
                pushed.add(level);
            }
            if (option.comment().length > 0) {
                b.comment(option.comment());
            }
            VALUES.put(option, define(b, option, path.get(path.size() - 1)));
        }
        if (!pushed.isEmpty()) {
            b.pop(pushed.size());
        }
        return b.build();
    }

    private static ForgeConfigSpec.ConfigValue<?> define(ForgeConfigSpec.Builder b, ConfigOption<?> option, String key) {
        if (option instanceof BooleanOption bool) {
            return b.define(key, bool.tomlDefault());
        }
        if (option instanceof IntOption number) {
            return b.defineInRange(key, number.tomlDefault(), number.min(), number.max());
        }
        if (option instanceof DoubleOption number) {
            return b.defineInRange(key, number.tomlDefault(), number.min(), number.max());
        }
        if (option instanceof FloatOption number) {
            return b.defineInRange(key, number.tomlDefault(), number.min(), number.max());
        }
        StringOption text = (StringOption) option;
        if (text.isList()) {
            return b.defineListAllowEmpty(key, List.of(text.defaultValue().split(",")), entry -> entry instanceof String);
        }
        return b.define(key, text.defaultValue(), AntarchyConfigModuleForge::isValidDimensionId);
    }

    private static boolean isValidDimensionId(Object value) {
        return value instanceof String s && ResourceLocation.tryParse(s) != null;
    }

    private static void onConfigChange(ModConfigEvent event) {
        if (event instanceof ModConfigEvent.Reloading) {
            return;
        }
        var spec = event.getConfig().getSpec();
        if (spec == AntarchyMobsConfig.SPEC) {
            bake(Section.MOBS);
            return;
        }

        if (spec == AntarchyToolsConfig.SPEC) {
            bake(Section.TOOLS);
            return;
        }

        if (spec == AntarchyMiscConfig.SPEC) {
            bake(Section.MISC);
        }
    }

    private static void bake(Section section) {
        for (ConfigOption<?> option : AntarchyOptions.options()) {
            if (option.section() == section && option.inToml()) {
                Object value = VALUES.get(option).get();
                if (value instanceof List<?> list) {
                    value = list.stream().map(String::valueOf).collect(Collectors.joining(","));
                }
                option.accept(value);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static void save(ForgeConfigSpec spec, ConfigOption<?>... options) {
        for (ConfigOption<?> option : options) {
            ((ForgeConfigSpec.ConfigValue<Object>) VALUES.get(option)).set(option.value());
        }
        spec.save();
    }
}
