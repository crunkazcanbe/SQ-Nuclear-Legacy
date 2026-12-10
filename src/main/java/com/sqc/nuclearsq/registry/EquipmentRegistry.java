package com.sqc.nuclearsq.registry;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.assembler.EquipmentRecipe;

import com.sqc.nuclearsq.compat.reg.Registries;
import net.minecraft.util.ResourceLocation;
import com.sqc.nuclearsq.compat.recipe.RecipeSerializer;
import com.sqc.nuclearsq.compat.recipe.RecipeType;
import com.sqc.nuclearsq.compat.reg.IEventBus;
import com.sqc.nuclearsq.compat.reg.DeferredHolder;
import com.sqc.nuclearsq.compat.reg.DeferredRegister;

public final class EquipmentRegistry {
    private EquipmentRegistry() {}

    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, NuclearSQ.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, NuclearSQ.MODID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<EquipmentRecipe>> TYPE =
            RECIPE_TYPES.register("equipment_assembly",
                    () -> com.sqc.nuclearsq.compat.recipe.RecipeType.simple(new ResourceLocation(NuclearSQ.MODID, "equipment_assembly")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<EquipmentRecipe>> SERIALIZER =
            RECIPE_SERIALIZERS.register("equipment_assembly", EquipmentRecipe.Serializer::new);

    public static void register(IEventBus modBus) {
        RECIPE_TYPES.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
    }
}
