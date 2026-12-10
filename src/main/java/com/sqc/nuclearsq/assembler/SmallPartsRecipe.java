package com.sqc.nuclearsq.assembler;

import java.util.ArrayList;
import java.util.List;

import com.sqc.nuclearsq.compat.dfu.Codec;
import com.sqc.nuclearsq.compat.dfu.DataResult;
import com.sqc.nuclearsq.compat.dfu.MapCodec;
import com.sqc.nuclearsq.compat.dfu.RecordCodecBuilder;
import com.sqc.nuclearsq.NuclearConfig;
import com.sqc.nuclearsq.registry.SmallPartsRegistry;

import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.util.NonNullList;
import net.minecraft.network.PacketBuffer;
import com.sqc.nuclearsq.compat.dfu.ByteBufCodecs;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import net.minecraft.item.ItemStack;
import com.sqc.nuclearsq.compat.recipe.Ingredient;
import com.sqc.nuclearsq.compat.recipe.Recipe;
import com.sqc.nuclearsq.compat.recipe.RecipeInput;
import com.sqc.nuclearsq.compat.recipe.RecipeSerializer;
import com.sqc.nuclearsq.compat.recipe.RecipeType;
import net.minecraft.world.World;

public record SmallPartsRecipe(List<Need> ingredients, ItemStack result, int time, int energyPerTick, List<Integer> hardcoreCounts)
        implements Recipe<SmallPartsRecipe.Input> {

    public record Need(Ingredient ingredient, int count) {
        public static final Codec<Need> CODEC = RecordCodecBuilder.create(i -> i.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(Need::ingredient),
                Codec.intRange(1, 576).optionalFieldOf("count", 1).forGetter(Need::count)
        ).apply(i, Need::new));

        public static final StreamCodec<PacketBuffer, Need> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, Need::ingredient,
                ByteBufCodecs.VAR_INT, Need::count,
                Need::new);

        public boolean matches(ItemStack stack) {
            return !stack.isEmpty() && ingredient.test(stack);
        }
    }

    public record Input(List<ItemStack> items) implements RecipeInput {
        @Override
        public ItemStack getItem(int i) {
            return items.get(i);
        }

        @Override
        public int size() {
            return items.size();
        }
    }

    public static final MapCodec<SmallPartsRecipe> CODEC = RecordCodecBuilder.<SmallPartsRecipe>mapCodec(i -> i.group(
            Need.CODEC.listOf().validate(l -> l.isEmpty() || l.size() > 9
                    ? DataResult.error(() -> "ingredients: 1 bis 9 Zutaten") : DataResult.success(l))
                    .fieldOf("ingredients").forGetter((SmallPartsRecipe r) -> r.ingredients),
            com.sqc.nuclearsq.compat.dfu.McCodecs.ITEM_STACK.fieldOf("result").forGetter(SmallPartsRecipe::result),
            Codec.intRange(0, 72000).optionalFieldOf("time", 0).forGetter(SmallPartsRecipe::time),
            Codec.intRange(0, 100000).optionalFieldOf("energy_per_tick", 0).forGetter(SmallPartsRecipe::energyPerTick),
            Codec.intRange(1, 576).listOf().optionalFieldOf("hardcore_counts", List.of()).forGetter(SmallPartsRecipe::hardcoreCounts)
    ).apply(i, SmallPartsRecipe::new)).validate((SmallPartsRecipe r) -> r.hardcoreCounts.isEmpty() || r.hardcoreCounts.size() == r.ingredients.size()
            ? DataResult.success(r) : DataResult.error(() -> "hardcore_counts: so viele Zahlen wie Zutaten"));

    public static final StreamCodec<PacketBuffer, SmallPartsRecipe> STREAM_CODEC = StreamCodec.composite(
            Need.STREAM_CODEC.apply(ByteBufCodecs.list()), (SmallPartsRecipe r) -> r.ingredients,
            com.sqc.nuclearsq.compat.dfu.McCodecs.ITEM_STACK_STREAM, SmallPartsRecipe::result,
            ByteBufCodecs.VAR_INT, SmallPartsRecipe::time,
            ByteBufCodecs.VAR_INT, SmallPartsRecipe::energyPerTick,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), SmallPartsRecipe::hardcoreCounts,
            SmallPartsRecipe::new);

    public SmallPartsRecipe(List<Need> ingredients, ItemStack result, int time, int energyPerTick) {
        this(ingredients, result, time, energyPerTick, List.of());
    }

    @Override
    public List<Need> ingredients() {
        if (hardcoreCounts.isEmpty() || !NuclearConfig.hardcoreCosts()) return ingredients;
        List<Need> out = new ArrayList<>(ingredients.size());
        for (int i = 0; i < ingredients.size(); i++) out.add(new Need(ingredients.get(i).ingredient(), hardcoreCounts.get(i)));
        return out;
    }

    public int weight() {
        int sum = 0;
        for (Need n : ingredients()) sum += n.count();
        return sum;
    }

    public static final java.util.Comparator<SmallPartsRecipe> SPECIFIC_FIRST =
            java.util.Comparator.comparingInt((SmallPartsRecipe r) -> r.ingredients().size()).thenComparingInt(SmallPartsRecipe::weight).reversed();

    @javax.annotation.Nullable
    public int[][] plan(List<ItemStack> grid) {
        if (result.isEmpty()) return null;
        List<java.util.function.Predicate<ItemStack>> needs = new ArrayList<>();
        List<Need> l = ingredients();
        int[] counts = new int[l.size()];
        for (int i = 0; i < counts.length; i++) {
            Need n = l.get(i);
            needs.add(n::matches);
            counts[i] = n.count();
        }
        return FormlessMatch.plan(needs, counts, grid);
    }

    @javax.annotation.Nullable
    public static SmallPartsRecipe forItem(com.sqc.nuclearsq.compat.recipe.RecipeManager recipes, net.minecraft.item.Item item) {
        for (var h : recipes.getAllRecipesFor(SmallPartsRegistry.TYPE.get())) {
            if (h.value().result.getItem() == item) return h.value();
        }
        return null;
    }

    @Override
    public boolean matches(Input input, World world) {
        return plan(input.items()) != null;
    }

    @Override
    public ItemStack assemble(Input input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= ingredients().size();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> out = NonNullList.create();
        for (Need n : ingredients()) out.add(n.ingredient());
        return out;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SmallPartsRegistry.SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return SmallPartsRegistry.TYPE.get();
    }

    public static class Serializer implements RecipeSerializer<SmallPartsRecipe> {
        @Override
        public MapCodec<SmallPartsRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<PacketBuffer, SmallPartsRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
