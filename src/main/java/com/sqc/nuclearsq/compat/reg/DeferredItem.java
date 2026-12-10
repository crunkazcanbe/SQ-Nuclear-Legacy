package com.sqc.nuclearsq.compat.reg;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import java.util.function.Supplier;

public class DeferredItem<T extends Item> extends DeferredHolder<Item, T> {
    public DeferredItem(ResourceLocation id, Supplier<? extends T> f) { super(id, f); }
    public Item asItem() { return get(); }
    public ItemStack toStack() { return new ItemStack(get()); }
    public ItemStack toStack(int n) { return new ItemStack(get(), n); }
    /** a holder for an item registered elsewhere under this id (looked up in the Forge registry when first used) */
    public static <I extends Item> DeferredItem<I> createItem(ResourceLocation id) {
        @SuppressWarnings("unchecked") Supplier<I> s = () -> (I) net.minecraftforge.fml.common.registry.ForgeRegistries.ITEMS.getValue(id);
        return new DeferredItem<>(id, s);
    }
}
