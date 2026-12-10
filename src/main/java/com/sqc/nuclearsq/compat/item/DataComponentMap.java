package com.sqc.nuclearsq.compat.item;

import net.minecraft.item.ItemStack;

/** 1.21 DataComponentMap(.Builder) on 1.12: components live in an ItemStack's NBT, so this just carries that stack */
public final class DataComponentMap {
    public final ItemStack stack;
    public DataComponentMap(ItemStack stack) { this.stack = stack; }
    public static final class Builder {
        public final ItemStack stack;
        public Builder(ItemStack stack) { this.stack = stack; }
        public <T> Builder set(DataComponentType<T> type, T value) { Components.set(stack, type, value); return this; }
    }
}
