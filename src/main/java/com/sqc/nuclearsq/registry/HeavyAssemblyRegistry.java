package com.sqc.nuclearsq.registry;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.assembler.HeavyAssemblyRecipe;
import com.sqc.nuclearsq.machine.big.BigCrafterMenu;

import com.sqc.nuclearsq.compat.reg.Registries;
import net.minecraft.util.ResourceLocation;
import com.sqc.nuclearsq.compat.menu.MenuType;
import com.sqc.nuclearsq.compat.recipe.RecipeSerializer;
import com.sqc.nuclearsq.compat.recipe.RecipeType;
import com.sqc.nuclearsq.compat.reg.IEventBus;
import com.sqc.nuclearsq.compat.menu.IMenuTypeExtension;
import com.sqc.nuclearsq.compat.reg.DeferredHolder;
import com.sqc.nuclearsq.compat.reg.DeferredRegister;

public final class HeavyAssemblyRegistry {
    private HeavyAssemblyRegistry() {}

    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, NuclearSQ.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, NuclearSQ.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, NuclearSQ.MODID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<HeavyAssemblyRecipe>> TYPE =
            RECIPE_TYPES.register("heavy_assembly",
                    () -> com.sqc.nuclearsq.compat.recipe.RecipeType.simple(new ResourceLocation(NuclearSQ.MODID, "heavy_assembly")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<HeavyAssemblyRecipe>> SERIALIZER =
            RECIPE_SERIALIZERS.register("heavy_assembly", HeavyAssemblyRecipe.Serializer::new);

    public static final DeferredHolder<MenuType<?>, MenuType<BigCrafterMenu>> CRAFTER_MENU =
            MENUS.register("big_crafter", () -> IMenuTypeExtension.create(BigCrafterMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.sqc.nuclearsq.transport.PipeFilterMenu>> PIPE_FILTER_MENU =
            MENUS.register("pipe_filter", () -> IMenuTypeExtension.create(com.sqc.nuclearsq.transport.PipeFilterMenu::new));

    public static void register(IEventBus modBus) {
        RECIPE_TYPES.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        MENUS.register(modBus);
    }
}
