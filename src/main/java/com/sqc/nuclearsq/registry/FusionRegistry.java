package com.sqc.nuclearsq.registry;

import com.sqc.nuclearsq.NuclearSQ;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemBlock;
import net.minecraft.item.Item;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.DropExperienceBlock;
import com.sqc.nuclearsq.compat.block.IntProvider;
import net.minecraft.block.SoundType;
import com.sqc.nuclearsq.compat.reg.BlockProps;
import net.minecraft.block.material.MapColor;
import com.sqc.nuclearsq.compat.reg.IEventBus;
import com.sqc.nuclearsq.compat.reg.DeferredBlock;
import com.sqc.nuclearsq.compat.reg.DeferredItem;
import com.sqc.nuclearsq.compat.reg.DeferredRegister;

public final class FusionRegistry {
    private FusionRegistry() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NuclearSQ.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NuclearSQ.MODID);

    public static final Map<String, DeferredBlock<Block>> ORE_BLOCKS = new LinkedHashMap<>();
    public static final Map<String, DeferredItem<ItemBlock>> ORE_ITEMS = new LinkedHashMap<>();
    public static final DeferredItem<Item> RAW_LITHIUM = ITEMS.registerSimpleItem("raw_lithium_sqc");
    public static final DeferredItem<Item> LITHIUM_INGOT = ITEMS.registerSimpleItem("lithium_ingot_sqc");

    static {
        for (boolean deep : new boolean[] {false, true}) {
            String id = (deep ? "deepslate_" : "") + "lithium_ore_sqc";
            BlockProps p = BlockProps.of()
                    .mapColor(deep ? MapColor.STONE : MapColor.STONE)
                    .strength(deep ? 4.5f : 3.0f, 3.0f)
                    .sound(deep ? SoundType.STONE : SoundType.STONE)
                    .requiresCorrectToolForDrops();
            DeferredBlock<Block> b = BLOCKS.register(id, () -> new DropExperienceBlock(IntProvider.constant(0), p));
            ORE_BLOCKS.put(id, b);
            ORE_ITEMS.put(id, ITEMS.registerSimpleBlockItem(id, b));
        }
    }

    public static List<Object> tabItems() {
        List<Object> out = new ArrayList<>();
        ORE_ITEMS.values().forEach(d -> out.add(d.get()));
        out.add(RAW_LITHIUM.get());
        out.add(LITHIUM_INGOT.get());
        return out;
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
    }
}
