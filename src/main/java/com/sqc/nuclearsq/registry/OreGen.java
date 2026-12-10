package com.sqc.nuclearsq.registry;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sqc.nuclearsq.NuclearSQ;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.block.state.pattern.BlockMatcher;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.feature.WorldGenMinable;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.registry.GameRegistry;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The original's ore placed/configured features (data/nuclearsq/worldgen, 1.21 datapack format) on 1.12:
 * same count, vein size and height band, with 1.21 heights (-64..320) squeezed onto 1.12 (0..255) as y12 = (y + 64) / 2.
 * Stone targets -> stone (deepslate variant below y12 = 32, where 1.21 has deepslate); netherrack targets -> nether.
 */
public final class OreGen implements IWorldGenerator {
    private static final String[] ORES = {"borax", "fluorite", "lead", "lithium", "osmium", "sulfur", "tin", "uranium", "zircon"};
    private static final int DEEP_Y = 32;

    private static final class Vein {
        int count, size, min, max; boolean trapezoid, nether;
        IBlockState stone, deep;
        WorldGenMinable stoneGen, deepGen;
    }
    private final List<Vein> veins = new ArrayList<>();

    public static void register() {
        OreGen g = new OreGen();
        for (String ore : ORES) {
            try {
                g.load(ore);
            } catch (RuntimeException e) {
                NuclearSQ.LOG.error("ore {} worldgen not loaded", ore, e);
            }
        }
        GameRegistry.registerWorldGenerator(g, 10);
        NuclearSQ.LOG.info("SQ Nuclear ore generation: {} ore veins", g.veins.size());
    }

    private static JsonObject json(String path) {
        try (InputStream in = OreGen.class.getResourceAsStream("/data/nuclearsq/worldgen/" + path)) {
            return in == null ? null : new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            return null;
        }
    }

    private static int y12(int y121) { return Math.max(1, Math.min(250, (y121 + 64) / 2)); }

    private void load(String ore) {
        JsonObject placed = json("placed_feature/ore_" + ore + ".json");
        JsonObject conf = json("configured_feature/ore_" + ore + ".json");
        if (placed == null || conf == null) return;
        Vein v = new Vein();
        v.count = 1;
        for (JsonElement e : placed.getAsJsonArray("placement")) {
            JsonObject p = e.getAsJsonObject();
            String type = p.get("type").getAsString();
            if (type.equals("minecraft:count")) v.count = p.get("count").getAsInt();
            if (type.equals("minecraft:height_range")) {
                JsonObject h = p.getAsJsonObject("height");
                v.trapezoid = "minecraft:trapezoid".equals(h.get("type").getAsString());
                v.min = y12(h.getAsJsonObject("min_inclusive").get("absolute").getAsInt());
                v.max = y12(h.getAsJsonObject("max_inclusive").get("absolute").getAsInt());
            }
        }
        JsonObject c = conf.getAsJsonObject("config");
        v.size = c.get("size").getAsInt();
        JsonArray targets = c.getAsJsonArray("targets");
        for (JsonElement e : targets) {
            JsonObject t = e.getAsJsonObject();
            String tag = t.getAsJsonObject("target").has("tag") ? t.getAsJsonObject("target").get("tag").getAsString() : "";
            String blockTarget = t.getAsJsonObject("target").has("block") ? t.getAsJsonObject("target").get("block").getAsString() : "";
            Block b = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(t.getAsJsonObject("state").get("Name").getAsString()));
            if (b == null || b == Blocks.AIR) continue;
            if (tag.contains("deepslate")) v.deep = b.getDefaultState();
            else if (tag.contains("netherrack") || blockTarget.contains("netherrack") || tag.contains("nether")) { v.nether = true; v.stone = b.getDefaultState(); }
            else v.stone = b.getDefaultState();
        }
        if (v.stone == null) return;
        Block host = v.nether ? Blocks.NETHERRACK : Blocks.STONE;
        v.stoneGen = new WorldGenMinable(v.stone, v.size, BlockMatcher.forBlock(host));
        if (v.deep != null) v.deepGen = new WorldGenMinable(v.deep, v.size, BlockMatcher.forBlock(Blocks.STONE));
        veins.add(v);
    }

    @Override
    public void generate(Random rand, int cx, int cz, World world, IChunkGenerator gen, IChunkProvider provider) {
        int dim = world.provider.getDimension();
        for (Vein v : veins) {
            if (v.nether ? dim != -1 : dim != 0) continue;
            for (int i = 0; i < v.count; i++) {
                int x = cx * 16 + rand.nextInt(16), z = cz * 16 + rand.nextInt(16);   // WorldGenMinable adds the +8 itself (double +8 = cascading worldgen)
                int span = Math.max(1, v.max - v.min);
                int y = v.trapezoid ? v.min + (rand.nextInt(span + 1) + rand.nextInt(span + 1)) / 2 : v.min + rand.nextInt(span + 1);
                WorldGenMinable g = y < DEEP_Y && v.deepGen != null ? v.deepGen : v.stoneGen;
                g.generate(world, rand, new BlockPos(x, y, z));
            }
        }
    }
}
