package com.sqc.nuclearsq.compat.tags;

import com.sqc.nuclearsq.compat.reg.Registries;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;

/** NeoForge common (c:) tags used by the original; ore dictionary names are checked too via TagKey */
public final class Tags {
    private Tags() {}
    public static final class Blocks {
        private static TagKey<Block> t(String id, java.util.function.Predicate<Block> p) { return TagKey.of(Registries.BLOCK, "c:" + id, p); }
        public static final TagKey<Block> GLASS_PANES = t("glass_panes", b -> b instanceof BlockPane && b.getDefaultState().getMaterial() == Material.GLASS);
        public static final TagKey<Block> GLASS_BLOCKS = t("glass_blocks", b -> b instanceof BlockGlass || b instanceof BlockStainedGlass);
        public static final TagKey<Block> CONCRETES = t("concretes", b -> b == net.minecraft.init.Blocks.CONCRETE);
        public static final TagKey<Block> COBBLESTONES = t("cobblestones", b -> b == net.minecraft.init.Blocks.COBBLESTONE || b == net.minecraft.init.Blocks.MOSSY_COBBLESTONE);
        public static final TagKey<Block> STONES = t("stones", b -> b == net.minecraft.init.Blocks.STONE);
        public static final TagKey<Block> ORES = t("ores", b -> b instanceof BlockOre || b instanceof BlockRedstoneOre);
    }
    public static final class Items {
        public static TagKey<Item> create(String path) { return TagKey.create(Registries.ITEM, new net.minecraft.util.ResourceLocation("c", path)); }
    }
}
