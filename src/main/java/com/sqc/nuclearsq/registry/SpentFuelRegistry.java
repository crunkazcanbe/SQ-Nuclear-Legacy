package com.sqc.nuclearsq.registry;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.spent.CastorCaskItem;
import com.sqc.nuclearsq.spent.LargeCastorBlock;
import com.sqc.nuclearsq.spent.LargeCastorBlockEntity;

import com.sqc.nuclearsq.compat.reg.Registries;
import net.minecraft.item.Item;
import net.minecraft.block.SoundType;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import com.sqc.nuclearsq.compat.reg.BlockProps;
import net.minecraft.block.material.MapColor;
import com.sqc.nuclearsq.compat.reg.IEventBus;
import com.sqc.nuclearsq.compat.cap.Capabilities;
import com.sqc.nuclearsq.compat.cap.RegisterCapabilitiesEvent;
import com.sqc.nuclearsq.compat.reg.DeferredBlock;
import com.sqc.nuclearsq.compat.reg.DeferredHolder;
import com.sqc.nuclearsq.compat.reg.DeferredItem;
import com.sqc.nuclearsq.compat.reg.DeferredRegister;

public final class SpentFuelRegistry {
    private SpentFuelRegistry() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NuclearSQ.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NuclearSQ.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, NuclearSQ.MODID);

    public static final DeferredItem<Item> SPENT_FUEL = ITEMS.registerSimpleItem("spent_fuel_sqc");

    public static final DeferredBlock<LargeCastorBlock> LARGE_CASTOR = BLOCKS.register("castor_large_sqc",
            () -> new LargeCastorBlock(BlockProps.of().mapColor(null).strength(5.0f, 1200.0f)
                    .sound(SoundType.METAL).noOcclusion().pushReaction(net.minecraft.block.material.EnumPushReaction.BLOCK)));
    public static final DeferredItem<CastorCaskItem> LARGE_CASTOR_ITEM =
            ITEMS.registerItem("castor_large_sqc", p -> new CastorCaskItem(LARGE_CASTOR.get(), p.stacksTo(1)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LargeCastorBlockEntity>> LARGE_CASTOR_BE =
            BLOCK_ENTITIES.register("castor_large", () -> BlockEntityType.Builder.of(LargeCastorBlockEntity::new, LARGE_CASTOR.get()).build(null));

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(SpentFuelRegistry::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlock(Capabilities.ItemHandler.BLOCK, (world, pos, state, be, side) -> {
            LargeCastorBlockEntity m = LargeCastorBlock.entity(world, pos, state);
            return m == null ? null : m.items();
        }, LARGE_CASTOR.get());
    }
}
