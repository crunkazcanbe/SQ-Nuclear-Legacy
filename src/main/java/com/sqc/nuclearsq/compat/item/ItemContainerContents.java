package com.sqc.nuclearsq.compat.item;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.NonNullList;

import java.util.ArrayList;
import java.util.List;

/** 1.21 ItemContainerContents (DataComponents.CONTAINER) kept in the stack NBT under "container" (slot-indexed list) */
public final class ItemContainerContents {
    public static final ItemContainerContents EMPTY = new ItemContainerContents(List.of());
    private static final String KEY = "container";
    private final List<ItemStack> items;
    private ItemContainerContents(List<ItemStack> items) { this.items = items; }

    public static ItemContainerContents fromItems(List<ItemStack> l) { List<ItemStack> c = new ArrayList<>(); for (ItemStack s : l) c.add(s.copy()); return new ItemContainerContents(c); }
    public void copyInto(NonNullList<ItemStack> out) { for (int i = 0; i < out.size() && i < items.size(); i++) out.set(i, items.get(i).copy()); }
    public Iterable<ItemStack> nonEmptyItems() { List<ItemStack> l = new ArrayList<>(); for (ItemStack s : items) if (!s.isEmpty()) l.add(s); return l; }
    public List<ItemStack> items() { return items; }

    public static ItemContainerContents get(ItemStack s) {
        if (!s.hasTagCompound() || !s.getTagCompound().hasKey(KEY, 9)) return EMPTY;
        NBTTagList l = s.getTagCompound().getTagList(KEY, 10);
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound t = l.getCompoundTagAt(i);
            int slot = t.getInteger("Slot");
            while (out.size() <= slot) out.add(ItemStack.EMPTY);
            out.set(slot, new ItemStack(t));
        }
        return new ItemContainerContents(out);
    }
    public static void set(ItemStack s, ItemContainerContents c) {
        NBTTagList l = new NBTTagList();
        for (int i = 0; i < c.items.size(); i++) {
            if (c.items.get(i).isEmpty()) continue;
            NBTTagCompound t = c.items.get(i).writeToNBT(new NBTTagCompound());
            t.setInteger("Slot", i);
            l.appendTag(t);
        }
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        if (l.isEmpty()) s.getTagCompound().removeTag(KEY); else s.getTagCompound().setTag(KEY, l);
    }
}
