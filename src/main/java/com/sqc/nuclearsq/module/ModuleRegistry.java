package com.sqc.nuclearsq.module;

import java.util.EnumMap;
import java.util.Map;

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

public final class ModuleRegistry {
    private ModuleRegistry() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NuclearSQ.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NuclearSQ.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, NuclearSQ.MODID);

    public static final Map<ModuleKind, DeferredBlock<ModuleBlock>> BLOCK = new EnumMap<>(ModuleKind.class);
    public static final Map<ModuleKind, DeferredItem<ItemBlock>> ITEM = new EnumMap<>(ModuleKind.class);

    static {
        for (ModuleKind k : ModuleKind.values()) {
            DeferredBlock<ModuleBlock> b = BLOCKS.register(k.id, () -> ModuleBlock.create(k, BlockProps.of()
                    .mapColor(null).strength(2.5f, 6.0f).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));
            BLOCK.put(k, b);
            ITEM.put(k, ITEMS.register(k.id, () -> new com.sqc.nuclearsq.compat.item.SqBlockItem(b.get(), new com.sqc.nuclearsq.compat.reg.ItemProps())));
        }
    }

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ModuleBlockEntity>> MODULE_BE =
            BLOCK_ENTITIES.register("machine_module", () -> BlockEntityType.Builder.of(ModuleBlockEntity::new,
                    BLOCK.values().stream().map(DeferredBlock::get).toArray(ModuleBlock[]::new)).build(null));

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
    }
}
