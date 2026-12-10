package com.sqc.nuclearsq.assembler;
import com.sqc.nuclearsq.compat.reg.BuiltInRegistries;

import java.util.Objects;
import java.util.stream.Stream;

import com.sqc.nuclearsq.compat.dfu.Codec;
import com.sqc.nuclearsq.compat.dfu.MapCodec;
import com.sqc.nuclearsq.compat.dfu.RecordCodecBuilder;
import com.sqc.nuclearsq.reactor.FuelRodBlockEntity;
import com.sqc.nuclearsq.reactor.FuelRodBlockItem;
import com.sqc.nuclearsq.registry.AssemblyRegistry;
import com.sqc.nuclearsq.registry.ModDataComponents;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import com.sqc.nuclearsq.compat.recipe.ICustomIngredient;
import com.sqc.nuclearsq.compat.recipe.IngredientType;

public final class FuelChargeIngredient implements ICustomIngredient {
    public static final MapCodec<FuelChargeIngredient> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(FuelChargeIngredient::item),
            Codec.BOOL.fieldOf("full").forGetter(FuelChargeIngredient::full)
    ).apply(i, FuelChargeIngredient::new));

    public static final IngredientType<FuelChargeIngredient> TYPE = new IngredientType<>(CODEC);

    private final Item item;
    private final boolean full;

    public FuelChargeIngredient(Item item, boolean full) {
        this.item = item;
        this.full = full;
    }

    public Item item() { return item; }
    public boolean full() { return full; }

    @Override
    public boolean test(ItemStack stack) {
        if (stack == null || stack.isEmpty() || stack.getItem() != item) return false;
        return (FuelRodBlockItem.charge(stack) >= FuelRodBlockEntity.UNIT) == full;
    }

    @Override
    public Stream<ItemStack> getItems() {
        ItemStack stack = new ItemStack(item);
        if (!full) com.sqc.nuclearsq.compat.item.Components.set(stack, ModDataComponents.FUEL_CHARGE.get(), 0);
        return Stream.of(stack);
    }

    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    public IngredientType<?> getType() {
        return (IngredientType<?>) (Object) AssemblyRegistry.FUEL_CHARGE_INGREDIENT.get();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof FuelChargeIngredient other && item == other.item && full == other.full;
    }

    @Override
    public int hashCode() {
        return Objects.hash(item, full);
    }
}
