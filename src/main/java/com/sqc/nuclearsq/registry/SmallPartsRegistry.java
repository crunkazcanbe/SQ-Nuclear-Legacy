package com.sqc.nuclearsq.registry;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.assembler.SmallPartsRecipe;

import com.sqc.nuclearsq.compat.reg.Registries;
import net.minecraft.util.ResourceLocation;
import com.sqc.nuclearsq.compat.recipe.RecipeSerializer;
import com.sqc.nuclearsq.compat.recipe.RecipeType;
import com.sqc.nuclearsq.compat.reg.IEventBus;
import com.sqc.nuclearsq.compat.reg.DeferredHolder;
import com.sqc.nuclearsq.compat.reg.DeferredRegister;

public final class SmallPartsRegistry {
    private SmallPartsRegistry() {}

    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, NuclearSQ.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, NuclearSQ.MODID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<SmallPartsRecipe>> TYPE =
            RECIPE_TYPES.register("small_parts_assembly",
                    () -> com.sqc.nuclearsq.compat.recipe.RecipeType.simple(new ResourceLocation(NuclearSQ.MODID, "small_parts_assembly")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SmallPartsRecipe>> SERIALIZER =
            RECIPE_SERIALIZERS.register("small_parts_assembly", SmallPartsRecipe.Serializer::new);

    public static void register(IEventBus modBus) {
        RECIPE_TYPES.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
    }
}
