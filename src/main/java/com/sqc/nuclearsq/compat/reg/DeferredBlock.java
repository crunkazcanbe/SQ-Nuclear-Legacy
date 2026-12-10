package com.sqc.nuclearsq.compat.reg;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import java.util.function.Supplier;

public class DeferredBlock<T extends Block> extends DeferredHolder<Block, T> {
    public DeferredBlock(ResourceLocation id, Supplier<? extends T> f) { super(id, f); }
    public Item asItem() { return Item.getItemFromBlock(get()); }
    public ItemStack toStack() { return new ItemStack(get()); }
    public ItemStack toStack(int n) { return new ItemStack(get(), n); }
}
