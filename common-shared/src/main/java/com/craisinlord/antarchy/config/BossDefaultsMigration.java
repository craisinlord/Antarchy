package com.craisinlord.antarchy.config;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.ConfigOption.DoubleOption;
import com.craisinlord.antarchy.config.ConfigOption.IntOption;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class BossDefaultsMigration {
    private static final String BACKUP_SUFFIX = ".before-2.6.bak";
    private static final Pattern TOML_TABLE = Pattern.compile("^\\s*\\[([^\\[\\]]+)]\\s*(?:#.*)?$");
    private static final Pattern TOML_NUMBER = Pattern.compile("^(\\s*\"?([A-Za-z0-9_-]+)\"?\\s*=\\s*)([-+0-9.eE_]+)(\\s*(?:#.*)?\\r?)$");

    private static final Map<String, Double> OLD_SHARED_DEFAULTS = Map.ofEntries(
            Map.entry("alphaMantisHealth", 250.0D),
            Map.entry("krakenAttackDamage", 10.0D),
            Map.entry("herculesBeetleArmorPierce", 0.5D),
            Map.entry("herculesBeetleMostHealthPerHit", 0.6D),
            Map.entry("alphaMantisDamageRange", 25.0D),
            Map.entry("attitudeAdjusterBaseDamage", 47.0D),
            Map.entry("krakensGraspAttackDamage", 16.0D),
            Map.entry("royalAssailantHelmetDoubleDamageChance", 0.06D),
            Map.entry("royalAssailantChestplateDoubleDamageChance", 0.08D),
            Map.entry("royalAssailantLeggingsDoubleDamageChance", 0.07D),
            Map.entry("royalAssailantBootsDoubleDamageChance", 0.05D),
            Map.entry("royalGuardianHelmetNoDamageChance", 0.06D),
            Map.entry("royalGuardianChestplateNoDamageChance", 0.08D),
            Map.entry("royalGuardianLeggingsNoDamageChance", 0.07D),
            Map.entry("royalGuardianBootsNoDamageChance", 0.05D));
    private static final Map<String, Double> OLD_TOML_ONLY_DEFAULTS = Map.of("krakensGraspThrownDamage", 16.0D);

    private static final Map<String, Double> OLD_FABRIC_ONLY_DEFAULTS = Map.ofEntries(
            Map.entry("krakenHealth", 1500.0D),
            Map.entry("alphaMantisHealth", 380.0D),
            Map.entry("krakensGraspThrownDamage", 32.0D),
            Map.entry("bigBerthaAttackDamage", 62.0D),
            Map.entry("battleAxeAttackDamage", 50.0D),
            Map.entry("ultimateSwordAttackDamage", 34.0D),
            Map.entry("ultimateAxeAttackDamage", 42.0D),
            Map.entry("ultimatePickaxeAttackDamage", 24.0D),
            Map.entry("ultimateShovelAttackDamage", 26.0D),
            Map.entry("nightmareSwordBaseDamage", 18.0D),
            Map.entry("bomberHealth", 15.0D),
            Map.entry("springbugPounceDamage", 12.0D),
            Map.entry("brutalflyArmorToughness", 5.0D),
            Map.entry("flytrapHealth", 160.0D),
            Map.entry("reverieDangerousFallDistance", 4.0D),
            Map.entry("nightmareHealth", 380.0D),
            Map.entry("basiliskHealth", 320.0D),
            Map.entry("basiliskMovementSpeed", 0.18D),
            Map.entry("lucidHealth", 70.0D),
            Map.entry("vortexLensPullStrength", 0.65D),
            Map.entry("vortexLensPushStrength", 0.65D),
            Map.entry("vortexLensLaunchStrength", 1.4D),
            Map.entry("queenManticoreCap", 15.0D),
            Map.entry("toreterrorSpinDamage", 6.0D),
            Map.entry("toreterrorSpinKnockback", 0.9D),
            Map.entry("ultimateHelmetArmorValue", 6.0D),
            Map.entry("ultimateChestplateArmorValue", 11.0D),
            Map.entry("ultimateLeggingsArmorValue", 9.0D),
            Map.entry("ultimateBootsArmorValue", 6.0D),
            Map.entry("ultimateHelmetArmorToughness", 4.5D),
            Map.entry("ultimateChestplateArmorToughness", 4.5D),
            Map.entry("ultimateLeggingsArmorToughness", 4.5D),
            Map.entry("ultimateBootsArmorToughness", 4.5D),
            Map.entry("ultimateArmorKnockbackResistance", 0.15D),
            Map.entry("nightmareHelmetArmorValue", 4.0D),
            Map.entry("nightmareChestplateArmorValue", 9.0D),
            Map.entry("nightmareLeggingsArmorValue", 7.0D),
            Map.entry("nightmareBootsArmorValue", 4.0D),
            Map.entry("nightmareHelmetArmorToughness", 4.0D),
            Map.entry("nightmareChestplateArmorToughness", 4.0D),
            Map.entry("nightmareLeggingsArmorToughness", 4.0D),
            Map.entry("nightmareBootsArmorToughness", 4.0D),
            Map.entry("nightmareHelmetDoubleDamageChance", 0.05D),
            Map.entry("nightmareChestplateDoubleDamageChance", 0.07D),
            Map.entry("nightmareLeggingsDoubleDamageChance", 0.07D),
            Map.entry("nightmareBootsDoubleDamageChance", 0.05D),
            Map.entry("bloodCrystalHardMaxShields", 10.0D),
            Map.entry("bloodCrystalHelmetDefense", 3.0D),
            Map.entry("bloodCrystalChestplateDefense", 7.0D),
            Map.entry("bloodCrystalLeggingsDefense", 6.0D),
            Map.entry("bloodCrystalBootsDefense", 3.0D),
            Map.entry("bloodCrystalArmorToughness", 2.0D),
            Map.entry("rpoLauncherLaunchVelocity", 1.8D),
            Map.entry("rpoLauncherExplosionDamage", 34.0D),
            Map.entry("rpoLauncherExplosionRadius", 14.0D),
            Map.entry("sizeRayMaxScale", 10.0D));

    private static final List<Map<String, Double>> TOML_HISTORY =
            List.of(AntarchyConfigVersion.OLD_TOML_DEFAULTS, OLD_SHARED_DEFAULTS, OLD_TOML_ONLY_DEFAULTS);
    private static final List<Map<String, Double>> FABRIC_HISTORY =
            List.of(AntarchyConfigVersion.OLD_FABRIC_DEFAULTS, OLD_SHARED_DEFAULTS, OLD_FABRIC_ONLY_DEFAULTS);

    private BossDefaultsMigration() {
    }

    static boolean apply(Path file) {
        if (!Files.exists(file)) {
            return true;
        }
        try {
            boolean json = file.getFileName().toString().endsWith(".json");
            String before = Files.readString(file);
            List<String> changes = new ArrayList<>();
            String after = json ? updateJson(before, changes) : updateToml(before, changes);
            if (changes.isEmpty()) {
                return true;
            }
            Path backup = file.resolveSibling(file.getFileName() + BACKUP_SUFFIX);
            if (!Files.exists(backup)) {
                Files.copy(file, backup);
            }
            Path updated = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(updated, after);
            Files.move(updated, file, StandardCopyOption.REPLACE_EXISTING);
            Antarchy.LOGGER.info("Moved old default settings in {} to the new defaults ({}). The previous file is saved as {}",
                    file, String.join(", ", changes), backup.getFileName());
            return true;
        } catch (IOException e) {
            Antarchy.LOGGER.warn("Could not update old default settings in {}", file, e);
            return false;
        }
    }

    private static String updateToml(String text, List<String> changes) {
        String[] lines = text.split("\n", -1);
        String table = "";
        for (int i = 0; i < lines.length; i++) {
            Matcher header = TOML_TABLE.matcher(lines[i]);
            if (header.matches()) {
                table = header.group(1).replace("\"", "").replace(" ", "") + ".";
                continue;
            }
            Matcher number = TOML_NUMBER.matcher(lines[i]);
            if (!number.matches()) {
                continue;
            }
            DoubleOption option = byPath(table + number.group(2));
            if (option == null) {
                continue;
            }
            if (isOldDefault(option, number.group(3), option.tomlDefault(), TOML_HISTORY)) {
                changes.add(option.name() + " " + number.group(3) + " -> " + option.tomlDefault());
                lines[i] = number.group(1) + option.tomlDefault() + number.group(4);
            }
        }
        return String.join("\n", lines);
    }

    private static String updateJson(String text, List<String> changes) {
        for (ConfigOption<?> option : AntarchyOptions.options()) {
            Number current = defaultOf(option);
            if (current == null) {
                continue;
            }
            Matcher number = Pattern.compile("(\"" + option.name() + "\"\\s*:\\s*)([-+0-9.eE]+)").matcher(text);
            if (number.find() && isOldDefault(option, number.group(2), current.doubleValue(), FABRIC_HISTORY)) {
                changes.add(option.name() + " " + number.group(2) + " -> " + current);
                text = text.substring(0, number.start()) + number.group(1) + current + text.substring(number.end());
            }
        }
        return text;
    }

    private static Number defaultOf(ConfigOption<?> option) {
        if (option instanceof DoubleOption number) {
            return number.defaultValue();
        }
        return option instanceof IntOption number ? number.defaultValue() : null;
    }

    private static boolean isOldDefault(ConfigOption<?> option, String written, double current, List<Map<String, Double>> history) {
        double value;
        try {
            value = Double.parseDouble(written.replace("_", ""));
        } catch (NumberFormatException e) {
            return false;
        }
        if (value == current) {
            return false;
        }
        return history.stream().map(defaults -> defaults.get(option.name())).anyMatch(old -> old != null && old == value);
    }

    private static DoubleOption byPath(String path) {
        for (ConfigOption<?> option : AntarchyOptions.options()) {
            if (option instanceof DoubleOption number && option.inToml() && String.join(".", option.path()).equals(path)) {
                return number;
            }
        }
        return null;
    }
}
