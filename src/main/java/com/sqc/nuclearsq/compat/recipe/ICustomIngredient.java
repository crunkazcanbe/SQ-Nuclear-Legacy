package com.sqc.nuclearsq.compat.recipe;

import net.minecraft.item.ItemStack;

import java.util.stream.Stream;

/** NeoForge ICustomIngredient: a recipe ingredient with its own test (wrapped by Ingredient.of(custom)) */
public interface ICustomIngredient {
    boolean test(ItemStack stack);
    Stream<ItemStack> getItems();
    boolean isSimple();
    IngredientType<?> getType();
    default Ingredient toVanilla() { return Ingredient.of(this); }
}
