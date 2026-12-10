package com.sqc.nuclearsq.oil;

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

public final class OilRegistry {
    private OilRegistry() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NuclearSQ.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NuclearSQ.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, NuclearSQ.MODID);

    public static final DeferredBlock<OilWellBlock> WELL = BLOCKS.register("oil_well_sqc", () -> new OilWellBlock(BlockProps.of()
            .mapColor(MapColor.DIRT).strength(0.6f, 3_600_000.0f).sound(SoundType.GROUND).pushReaction(EnumPushReaction.BLOCK).noLootTable()));
    public static final DeferredItem<ItemBlock> WELL_ITEM = ITEMS.registerSimpleBlockItem("oil_well_sqc", WELL);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OilWellBlockEntity>> WELL_BE = BLOCK_ENTITIES.register("oil_well",
            () -> BlockEntityType.Builder.of(OilWellBlockEntity::new, WELL.get()).build(null));
    public static final OilWellFeature WELL_FEATURE = new OilWellFeature();

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        net.minecraftforge.fml.common.registry.GameRegistry.registerWorldGenerator(WELL_FEATURE, 10);
    }
}
