package com.craisinlord.antarchy.fabric;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchyConfigCatalog;
import com.craisinlord.antarchy.config.AntarchyOptions;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.config.ConfigOption;
import com.craisinlord.antarchy.config.ConfigResetGuard;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

public final class AntarchyConfigModuleFabric {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create();
    private static final Path CONFIG_DIR = FabricLoader.getInstance()
            .getConfigDir()
            .resolve(Antarchy.MODID);
    private static final Path LEGACY_CONFIG_PATH = CONFIG_DIR.resolve("antarchy.json");
    private static final Map<String, SettingBinding> SETTINGS = buildBindings();

    private AntarchyConfigModuleFabric() {
    }

    public static void init() {
        AntarchySettings.setPrimordialGrassSaver(AntarchyConfigModuleFabric::persist);
        ConfigResetGuard.migrateIfNeeded(
                CONFIG_DIR,
                ConfigSection.MOBS.path,
                ConfigSection.TOOLS.path,
                ConfigSection.MISC.path,
                LEGACY_CONFIG_PATH
        );
        JsonObject legacy = readConfig(LEGACY_CONFIG_PATH);
        Map<ConfigSection, JsonObject> loaded = new LinkedHashMap<>();
        Map<ConfigSection, JsonObject> normalized = new LinkedHashMap<>();

        for (ConfigSection section : ConfigSection.values()) {
            loaded.put(section, readConfig(section.path));
            normalized.put(section, new JsonObject());
        }

        for (Map.Entry<String, SettingBinding> entry : SETTINGS.entrySet()) {
            String key = entry.getKey();
            SettingBinding binding = entry.getValue();
            JsonObject loadedSection = loaded.get(binding.section);
            JsonElement element = loadedSection != null ? loadedSection.get(key) : null;
            if (element == null) {
                for (JsonObject otherSection : loaded.values()) {
                    if (otherSection != null && otherSection != loadedSection && otherSection.has(key)) {
                        element = otherSection.get(key);
                        break;
                    }
                }
            }
            if (element == null && legacy != null) {
                element = legacy.get(key);
            }
            Object value = binding.readValue(element);
            binding.apply(value);
            normalized.get(binding.section).add(key, binding.toJson(value));
        }

        for (Map.Entry<ConfigSection, JsonObject> entry : normalized.entrySet()) {
            writeConfig(entry.getKey().path, entry.getValue());
        }
    }

    public static Map<String, SettingBinding> getBindings() {
        return SETTINGS;
    }

    public static void persist() {
        Map<ConfigSection, JsonObject> normalized = new LinkedHashMap<>();
        for (ConfigSection section : ConfigSection.values()) {
            normalized.put(section, new JsonObject());
        }

        for (Map.Entry<String, SettingBinding> entry : SETTINGS.entrySet()) {
            SettingBinding binding = entry.getValue();
            normalized.get(binding.section).add(entry.getKey(), binding.toJson(binding.getCurrentValue()));
        }

        for (Map.Entry<ConfigSection, JsonObject> entry : normalized.entrySet()) {
            writeConfig(entry.getKey().path, entry.getValue());
        }
    }

    private static JsonObject readConfig(Path path) {
        if (!Files.exists(path)) {
            return null;
        }

        try (Reader reader = Files.newBufferedReader(path)) {
            JsonElement parsed = JsonParser.parseReader(reader);
            if (parsed.isJsonObject()) {
                return parsed.getAsJsonObject();
            }
            Antarchy.LOGGER.warn("Fabric config at {} is not a JSON object, using defaults", path);
        } catch (IOException | JsonParseException e) {
            Antarchy.LOGGER.warn("Failed to read Fabric config at {}, using defaults", path, e);
        }

        keepUnreadable(path);
        return null;
    }

    private static void keepUnreadable(Path path) {
        Path copy = path.resolveSibling(path.getFileName() + ".broken");
        try {
            Files.copy(path, copy, StandardCopyOption.REPLACE_EXISTING);
            Antarchy.LOGGER.warn("Kept the unreadable config as {}", copy);
        } catch (IOException e) {
            Antarchy.LOGGER.warn("Could not back up the unreadable config at {}", path, e);
        }
    }

    private static void writeConfig(Path path, JsonObject root) {
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path)) {
                GSON.toJson(root, writer);
            }
        } catch (IOException e) {
            Antarchy.LOGGER.warn("Failed to write Fabric config at {}", path, e);
        }
    }

    private static Map<String, SettingBinding> buildBindings() {
        return AntarchyOptions.options().stream()
                .filter(ConfigOption::onFabric)
                .sorted(Comparator.comparing(ConfigOption::name))
                .collect(LinkedHashMap::new, (bindings, option) -> bindings.put(
                        option.name(),
                        new SettingBinding(option, toConfigSection(option.fabricSection()))), Map::putAll);
    }

    private static ConfigSection toConfigSection(AntarchyConfigCatalog.Section section) {
        return switch (section) {
            case MOBS -> ConfigSection.MOBS;
            case TOOLS -> ConfigSection.TOOLS;
            case MISC -> ConfigSection.MISC;
        };
    }

    public enum ConfigSection {
        MOBS("antarchy_mobs.json"),
        TOOLS("antarchy_tools.json"),
        MISC("antarchy_misc.json");

        private final Path path;

        ConfigSection(String fileName) {
            this.path = CONFIG_DIR.resolve(fileName);
        }

    }

    public static final class SettingBinding {
        private final ConfigOption<?> option;
        private final ConfigSection section;

        private SettingBinding(ConfigOption<?> option, ConfigSection section) {
            this.option = option;
            this.section = section;
        }

        public String getName() {
            return option.name();
        }

        public ConfigSection getSection() {
            return section;
        }

        public Class<?> getType() {
            return switch (option.type()) {
                case BOOLEAN -> boolean.class;
                case INTEGER -> int.class;
                case DOUBLE -> double.class;
                case FLOAT -> float.class;
                case STRING -> String.class;
            };
        }

        public Object getValue() {
            return getCurrentValue();
        }

        public void setValue(Object value) {
            apply(value);
        }

        private Object readValue(JsonElement element) {
            Object defaultValue = getCurrentValue();
            if (element == null || element.isJsonNull()) {
                return defaultValue;
            }

            try {
                return switch (option.type()) {
                    case BOOLEAN -> element.getAsBoolean();
                    case INTEGER -> element.getAsInt();
                    case DOUBLE -> element.getAsDouble();
                    case FLOAT -> element.getAsFloat();
                    case STRING -> element.getAsString();
                };
            } catch (RuntimeException e) {
                Antarchy.LOGGER.warn("Invalid Fabric config value for {}, using default", option.name(), e);
            }

            return defaultValue;
        }

        private void apply(Object value) {
            option.accept(value);
        }

        private JsonElement toJson(Object value) {
            return GSON.toJsonTree(value);
        }

        private Object getCurrentValue() {
            return option.value();
        }
    }
}
