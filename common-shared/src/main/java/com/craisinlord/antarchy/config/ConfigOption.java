package com.craisinlord.antarchy.config;

import com.craisinlord.antarchy.config.AntarchyConfigCatalog.Section;
import com.craisinlord.antarchy.config.AntarchyConfigCatalog.ValueType;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

public abstract class ConfigOption<O extends ConfigOption<O>> {
    private final String name;
    private final Section section;
    private final List<String> path;
    private final String[] comment;
    private Section fabricSection;
    private boolean onFabric = true;
    private boolean present = true;

    ConfigOption(String name, Section section, List<String> path, String[] comment) {
        this.name = name;
        this.section = section;
        this.fabricSection = section;
        this.path = path;
        this.comment = comment;
    }

    public String name() {
        return name;
    }

    public Section section() {
        return section;
    }

    public Section fabricSection() {
        return fabricSection;
    }

    public List<String> path() {
        return path;
    }

    public String[] comment() {
        return comment.clone();
    }

    public boolean inToml() {
        return path != null;
    }

    public boolean onFabric() {
        return onFabric;
    }

    boolean present() {
        return present;
    }

    public abstract ValueType type();

    public abstract Object value();

    public abstract void accept(Object value);

    O fabricSection(Section section) {
        fabricSection = section;
        return self();
    }

    O tomlOnly() {
        onFabric = false;
        return self();
    }

    O when(boolean condition) {
        present = condition;
        return self();
    }

    @SuppressWarnings("unchecked")
    private O self() {
        return (O) this;
    }

    public static final class BooleanOption extends ConfigOption<BooleanOption> {
        private final boolean defaultValue;
        private boolean tomlDefault;
        private boolean value;

        BooleanOption(String name, Section section, List<String> path, boolean defaultValue, String[] comment) {
            super(name, section, path, comment);
            this.defaultValue = defaultValue;
            this.tomlDefault = defaultValue;
            this.value = defaultValue;
        }

        public boolean get() {
            return value;
        }

        public void set(boolean value) {
            this.value = value;
        }

        public boolean defaultValue() {
            return defaultValue;
        }

        public boolean tomlDefault() {
            return tomlDefault;
        }

        BooleanOption tomlDefault(boolean value) {
            tomlDefault = value;
            return this;
        }

        @Override
        public ValueType type() {
            return ValueType.BOOLEAN;
        }

        @Override
        public Object value() {
            return value;
        }

        @Override
        public void accept(Object value) {
            set((Boolean) value);
        }
    }

    public static final class IntOption extends ConfigOption<IntOption> {
        private final int defaultValue;
        private final int min;
        private final int max;
        private int tomlDefault;
        private boolean clamped;
        private int value;

        IntOption(String name, Section section, List<String> path, int defaultValue, int min, int max, String[] comment) {
            super(name, section, path, comment);
            this.defaultValue = defaultValue;
            this.tomlDefault = defaultValue;
            this.min = min;
            this.max = max;
            this.value = defaultValue;
        }

        public int get() {
            return value;
        }

        public void set(int value) {
            this.value = clamped ? Math.max(min, Math.min(max, value)) : value;
        }

        public int defaultValue() {
            return defaultValue;
        }

        public int tomlDefault() {
            return tomlDefault;
        }

        public int min() {
            return min;
        }

        public int max() {
            return max;
        }

        IntOption tomlDefault(int value) {
            tomlDefault = value;
            return this;
        }

        IntOption clamped() {
            clamped = true;
            return this;
        }

        @Override
        public ValueType type() {
            return ValueType.INTEGER;
        }

        @Override
        public Object value() {
            return value;
        }

        @Override
        public void accept(Object value) {
            set(((Number) value).intValue());
        }
    }

    public static final class DoubleOption extends ConfigOption<DoubleOption> {
        private final double defaultValue;
        private final double min;
        private final double max;
        private double tomlDefault;
        private boolean clamped;
        private double value;

        DoubleOption(String name, Section section, List<String> path, double defaultValue, double min, double max, String[] comment) {
            super(name, section, path, comment);
            this.defaultValue = defaultValue;
            this.tomlDefault = defaultValue;
            this.min = min;
            this.max = max;
            this.value = defaultValue;
        }

        public double get() {
            return value;
        }

        public void set(double value) {
            this.value = clamped ? Math.max(min, Math.min(max, value)) : value;
        }

        public double defaultValue() {
            return defaultValue;
        }

        public double tomlDefault() {
            return tomlDefault;
        }

        public double min() {
            return min;
        }

        public double max() {
            return max;
        }

        DoubleOption tomlDefault(double value) {
            tomlDefault = value;
            return this;
        }

        DoubleOption clamped() {
            clamped = true;
            return this;
        }

        @Override
        public ValueType type() {
            return ValueType.DOUBLE;
        }

        @Override
        public Object value() {
            return value;
        }

        @Override
        public void accept(Object value) {
            set(((Number) value).doubleValue());
        }
    }

    public static final class FloatOption extends ConfigOption<FloatOption> {
        private final float defaultValue;
        private final double tomlDefault;
        private final double min;
        private final double max;
        private float value;

        FloatOption(String name, Section section, List<String> path, double defaultValue, double min, double max, String[] comment) {
            super(name, section, path, comment);
            this.defaultValue = (float) defaultValue;
            this.tomlDefault = defaultValue;
            this.min = min;
            this.max = max;
            this.value = this.defaultValue;
        }

        public float get() {
            return value;
        }

        public void set(float value) {
            this.value = value;
        }

        public float defaultValue() {
            return defaultValue;
        }

        public double tomlDefault() {
            return tomlDefault;
        }

        public double min() {
            return min;
        }

        public double max() {
            return max;
        }

        @Override
        public ValueType type() {
            return ValueType.FLOAT;
        }

        @Override
        public Object value() {
            return value;
        }

        @Override
        public void accept(Object value) {
            set(((Number) value).floatValue());
        }
    }

    public static final class StringOption extends ConfigOption<StringOption> {
        private final String defaultValue;
        private final boolean list;
        private final List<Consumer<String>> listeners = new ArrayList<>();
        private UnaryOperator<String> normalizer = UnaryOperator.identity();
        private String value;

        StringOption(String name, Section section, List<String> path, String defaultValue, boolean list, String[] comment) {
            super(name, section, path, comment);
            this.defaultValue = defaultValue;
            this.list = list;
            this.value = defaultValue;
        }

        public String get() {
            return value;
        }

        public void set(String value) {
            this.value = normalizer.apply(value);
            for (Consumer<String> listener : listeners) {
                listener.accept(this.value);
            }
        }

        public String defaultValue() {
            return defaultValue;
        }

        public boolean isList() {
            return list;
        }

        void normalize(UnaryOperator<String> normalizer) {
            this.normalizer = normalizer;
        }

        void onChange(Consumer<String> listener) {
            listeners.add(listener);
        }

        @Override
        public ValueType type() {
            return ValueType.STRING;
        }

        @Override
        public Object value() {
            return value;
        }

        @Override
        public void accept(Object value) {
            set((String) value);
        }
    }
}
