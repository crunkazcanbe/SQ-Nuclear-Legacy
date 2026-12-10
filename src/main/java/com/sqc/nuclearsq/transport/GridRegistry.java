package com.sqc.nuclearsq.transport;

import java.util.List;

import com.sqc.nuclearsq.NuclearSQ;

import com.sqc.nuclearsq.compat.reg.Registries;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.Item;

import net.minecraft.block.SoundType;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import com.sqc.nuclearsq.compat.reg.BlockProps;
import net.minecraft.block.material.MapColor;
import com.sqc.nuclearsq.compat.reg.IEventBus;
import com.sqc.nuclearsq.compat.reg.DeferredBlock;
import com.sqc.nuclearsq.compat.reg.DeferredHolder;
import com.sqc.nuclearsq.compat.reg.DeferredItem;
import com.sqc.nuclearsq.compat.reg.DeferredRegister;

public final class GridRegistry {
    private GridRegistry() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NuclearSQ.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NuclearSQ.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, NuclearSQ.MODID);

    public static final DeferredBlock<PowerMastBlock> MAST = BLOCKS.register("power_mast_sqc", () -> new PowerMastBlock(
            BlockProps.of().mapColor(null).strength(5.0f, 10.0f).sound(SoundType.METAL)
                    .noOcclusion()));

    public static final DeferredBlock<LargePowerMastBlock> MAST_LARGE = BLOCKS.register("power_mast_large_sqc", () -> new LargePowerMastBlock(
            BlockProps.of().mapColor(null).strength(5.0f, 10.0f).sound(SoundType.METAL)
                    .noOcclusion()));

    public static final DeferredItem<ItemBlock> MAST_ITEM = ITEMS.registerSimpleBlockItem(MAST);
    public static final DeferredItem<ItemBlock> MAST_LARGE_ITEM = ITEMS.registerSimpleBlockItem(MAST_LARGE);
    public static final DeferredItem<OverheadWireItem> WIRE = ITEMS.register("overhead_wire_sqc", () -> new OverheadWireItem(new com.sqc.nuclearsq.compat.reg.ItemProps()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GridNodeBlockEntity>> NODE_BE =
            BLOCK_ENTITIES.register("grid_node", () -> BlockEntityType.Builder.of(GridNodeBlockEntity::new, MAST.get(), MAST_LARGE.get()).build(null));

    public static List<net.minecraft.item.Item> tabItems() {
        return List.of(MAST_ITEM.get(), MAST_LARGE_ITEM.get(), WIRE.get());
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
    }
}
