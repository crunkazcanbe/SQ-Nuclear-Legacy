package com.sqc.nuclearsq.compat.recipe;

import com.sqc.nuclearsq.compat.reg.Named;
import net.minecraft.util.ResourceLocation;

public final class RecipeType<T extends Recipe<?>> implements Named {
    private ResourceLocation id;
    public static <T extends Recipe<?>> RecipeType<T> simple(ResourceLocation id) { RecipeType<T> t = new RecipeType<>(); t.id = id; return t; }
    public RecipeType() {}
    /** vanilla types (1.12 vanilla recipes are not RecipeHolders; these only make type checks compile and compare) */
    public static final RecipeType<Recipe<?>> CRAFTING = simple(new ResourceLocation("minecraft", "crafting")), SMELTING = simple(new ResourceLocation("minecraft", "smelting")),
            BLASTING = simple(new ResourceLocation("minecraft", "blasting")), SMOKING = simple(new ResourceLocation("minecraft", "smoking")), STONECUTTING = simple(new ResourceLocation("minecraft", "stonecutting"));
    @Override public void setId(ResourceLocation id) { if (this.id == null) this.id = id; }
    public ResourceLocation id() { return id; }
    @Override public String toString() { return String.valueOf(id); }
}
