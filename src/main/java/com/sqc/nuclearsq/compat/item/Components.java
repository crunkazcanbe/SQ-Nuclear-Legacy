package com.sqc.nuclearsq.compat.item;

import com.sqc.nuclearsq.compat.dfu.NbtOps;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;

import java.util.function.UnaryOperator;

/** stack.get(TYPE) / stack.set(TYPE, v) ... as static calls on 1.12 ItemStacks (the translator rewrites call sites) */
public final class Components {
    private Components() {}
    static final String ROOT = "sqc";

    private static NBTTagCompound root(ItemStack s, boolean create) {
        NBTTagCompound t = s.getTagCompound();
        if (t == null) { if (!create) return null; t = new NBTTagCompound(); s.setTagCompound(t); }
        if (!t.hasKey(ROOT, 10)) { if (!create) return null; t.setTag(ROOT, new NBTTagCompound()); }
        return t.getCompoundTag(ROOT);
    }

    public static <T> T get(ItemStack s, DataComponentType<T> type) {
        if (s == null || s.isEmpty()) return null;
        NBTTagCompound r = root(s, false);
        if (r == null || !r.hasKey(type.key)) return null;
        return type.codec.parse(NbtOps.INSTANCE, r.getTag(type.key)).result().orElse(null);
    }
    public static <T> T getOrDefault(ItemStack s, DataComponentType<T> type, T def) {
        T v = get(s, type);
        return v == null ? def : v;
    }
    public static boolean has(ItemStack s, DataComponentType<?> type) {
        NBTTagCompound r = s == null ? null : root(s, false);
        return r != null && r.hasKey(type.key);
    }
    public static <T> T set(ItemStack s, DataComponentType<T> type, T value) {
        T old = get(s, type);
        if (value == null) { remove(s, type); return old; }
        NBTBase tag = type.codec.encodeStart(NbtOps.INSTANCE, value).getOrThrow();
        root(s, true).setTag(type.key, tag);
        return old;
    }
    public static <T> T remove(ItemStack s, DataComponentType<T> type) {
        T old = get(s, type);
        NBTTagCompound r = s == null ? null : root(s, false);
        if (r != null) {
            r.removeTag(type.key);
            if (r.isEmpty()) { s.getTagCompound().removeTag(ROOT); if (s.getTagCompound().isEmpty()) s.setTagCompound(null); }
        }
        return old;
    }
    public static <T> T update(ItemStack s, DataComponentType<T> type, T def, UnaryOperator<T> f) {
        T v = f.apply(getOrDefault(s, type, def));
        set(s, type, v);
        return v;
    }
    public static <T, U> T update(ItemStack s, DataComponentType<T> type, T def, U arg, java.util.function.BiFunction<T, U, T> f) {
        T v = f.apply(getOrDefault(s, type, def), arg);
        set(s, type, v);
        return v;
    }
    public static <T> T set(DataComponentMap.Builder b, DataComponentType<T> type, T value) { return set(b.stack, type, value); }
    public static <T> T get(DataComponentInput in, DataComponentType<T> type) { return get(in.stack, type); }
    public static <T> T getOrDefault(DataComponentInput in, DataComponentType<T> type, T def) { return getOrDefault(in.stack, type, def); }
}
