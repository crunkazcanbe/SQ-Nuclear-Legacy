package com.sqc.nuclearsq.assembler;
import com.sqc.nuclearsq.compat.reg.BuiltInRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import com.sqc.nuclearsq.compat.dfu.MapCodec;
import com.sqc.nuclearsq.compat.dfu.RecordCodecBuilder;
import com.sqc.nuclearsq.registry.AssemblyRegistry;

import com.sqc.nuclearsq.compat.reg.Registries;
import net.minecraft.util.ResourceLocation;
import com.sqc.nuclearsq.compat.tags.TagKey;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import com.sqc.nuclearsq.compat.recipe.ICustomIngredient;
import com.sqc.nuclearsq.compat.recipe.IngredientType;

public final class OptionalIngredient implements ICustomIngredient {
    public static final MapCodec<OptionalIngredient> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            com.sqc.nuclearsq.compat.dfu.McCodecs.RESOURCE_LOCATION.listOf().optionalFieldOf("items", List.of()).forGetter(OptionalIngredient::items),
            TagKey.<Item>codec(Registries.ITEM).listOf().optionalFieldOf("tags", List.of()).forGetter(OptionalIngredient::tags),
            com.sqc.nuclearsq.compat.dfu.McCodecs.RESOURCE_LOCATION.listOf().optionalFieldOf("fallback", List.of()).forGetter(OptionalIngredient::fallback)
    ).apply(i, OptionalIngredient::new));

    public static final IngredientType<OptionalIngredient> TYPE = new IngredientType<>(CODEC);

    private final List<ResourceLocation> items;
    private final List<TagKey<Item>> tags;
    private final List<ResourceLocation> fallback;
    private volatile List<com.sqc.nuclearsq.compat.recipe.Ingredient> resolved;

    public OptionalIngredient(List<ResourceLocation> items, List<TagKey<Item>> tags, List<ResourceLocation> fallback) {
        this.items = List.copyOf(items);
        this.tags = List.copyOf(tags);
        this.fallback = List.copyOf(fallback);
    }

    public List<ResourceLocation> items() { return items; }
    public List<TagKey<Item>> tags() { return tags; }
    public List<ResourceLocation> fallback() { return fallback; }

    private List<com.sqc.nuclearsq.compat.recipe.Ingredient> resolved() {
        List<com.sqc.nuclearsq.compat.recipe.Ingredient> r = resolved;
        if (r == null) {
            r = existing(items);
            if (r.isEmpty()) r = existing(fallback);
            resolved = r;
        }
        return r;
    }

    /** ids that exist on 1.12, 1.21-only vanilla ids mapped like any recipe ingredient (andesite = stone:5 ...) */
    private static List<com.sqc.nuclearsq.compat.recipe.Ingredient> existing(List<ResourceLocation> ids) {
        List<com.sqc.nuclearsq.compat.recipe.Ingredient> out = new ArrayList<>();
        for (ResourceLocation id : ids) {
            try { out.add(com.sqc.nuclearsq.compat.recipe.Ingredient.CODEC.read(new com.google.gson.JsonPrimitive(id.toString()))); }
            catch (IllegalStateException absent) { /* mod not installed */ }
        }
        return List.copyOf(out);
    }

    @Override
    public boolean test(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        for (com.sqc.nuclearsq.compat.recipe.Ingredient it : resolved()) if (it.test(stack)) return true;
        for (TagKey<Item> tag : tags) if (tag.contains(stack)) return true;
        return false;
    }

    @Override
    public Stream<ItemStack> getItems() {
        Stream<ItemStack> direct = resolved().stream().flatMap(i -> java.util.Arrays.stream(i.getItems()));
        Stream<ItemStack> tagged = tags.stream().flatMap(t -> t.stacks().stream());
        return Stream.concat(direct, tagged);
    }

    @Override
    public boolean isSimple() {
        return true;
    }

    @Override
    public IngredientType<?> getType() {
        return (IngredientType<?>) (Object) AssemblyRegistry.OPTIONAL_INGREDIENT.get();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof OptionalIngredient other && items.equals(other.items) && tags.equals(other.tags) && fallback.equals(other.fallback);
    }

    @Override
    public int hashCode() {
        return Objects.hash(items, tags, fallback);
    }
}
