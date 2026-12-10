package com.sqc.nuclearsq.compat.recipe;

import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** 1.21 Recipe<I> */
public interface Recipe<I extends RecipeInput> {
    default boolean matches(I input, World level) { return false; }
    default ItemStack assemble(I input, HolderLookup.Provider registries) { return getResultItem(registries); }
    default boolean canCraftInDimensions(int w, int h) { return true; }
    default ItemStack getResultItem(HolderLookup.Provider registries) { return ItemStack.EMPTY; }
    RecipeSerializer<?> getSerializer();
    RecipeType<?> getType();
    default boolean isSpecial() { return false; }
    default String getGroup() { return ""; }
    default java.util.List<Ingredient> getIngredients() { return java.util.Collections.emptyList(); }
}
