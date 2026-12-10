package com.sqc.nuclearsq.compat.item;

import net.minecraft.item.ItemStack;

/** 1.21 BlockEntity.DataComponentInput: read access to the placed item's components */
public final class DataComponentInput {
    public final ItemStack stack;
    public DataComponentInput(ItemStack stack) { this.stack = stack; }
    public <T> T get(DataComponentType<T> type) { return Components.get(stack, type); }
    public <T> T getOrDefault(DataComponentType<T> type, T def) { return Components.getOrDefault(stack, type, def); }
}
