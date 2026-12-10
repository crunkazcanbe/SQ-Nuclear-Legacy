package com.sqc.nuclearsq.compat.tags;

import com.sqc.nuclearsq.compat.reg.Registries;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;

/** the vanilla block tags SQ Nuclear reads, as 1.12 predicates (by class/material) */
public final class BlockTags {
    private BlockTags() {}
    private static TagKey<Block> t(String id, java.util.function.Predicate<Block> p) { return TagKey.of(Registries.BLOCK, "minecraft:" + id, p); }

    public static final TagKey<Block> LEAVES = t("leaves", b -> b instanceof BlockLeaves || b.getDefaultState().getMaterial() == Material.LEAVES);
    public static final TagKey<Block> LOGS = t("logs", b -> b instanceof BlockLog);
    public static final TagKey<Block> DIRT = t("dirt", b -> b == Blocks.DIRT || b == Blocks.GRASS || b == Blocks.MYCELIUM || b == Blocks.FARMLAND || b == Blocks.GRASS_PATH);
    public static final TagKey<Block> SAND = t("sand", b -> b instanceof BlockSand);
    public static final TagKey<Block> WOOL = t("wool", b -> b == Blocks.WOOL);
    public static final TagKey<Block> WOOL_CARPETS = t("wool_carpets", b -> b instanceof BlockCarpet);
    public static final TagKey<Block> WALLS = t("walls", b -> b instanceof BlockWall);
    public static final TagKey<Block> TRAPDOORS = t("trapdoors", b -> b instanceof BlockTrapDoor);
    public static final TagKey<Block> DOORS = t("doors", b -> b instanceof BlockDoor);
    public static final TagKey<Block> STAIRS = t("stairs", b -> b instanceof BlockStairs);
    public static final TagKey<Block> SLABS = t("slabs", b -> b instanceof BlockSlab);
    public static final TagKey<Block> TERRACOTTA = t("terracotta", b -> b == Blocks.HARDENED_CLAY || b == Blocks.STAINED_HARDENED_CLAY || b instanceof BlockGlazedTerracotta);
    public static final TagKey<Block> STONE_BRICKS = t("stone_bricks", b -> b == Blocks.STONEBRICK);
    public static final TagKey<Block> BASE_STONE_OVERWORLD = t("base_stone_overworld", b -> b == Blocks.STONE);
    public static final TagKey<Block> MINEABLE_WITH_AXE = t("mineable/axe", b -> b.getDefaultState().getMaterial() == Material.WOOD || "axe".equals(b.getHarvestTool(b.getDefaultState())));
    public static final TagKey<Block> MINEABLE_WITH_PICKAXE = t("mineable/pickaxe", b -> "pickaxe".equals(b.getHarvestTool(b.getDefaultState())) || b.getDefaultState().getMaterial() == Material.ROCK || b.getDefaultState().getMaterial() == Material.IRON);
    public static final TagKey<Block> MINEABLE_WITH_SHOVEL = t("mineable/shovel", b -> "shovel".equals(b.getHarvestTool(b.getDefaultState())));
    public static final TagKey<Block> REPLACEABLE = t("replaceable", b -> b.getDefaultState().getMaterial().isReplaceable());
    public static final TagKey<Block> FLOWERS = t("flowers", b -> b instanceof BlockFlower);
    public static final TagKey<Block> CROPS = t("crops", b -> b instanceof BlockCrops);
    public static final TagKey<Block> SAPLINGS = t("saplings", b -> b instanceof BlockSapling);
    public static final TagKey<Block> ICE = t("ice", b -> b instanceof BlockIce || b instanceof BlockPackedIce);
    public static final TagKey<Block> SNOW = t("snow", b -> b == Blocks.SNOW || b == Blocks.SNOW_LAYER);
    public static final TagKey<Block> PLANKS = t("planks", b -> b == Blocks.PLANKS);
    public static final TagKey<Block> FENCES = t("fences", b -> b instanceof BlockFence);

    public static TagKey<Block> create(net.minecraft.util.ResourceLocation id) { return TagKey.create(Registries.BLOCK, id); }
}
