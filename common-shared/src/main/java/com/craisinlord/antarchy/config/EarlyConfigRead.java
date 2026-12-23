package com.craisinlord.antarchy.config;

import com.craisinlord.antarchy.config.AntarchyConfigCatalog.Section;
import com.craisinlord.antarchy.config.ConfigOption.BooleanOption;
import com.craisinlord.antarchy.config.ConfigOption.DoubleOption;
import com.craisinlord.antarchy.config.ConfigOption.FloatOption;
import com.craisinlord.antarchy.config.ConfigOption.IntOption;
import com.craisinlord.antarchy.config.ConfigOption.StringOption;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class EarlyConfigRead {
    private EarlyConfigRead() {
    }

    public static void apply(Section section, Function<List<String>, Object> lookup) {
        for (ConfigOption<?> option : AntarchyOptions.options()) {
            if (option.section() != section || !option.inToml()) {
                continue;
            }
            Object value = read(option, lookup.apply(option.path()));
            if (value != null) {
                option.accept(value);
            }
        }
    }

    private static Object read(ConfigOption<?> option, Object raw) {
        if (raw == null) {
            return null;
        }
        if (option instanceof BooleanOption) {
            return raw instanceof Boolean ? raw : null;
        }
        if (option instanceof IntOption number) {
            return raw instanceof Number n ? (int) clamp(n.doubleValue(), number.min(), number.max()) : null;
        }
        if (option instanceof DoubleOption number) {
            return raw instanceof Number n ? clamp(n.doubleValue(), number.min(), number.max()) : null;
        }
        if (option instanceof FloatOption number) {
            return raw instanceof Number n ? clamp(n.doubleValue(), number.min(), number.max()) : null;
        }
        StringOption text = (StringOption) option;
        if (text.isList()) {
            return raw instanceof List<?> list ? list.stream().map(String::valueOf).collect(Collectors.joining(",")) : null;
        }
        return raw instanceof String ? raw : null;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
