package com.sqc.nuclearsq.compat.config;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** NeoForge ModConfigSpec over a 1.12 Forge Configuration file (same keys/comments/ranges). Call load(file) in preInit. */
public final class ModConfigSpec {
    private final List<ConfigValue<?>> values;
    private Configuration cfg;

    private ModConfigSpec(List<ConfigValue<?>> values) { this.values = values; }

    public boolean isLoaded() { return cfg != null; }

    public void load(File file) {
        cfg = new Configuration(file);
        cfg.load();
        for (ConfigValue<?> v : values) v.bind(cfg);
        if (cfg.hasChanged()) cfg.save();
    }

    public void save() { if (cfg != null) { for (ConfigValue<?> v : values) v.write(); cfg.save(); } }

    public static final class Builder {
        private final List<String> path = new ArrayList<>();
        private final List<ConfigValue<?>> values = new ArrayList<>();
        private String[] comment = new String[0];

        public Builder push(String s) { path.add(s); return this; }
        public Builder pop() { path.remove(path.size() - 1); return this; }
        public Builder comment(String... c) { comment = c; return this; }
        public Builder translation(String k) { return this; }
        public Builder worldRestart() { return this; }
        public Builder gameRestart() { return this; }

        private String cat() { return path.isEmpty() ? "general" : String.join(".", path); }
        private <V extends ConfigValue<?>> V add(V v) { v.cat = cat(); v.comment = String.join("\n", comment); comment = new String[0]; values.add(v); return v; }

        public BooleanValue define(String key, boolean def) { return add(new BooleanValue(key, def)); }
        public <T> ConfigValue<T> define(String key, T def) { return add(new ConfigValue<>(key, def)); }
        public IntValue defineInRange(String key, int def, int min, int max) { return add(new IntValue(key, def, min, max)); }
        public LongValue defineInRange(String key, long def, long min, long max) { return add(new LongValue(key, def, min, max)); }
        public DoubleValue defineInRange(String key, double def, double min, double max) { return add(new DoubleValue(key, def, min, max)); }
        public <E extends Enum<E>> EnumValue<E> defineEnum(String key, E def) { return add(new EnumValue<>(key, def)); }
        public ModConfigSpec build() { return new ModConfigSpec(new ArrayList<>(values)); }
    }

    public static class ConfigValue<T> implements Supplier<T> {
        final String key; final T def; String cat, comment; T value; Property prop;
        ConfigValue(String key, T def) { this.key = key; this.def = def; this.value = def; }
        public T get() { return value; }
        public T getDefault() { return def; }
        public void set(T v) { value = v; write(); }
        public void save() { if (prop != null) { write(); } }
        @SuppressWarnings("unchecked")
        void bind(Configuration c) { prop = c.get(cat, key, String.valueOf(def), comment); value = (T) (Object) prop.getString(); }
        void write() { if (prop != null) prop.set(String.valueOf(value)); }
    }
    public static final class BooleanValue extends ConfigValue<Boolean> {
        BooleanValue(String k, boolean d) { super(k, d); }
        public boolean getAsBoolean() { return value; }
        @Override void bind(Configuration c) { prop = c.get(cat, key, def, comment); value = prop.getBoolean(def); }
    }
    public static final class IntValue extends ConfigValue<Integer> {
        final int min, max;
        IntValue(String k, int d, int min, int max) { super(k, d); this.min = min; this.max = max; }
        public int getAsInt() { return value; }
        @Override void bind(Configuration c) { prop = c.get(cat, key, def, comment, min, max); value = Math.max(min, Math.min(max, prop.getInt(def))); }
    }
    public static final class LongValue extends ConfigValue<Long> {
        final long min, max;
        LongValue(String k, long d, long min, long max) { super(k, d); this.min = min; this.max = max; }
        public long getAsLong() { return value; }
        @Override void bind(Configuration c) {
            prop = c.get(cat, key, String.valueOf(def), comment + " [range: " + min + " ~ " + max + "]");
            long v; try { v = Long.parseLong(prop.getString().trim()); } catch (NumberFormatException e) { v = def; }
            value = Math.max(min, Math.min(max, v));
        }
    }
    public static final class DoubleValue extends ConfigValue<Double> {
        final double min, max;
        DoubleValue(String k, double d, double min, double max) { super(k, d); this.min = min; this.max = max; }
        public double getAsDouble() { return value; }
        @Override void bind(Configuration c) { prop = c.get(cat, key, def, comment, min, max); value = Math.max(min, Math.min(max, prop.getDouble(def))); }
    }
    public static final class EnumValue<E extends Enum<E>> extends ConfigValue<E> {
        EnumValue(String k, E d) { super(k, d); }
        @Override void bind(Configuration c) {
            prop = c.get(cat, key, def.name(), comment);
            try { value = Enum.valueOf(def.getDeclaringClass(), prop.getString().trim()); } catch (IllegalArgumentException e) { value = def; }
        }
        @Override void write() { if (prop != null) prop.set(value.name()); }
    }
}
