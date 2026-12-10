package com.sqc.nuclearsq.registry;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.reprocessing.ReprocessingRecipe;

import com.sqc.nuclearsq.compat.reg.Registries;
import net.minecraft.util.ResourceLocation;
import com.sqc.nuclearsq.compat.recipe.RecipeSerializer;
import com.sqc.nuclearsq.compat.recipe.RecipeType;
import com.sqc.nuclearsq.compat.reg.IEventBus;
import com.sqc.nuclearsq.compat.reg.DeferredHolder;
import com.sqc.nuclearsq.compat.reg.DeferredRegister;

public final class ReprocessingRegistry {
    private ReprocessingRegistry() {}

    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, NuclearSQ.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, NuclearSQ.MODID);

    public static final java.util.Map<ReprocessingRecipe.Kind, DeferredHolder<RecipeType<?>, RecipeType<ReprocessingRecipe>>> TYPES =
            new java.util.EnumMap<>(ReprocessingRecipe.Kind.class);
    public static final java.util.Map<ReprocessingRecipe.Kind, DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ReprocessingRecipe>>> SERIALIZERS =
            new java.util.EnumMap<>(ReprocessingRecipe.Kind.class);

    static {
        for (ReprocessingRecipe.Kind kind : ReprocessingRecipe.Kind.values()) {
            TYPES.put(kind, RECIPE_TYPES.register(kind.id,
                    () -> com.sqc.nuclearsq.compat.recipe.RecipeType.simple(new ResourceLocation(NuclearSQ.MODID, kind.id))));
            SERIALIZERS.put(kind, RECIPE_SERIALIZERS.register(kind.id, () -> new ReprocessingRecipe.Serializer(kind)));
        }
    }

    public static void register(IEventBus modBus) {
        RECIPE_TYPES.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
    }
}
