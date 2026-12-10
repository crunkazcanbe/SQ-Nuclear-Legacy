package com.sqc.nuclearsq.storage;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.assembler.AssemblyRecipe;
import com.sqc.nuclearsq.assembler.SmallPartsRecipe;
import com.sqc.nuclearsq.registry.SmallPartsRegistry;

import net.minecraft.item.ItemStack;
import com.sqc.nuclearsq.compat.recipe.RecipeHolder;
import com.sqc.nuclearsq.compat.recipe.RecipeType;
import net.minecraft.world.World;

public final class PatternRecipes {
    private PatternRecipes() {}

    public static final int NONE = 0, CRAFTING = 1, SMALL_PARTS = 2, ASSEMBLER = 3;

    public record Match(Pattern pattern, int kind) {}

    @Nullable
    public static Match match(World world, List<ItemStack> grid) {
        List<ItemStack> stacks = new ArrayList<>();
        boolean piles = false;
        for (ItemStack s : grid) {
            if (s.isEmpty()) continue;
            stacks.add(s);
            piles |= s.getCount() > 1;
        }
        if (stacks.isEmpty()) return null;
        Match m = piles ? null : crafting(world, grid);
        if (m == null) m = smallParts(world, stacks);
        if (m == null) m = assembler(world, stacks);
        if (m == null && piles) m = crafting(world, grid);
        return m;
    }

    @Nullable
    private static Match crafting(World world, List<ItemStack> grid) {
        List<ItemStack> ones = new ArrayList<>(9);
        for (int i = 0; i < 9; i++) ones.add(i < grid.size() && !grid.get(i).isEmpty() ? com.sqc.nuclearsq.compat.Vecs.copyWithCount(grid.get(i), 1) : ItemStack.EMPTY);
        net.minecraft.inventory.InventoryCrafting in = com.sqc.nuclearsq.compat.M12.craftingGrid(3, 3, ones);
        net.minecraft.item.crafting.IRecipe r = net.minecraft.item.crafting.CraftingManager.findMatchingRecipe(in, world);
        if (r == null) return null;
        ItemStack out = r.getCraftingResult(in);
        if (out.isEmpty()) return null;
        List<ItemStack> rest = new ArrayList<>();
        for (ItemStack s : r.getRemainingItems(in)) if (!s.isEmpty()) rest.add(s);
        return new Match(new Pattern(Pattern.merge(ones), new Pattern.Part(out, out.getCount()), Pattern.merge(rest)), CRAFTING);
    }

    @Nullable
    private static Match smallParts(World world, List<ItemStack> stacks) {
        SmallPartsRecipe.Input in = new SmallPartsRecipe.Input(stacks);
        for (RecipeHolder<SmallPartsRecipe> h : com.sqc.nuclearsq.compat.recipe.RecipeManager.get().getAllRecipesFor(SmallPartsRegistry.TYPE.get())) {
            SmallPartsRecipe r = h.value();
            if (!r.matches(in, world)) continue;
            List<ItemStack> used = take(stacks, r.ingredients().stream().map(n -> new Need(n.ingredient()::test, n.count())).toList());
            return new Match(new Pattern(Pattern.merge(used), new Pattern.Part(r.result(), r.result().getCount()), List.of()), SMALL_PARTS);
        }
        return null;
    }

    @Nullable
    private static Match assembler(World world, List<ItemStack> stacks) {
        AssemblyRecipe r = AssemblyRecipe.find(com.sqc.nuclearsq.compat.recipe.RecipeManager.get(), stacks);
        if (r == null) return null;
        int[][] plan = r.plan(stacks);
        if (plan == null) return null;
        List<ItemStack> used = new ArrayList<>();
        for (int[] row : plan) {
            for (int j = 0; j < row.length; j++) if (row[j] > 0) used.add(com.sqc.nuclearsq.compat.Vecs.copyWithCount(stacks.get(j), row[j]));
        }
        ItemStack out = r.result();
        return new Match(new Pattern(Pattern.merge(used), new Pattern.Part(out, out.getCount()), List.of()), ASSEMBLER);
    }

    private record Need(java.util.function.Predicate<ItemStack> test, int count) {}

    private static List<ItemStack> take(List<ItemStack> stacks, List<Need> needs) {
        int[] left = new int[stacks.size()];
        for (int i = 0; i < left.length; i++) left[i] = stacks.get(i).getCount();
        List<ItemStack> out = new ArrayList<>();
        for (Need n : needs) {
            int want = n.count;
            for (int i = 0; i < stacks.size() && want > 0; i++) {
                if (left[i] <= 0 || !n.test.test(stacks.get(i))) continue;
                int k = Math.min(want, left[i]);
                left[i] -= k;
                want -= k;
                out.add(com.sqc.nuclearsq.compat.Vecs.copyWithCount(stacks.get(i), k));
            }
        }
        return out;
    }
}
