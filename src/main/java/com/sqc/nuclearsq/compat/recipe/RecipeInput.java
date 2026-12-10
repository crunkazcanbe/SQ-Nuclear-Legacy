package com.sqc.nuclearsq.compat.recipe;

import net.minecraft.item.ItemStack;

public interface RecipeInput {
    ItemStack getItem(int i);
    int size();
    default boolean isEmpty() { for (int i = 0; i < size(); i++) if (!getItem(i).isEmpty()) return false; return true; }
}
