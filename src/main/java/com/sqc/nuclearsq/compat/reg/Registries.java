package com.sqc.nuclearsq.compat.reg;

/** registry keys: only BLOCK / ITEM / SOUND_EVENT / MOB_EFFECT / ENTITY_TYPE go into Forge 1.12 registries, the rest are plain lazy holders */
public final class Registries {
    private Registries() {}
    public record Key<T>(String name, boolean forge) {}
    public static final Key<Object> BLOCK = new Key<>("block", true), ITEM = new Key<>("item", true), SOUND_EVENT = new Key<>("sound_event", true),
            MOB_EFFECT = new Key<>("mob_effect", true), ENTITY_TYPE = new Key<>("entity_type", true),
            BLOCK_ENTITY_TYPE = new Key<>("block_entity_type", false), MENU = new Key<>("menu", false), RECIPE_TYPE = new Key<>("recipe_type", false),
            RECIPE_SERIALIZER = new Key<>("recipe_serializer", false), CREATIVE_MODE_TAB = new Key<>("creative_mode_tab", false),
            PARTICLE_TYPE = new Key<>("particle_type", false), DATA_COMPONENT_TYPE = new Key<>("data_component_type", false),
            FLUID_TYPE = new Key<>("fluid_type", false), FLUID = new Key<>("fluid", false), DAMAGE_TYPE = new Key<>("damage_type", false),
            ARMOR_MATERIAL = new Key<>("armor_material", false), COMMAND_ARGUMENT_TYPE = new Key<>("command_argument_type", false),
            ATTACHMENT_TYPES = new Key<>("attachment_types", false), STRUCTURE_TYPE = new Key<>("structure_type", false),
            FEATURE = new Key<>("feature", false), INGREDIENT_TYPES = new Key<>("ingredient_types", false);
}
