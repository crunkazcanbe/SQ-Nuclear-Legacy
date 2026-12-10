package com.sqc.nuclearsq.compat.recipe;

import net.minecraft.item.ItemStack;

public record SingleRecipeInput(ItemStack item) implements RecipeInput {
    public ItemStack getItem(int i) { return item; }
    public int size() { return 1; }
}
