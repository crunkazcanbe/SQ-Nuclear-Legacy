package com.sqc.nuclearsq.door;

import com.sqc.nuclearsq.NuclearSQ;

import com.sqc.nuclearsq.compat.reg.Registries;
import net.minecraft.item.ItemBlock;
import net.minecraft.block.SoundType;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import com.sqc.nuclearsq.compat.reg.BlockProps;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.EnumPushReaction;
import com.sqc.nuclearsq.compat.reg.IEventBus;
import com.sqc.nuclearsq.compat.reg.DeferredBlock;
import com.sqc.nuclearsq.compat.reg.DeferredHolder;
import com.sqc.nuclearsq.compat.reg.DeferredItem;
import com.sqc.nuclearsq.compat.reg.DeferredRegister;

public final class DoorRegistry {
    private DoorRegistry() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NuclearSQ.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NuclearSQ.MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, NuclearSQ.MODID);

    private static BlockProps steel(float hardness, float blast) {
        return BlockProps.of().mapColor(null).strength(hardness, blast).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    public static final DeferredBlock<DoorPanelBlock> HANGAR_PANEL = BLOCKS.register("hangar_door_panel_sqc",
            () -> new DoorPanelBlock(steel(3.0f, 12.0f).noOcclusion().pushReaction(EnumPushReaction.BLOCK), DoorPanelBlock.Kind.HANGAR, 10));
    public static final DeferredBlock<DoorPanelBlock> AIRLOCK_PANEL = BLOCKS.register("airlock_door_panel_sqc",
            () -> new DoorPanelBlock(steel(5.0f, 30.0f).noOcclusion().pushReaction(EnumPushReaction.BLOCK), DoorPanelBlock.Kind.AIRLOCK, 25));
    public static final DeferredBlock<DoorPanelBlock> SECTIONAL_PANEL = BLOCKS.register("sectional_door_panel_sqc",
            () -> new DoorPanelBlock(steel(3.0f, 12.0f).noOcclusion().pushReaction(EnumPushReaction.BLOCK), DoorPanelBlock.Kind.SECTIONAL, 12));
    public static final DeferredBlock<DoorPanelBlock> GRILLE_PANEL = BLOCKS.register("grille_door_panel_sqc",
            () -> new DoorPanelBlock(steel(3.0f, 12.0f).noOcclusion().pushReaction(EnumPushReaction.BLOCK), DoorPanelBlock.Kind.GRILLE, 10));
    public static final DeferredBlock<DoorPanelBlock> FOLDING_PANEL = BLOCKS.register("folding_door_panel_sqc",
            () -> new DoorPanelBlock(steel(3.0f, 12.0f).noOcclusion().pushReaction(EnumPushReaction.BLOCK), DoorPanelBlock.Kind.FOLDING, 12));
    public static final DeferredBlock<DoorPanelBlock> VAULT_PANEL = BLOCKS.register("vault_door_panel_sqc",
            () -> new DoorPanelBlock(steel(8.0f, 1200.0f).noOcclusion().pushReaction(EnumPushReaction.BLOCK), DoorPanelBlock.Kind.VAULT, 24));
    public static final DeferredBlock<DoorPanelBlock> LAB_PANEL = BLOCKS.register("lab_door_panel_sqc",
            () -> new DoorPanelBlock(steel(2.0f, 6.0f).sound(SoundType.GLASS).noOcclusion().pushReaction(EnumPushReaction.BLOCK), DoorPanelBlock.Kind.LAB, 25));
    public static final DeferredBlock<DoorPanelBlock> GLASS_PANEL = BLOCKS.register("glass_door_panel_sqc",
            () -> new DoorPanelBlock(steel(2.0f, 6.0f).sound(SoundType.GLASS).noOcclusion().pushReaction(EnumPushReaction.BLOCK), DoorPanelBlock.Kind.GLASS, 25));
    public static final DeferredBlock<DoorPanelBlock> SHIELD_PANEL = BLOCKS.register("shield_door_panel_sqc",
            () -> new DoorPanelBlock(steel(6.0f, 600.0f).noOcclusion().pushReaction(EnumPushReaction.BLOCK), DoorPanelBlock.Kind.SHIELD, 30));
    public static final DeferredBlock<DoorPanelBlock> COLD_PANEL = BLOCKS.register("cold_door_panel_sqc",
            () -> new DoorPanelBlock(steel(3.0f, 12.0f).noOcclusion().pushReaction(EnumPushReaction.BLOCK), DoorPanelBlock.Kind.COLD, 30));
    public static final DeferredBlock<DoorPanelBlock> CAGE_PANEL = BLOCKS.register("cage_door_panel_sqc",
            () -> new DoorPanelBlock(steel(3.0f, 12.0f).noOcclusion().pushReaction(EnumPushReaction.BLOCK), DoorPanelBlock.Kind.CAGE, 25));
    public static final DeferredBlock<DoorPanelBlock> SLIDE_PANEL = BLOCKS.register("slide_door_panel_sqc",
            () -> new DoorPanelBlock(steel(2.0f, 6.0f).sound(SoundType.GLASS).noOcclusion().pushReaction(EnumPushReaction.BLOCK), DoorPanelBlock.Kind.SLIDE, 20));
    public static final DeferredBlock<DoorPanelBlock> INDUSTRIAL_PANEL = BLOCKS.register("industrial_door_panel_sqc",
            () -> new DoorPanelBlock(steel(3.0f, 12.0f).noOcclusion().pushReaction(EnumPushReaction.BLOCK), DoorPanelBlock.Kind.INDUSTRIAL, 12));
    public static final DeferredBlock<DoorPanelBlock> PERFORATED_PANEL = BLOCKS.register("perforated_door_panel_sqc",
            () -> new DoorPanelBlock(steel(3.0f, 12.0f).noOcclusion().pushReaction(EnumPushReaction.BLOCK), DoorPanelBlock.Kind.PERFORATED, 10));
    public static final DeferredBlock<DoorPanelBlock> SPEED_PANEL = BLOCKS.register("speed_door_panel_sqc",
            () -> new DoorPanelBlock(steel(3.0f, 12.0f).noOcclusion().pushReaction(EnumPushReaction.BLOCK), DoorPanelBlock.Kind.SPEED, 4));
    public static final DeferredBlock<DoorPanelBlock> LIFT_PANEL = BLOCKS.register("lift_door_panel_sqc",
            () -> new DoorPanelBlock(steel(6.0f, 600.0f).noOcclusion().pushReaction(EnumPushReaction.BLOCK), DoorPanelBlock.Kind.LIFT, 20));
    public static final DeferredBlock<DoorControllerBlock> CONTROLLER = BLOCKS.register("door_control_sqc",
            () -> new DoorControllerBlock(steel(3.0f, 12.0f)));

    public static final DeferredBlock<AirlockBlock> AIRLOCK = BLOCKS.register("airlock_control_sqc", () -> new AirlockBlock(steel(3.0f, 12.0f)));
    public static final DeferredItem<ItemBlock> AIRLOCK_ITEM = ITEMS.registerSimpleBlockItem(AIRLOCK);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AirlockBlockEntity>> AIRLOCK_BE =
            BLOCK_ENTITIES.register("airlock_control", () -> BlockEntityType.Builder.of(AirlockBlockEntity::new, AIRLOCK.get()).build(null));

    public static final DeferredItem<ItemBlock> CONTROLLER_ITEM = ITEMS.registerSimpleBlockItem(CONTROLLER);
    public static final DeferredItem<ItemBlock> HANGAR_PANEL_ITEM = ITEMS.registerSimpleBlockItem(HANGAR_PANEL);
    public static final DeferredItem<ItemBlock> AIRLOCK_PANEL_ITEM = ITEMS.registerSimpleBlockItem(AIRLOCK_PANEL);
    public static final DeferredItem<ItemBlock> VAULT_PANEL_ITEM = ITEMS.registerSimpleBlockItem(VAULT_PANEL);
    public static final DeferredItem<ItemBlock> SECTIONAL_PANEL_ITEM = ITEMS.registerSimpleBlockItem(SECTIONAL_PANEL);
    public static final DeferredItem<ItemBlock> GRILLE_PANEL_ITEM = ITEMS.registerSimpleBlockItem(GRILLE_PANEL);
    public static final DeferredItem<ItemBlock> FOLDING_PANEL_ITEM = ITEMS.registerSimpleBlockItem(FOLDING_PANEL);
    public static final DeferredItem<ItemBlock> LAB_PANEL_ITEM = ITEMS.registerSimpleBlockItem(LAB_PANEL);
    public static final DeferredItem<ItemBlock> GLASS_PANEL_ITEM = ITEMS.registerSimpleBlockItem(GLASS_PANEL);
    public static final DeferredItem<ItemBlock> SHIELD_PANEL_ITEM = ITEMS.registerSimpleBlockItem(SHIELD_PANEL);
    public static final DeferredItem<ItemBlock> COLD_PANEL_ITEM = ITEMS.registerSimpleBlockItem(COLD_PANEL);
    public static final DeferredItem<ItemBlock> CAGE_PANEL_ITEM = ITEMS.registerSimpleBlockItem(CAGE_PANEL);
    public static final DeferredItem<ItemBlock> SLIDE_PANEL_ITEM = ITEMS.registerSimpleBlockItem(SLIDE_PANEL);
    public static final DeferredItem<ItemBlock> INDUSTRIAL_PANEL_ITEM = ITEMS.registerSimpleBlockItem(INDUSTRIAL_PANEL);
    public static final DeferredItem<ItemBlock> PERFORATED_PANEL_ITEM = ITEMS.registerSimpleBlockItem(PERFORATED_PANEL);
    public static final DeferredItem<ItemBlock> SPEED_PANEL_ITEM = ITEMS.registerSimpleBlockItem(SPEED_PANEL);
    public static final DeferredItem<ItemBlock> LIFT_PANEL_ITEM = ITEMS.registerSimpleBlockItem(LIFT_PANEL);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DoorBlockEntity>> CONTROLLER_BE =
            BLOCK_ENTITIES.register("door_control", () -> BlockEntityType.Builder.of(DoorBlockEntity::new, CONTROLLER.get(), HANGAR_PANEL.get(), AIRLOCK_PANEL.get(), VAULT_PANEL.get(),
                    SECTIONAL_PANEL.get(), GRILLE_PANEL.get(), FOLDING_PANEL.get(), LAB_PANEL.get(), GLASS_PANEL.get(), SHIELD_PANEL.get(), COLD_PANEL.get(),
                    CAGE_PANEL.get(), SLIDE_PANEL.get(), INDUSTRIAL_PANEL.get(), PERFORATED_PANEL.get(), SPEED_PANEL.get(), LIFT_PANEL.get()).build(null));

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(DoorPanelBlock.class);
    }
}
