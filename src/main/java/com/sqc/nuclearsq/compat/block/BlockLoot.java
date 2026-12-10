package com.sqc.nuclearsq.compat.block;

import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The original's data/nuclearsq/loot_table/blocks cases that are more than "drop self" (copy_components is
 * SqBlockEntity.saveToItem in SqBlock.getDrops; silk touch -> self is vanilla 1.12 harvestBlock; explosion_decay is
 * 1.12's explosion drop chance):
 * - ores: raw item / gem, fortune "ore_drops"; nether sulfur: 2-4 dust, fortune +0..level
 * - multi-part blocks drop only from their main part (block_state_property condition)
 */
public final class BlockLoot {
    private BlockLoot() {}

    private record OreDrop(String item, int min, int max, boolean uniformBonus) {}

    private static final Map<String, OreDrop> ORES = Map.ofEntries(
            ore("uranium_ore_sqc", "raw_uranium_sqc"), ore("lead_ore_sqc", "raw_lead_sqc"), ore("tin_ore_sqc", "raw_tin_sqc"),
            ore("osmium_ore_sqc", "raw_osmium_sqc"), ore("lithium_ore_sqc", "raw_lithium_sqc"),
            ore("fluorite_ore_sqc", "fluorite_gem_sqc"), ore("zircon_ore_sqc", "zircon_sqc"), ore("borax_ore_sqc", "borax_sqc"),
            ore("deepslate_uranium_ore_sqc", "raw_uranium_sqc"), ore("deepslate_lead_ore_sqc", "raw_lead_sqc"),
            ore("deepslate_tin_ore_sqc", "raw_tin_sqc"), ore("deepslate_osmium_ore_sqc", "raw_osmium_sqc"),
            ore("deepslate_lithium_ore_sqc", "raw_lithium_sqc"), ore("deepslate_fluorite_ore_sqc", "fluorite_gem_sqc"),
            ore("deepslate_zircon_ore_sqc", "zircon_sqc"), ore("deepslate_borax_ore_sqc", "borax_sqc"),
            Map.entry("nether_sulfur_ore_sqc", new OreDrop("sulfur_dust_sqc", 2, 4, true)));
    private static Map.Entry<String, OreDrop> ore(String block, String drop) { return Map.entry(block, new OreDrop(drop, 1, 1, false)); }

    /** block -> {state property, value} the drop needs */
    private static final Map<String, String[]> MAIN_PART = Map.of(
            "nuclear_bomb_large_sqc", new String[] {"part", "0"}, "nuclear_bomb_tsar_sqc", new String[] {"part", "0"},
            "power_mast_sqc", new String[] {"part", "0"}, "power_mast_large_sqc", new String[] {"part", "0"},
            "castor_large_sqc", new String[] {"part", "0"},
            "rtg_sqc", new String[] {"half", "lower"}, "energy_saver_module_sqc", new String[] {"half", "lower"},
            "storage_crate_sqc", new String[] {"second", "false"});

    /** null = the block's own drops apply */
    public static List<ItemStack> override(Block block, IBlockState actual, int fortune, Random rand) {
        ResourceLocation rl = block.getRegistryName();
        if (rl == null || !"nuclearsq".equals(rl.getNamespace())) return null;
        String[] need = MAIN_PART.get(rl.getPath());
        if (need != null) {
            for (IProperty<?> p : actual.getPropertyKeys())
                if (p.getName().equals(need[0]) && !need[1].equals(valueName(actual, p))) return List.of();
            return null;
        }
        OreDrop d = ORES.get(rl.getPath());
        if (d == null) return null;
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("nuclearsq", d.item));
        if (item == null) return null;
        int count = d.min + (d.max > d.min ? rand.nextInt(d.max - d.min + 1) : 0);
        if (fortune > 0) {
            if (d.uniformBonus) count += rand.nextInt(fortune + 1);              // minecraft:uniform_bonus_count, multiplier 1
            else count *= Math.max(0, rand.nextInt(fortune + 2) - 1) + 1;        // minecraft:ore_drops
        }
        return List.of(new ItemStack(item, count));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static String valueName(IBlockState s, IProperty p) { return p.getName(s.getValue(p)); }

}
