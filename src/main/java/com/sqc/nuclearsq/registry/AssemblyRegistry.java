package com.sqc.nuclearsq.registry;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.assembler.AssemblyRecipe;
import com.sqc.nuclearsq.assembler.OptionalIngredient;
import com.sqc.nuclearsq.explosion.ReactorDetonatorBlock;

import com.sqc.nuclearsq.compat.reg.Registries;
import net.minecraft.util.ResourceLocation;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.Item;
import com.sqc.nuclearsq.compat.recipe.RecipeSerializer;
import com.sqc.nuclearsq.compat.recipe.RecipeType;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.reg.BlockProps;
import net.minecraft.block.material.MapColor;
import com.sqc.nuclearsq.compat.reg.IEventBus;
import com.sqc.nuclearsq.compat.reg.DeferredBlock;
import com.sqc.nuclearsq.compat.reg.DeferredHolder;
import com.sqc.nuclearsq.compat.reg.DeferredItem;
import com.sqc.nuclearsq.compat.reg.DeferredRegister;
import com.sqc.nuclearsq.compat.reg.NeoForgeRegistries;

public final class AssemblyRegistry {
    private AssemblyRegistry() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NuclearSQ.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NuclearSQ.MODID);
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, NuclearSQ.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, NuclearSQ.MODID);
    public static final DeferredRegister<Object> INGREDIENT_TYPES =
            DeferredRegister.create(Registries.INGREDIENT_TYPES, NuclearSQ.MODID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<AssemblyRecipe>> TYPE =
            RECIPE_TYPES.register("assembly", () -> com.sqc.nuclearsq.compat.recipe.RecipeType.simple(new ResourceLocation(NuclearSQ.MODID, "assembly")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AssemblyRecipe>> SERIALIZER =
            RECIPE_SERIALIZERS.register("assembly", AssemblyRecipe.Serializer::new);
    public static final DeferredHolder<Object, Object> OPTIONAL_INGREDIENT =
            INGREDIENT_TYPES.register("optional", () -> OptionalIngredient.TYPE);
    public static final DeferredHolder<Object, Object> FUEL_CHARGE_INGREDIENT =
            INGREDIENT_TYPES.register("fuel_charge", () -> com.sqc.nuclearsq.assembler.FuelChargeIngredient.TYPE);

    public static final DeferredItem<net.minecraft.item.Item> ASSEMBLER_ITEM =
            DeferredItem.createItem(new ResourceLocation(NuclearSQ.MODID, "reactor_assembler_kit_sqc"));

    public static final DeferredBlock<Block> DETONATOR = BLOCKS.register("reactor_detonator_sqc",
            () -> new ReactorDetonatorBlock(BlockProps.of().mapColor(null).strength(2.0f, 6.0f)));
    public static final DeferredItem<ItemBlock> DETONATOR_ITEM = ITEMS.registerSimpleBlockItem("reactor_detonator_sqc", DETONATOR);

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        RECIPE_TYPES.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        INGREDIENT_TYPES.register(modBus);
    }
}
