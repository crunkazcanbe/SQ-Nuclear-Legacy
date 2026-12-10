package com.sqc.nuclearsq.compat.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.sqc.nuclearsq.NuclearSQ;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The original's vanilla-type recipes (data/nuclearsq/recipe, minecraft:crafting_shaped / crafting_shapeless / smelting)
 * registered on 1.12 straight from the same JSON, plus the ore dictionary names its c: item tags stood for.
 * minecraft:blasting is skipped: 1.12 has no blast furnace and every blasting file has a smelting twin.
 */
public final class VanillaRecipes {
    private VanillaRecipes() {}

    /** the original's data/c/tags/item leaf tags (c:ores/uranium -> oreUranium ...), our items only */
    private static final Map<String, List<String>> ORES = Map.ofEntries(
            Map.entry("dustCopper", List.of("copper_dust_sqc")), Map.entry("dustGold", List.of("gold_dust_sqc")),
            Map.entry("dustIron", List.of("iron_dust_sqc")), Map.entry("dustLead", List.of("lead_dust_sqc")),
            Map.entry("dustOsmium", List.of("osmium_dust_sqc")), Map.entry("dustSulfur", List.of("sulfur_dust_sqc")),
            Map.entry("dustTin", List.of("tin_dust_sqc")),
            Map.entry("gemBorax", List.of("borax_sqc")), Map.entry("gemFluorite", List.of("fluorite_gem_sqc")),
            Map.entry("gemZircon", List.of("zircon_sqc")),
            Map.entry("ingotLead", List.of("lead_ingot_sqc")), Map.entry("ingotLithium", List.of("lithium_ingot_sqc")),
            Map.entry("ingotOsmium", List.of("osmium_ingot_sqc")), Map.entry("ingotSteel", List.of("steel_ingot_sqc")),
            Map.entry("ingotTin", List.of("tin_ingot_sqc")),
            Map.entry("oreBorax", List.of("borax_ore_sqc", "deepslate_borax_ore_sqc")),
            Map.entry("oreFluorite", List.of("fluorite_ore_sqc", "deepslate_fluorite_ore_sqc")),
            Map.entry("oreLead", List.of("lead_ore_sqc", "deepslate_lead_ore_sqc")),
            Map.entry("oreLithium", List.of("lithium_ore_sqc", "deepslate_lithium_ore_sqc")),
            Map.entry("oreOsmium", List.of("osmium_ore_sqc", "deepslate_osmium_ore_sqc")),
            Map.entry("oreSulfur", List.of("nether_sulfur_ore_sqc")),
            Map.entry("oreTin", List.of("tin_ore_sqc", "deepslate_tin_ore_sqc")),
            Map.entry("oreUranium", List.of("uranium_ore_sqc", "deepslate_uranium_ore_sqc")),
            Map.entry("oreZircon", List.of("zircon_ore_sqc", "deepslate_zircon_ore_sqc")),
            Map.entry("plateIron", List.of("iron_plate_sqc")),
            Map.entry("rawLead", List.of("raw_lead_sqc")), Map.entry("rawLithium", List.of("raw_lithium_sqc")),
            Map.entry("rawOsmium", List.of("raw_osmium_sqc")), Map.entry("rawTin", List.of("raw_tin_sqc")),
            Map.entry("rawUranium", List.of("raw_uranium_sqc")));

    /** 1.21 item ids with no 1.12 item: "ore:" = any item under that ore name, otherwise a 1.12 item id ("mod:item:meta" for a meta item) */
    static final Map<String, String> VANILLA_1_21 = vanilla121();
    private static Map<String, String> vanilla121() {
        Map<String, String> m = new java.util.HashMap<>(Map.ofEntries(
            Map.entry("minecraft:copper_ingot", "ore:ingotCopper"),
            Map.entry("minecraft:raw_iron", "ore:rawIron"), Map.entry("minecraft:raw_gold", "ore:rawGold"),
            Map.entry("minecraft:raw_copper", "ore:rawCopper"),
            Map.entry("minecraft:netherite_ingot", "ore:ingotNetherite"), Map.entry("minecraft:netherite_scrap", "ore:scrapNetherite"),
            Map.entry("minecraft:amethyst_shard", "ore:gemAmethyst"),
            Map.entry("minecraft:blast_furnace", "minecraft:furnace"), Map.entry("minecraft:smoker", "minecraft:furnace"),
            Map.entry("minecraft:deepslate", "minecraft:stone"), Map.entry("minecraft:cobbled_deepslate", "minecraft:cobblestone"),
            Map.entry("minecraft:tuff", "minecraft:stone"), Map.entry("minecraft:calcite", "minecraft:stone"),
            Map.entry("minecraft:andesite", "minecraft:stone:5"), Map.entry("minecraft:granite", "minecraft:stone:1"),
            Map.entry("minecraft:diorite", "minecraft:stone:3"),
            Map.entry("minecraft:lapis_lazuli", "minecraft:dye:4"), Map.entry("minecraft:bone_meal", "minecraft:dye:15"),
            Map.entry("minecraft:ink_sac", "minecraft:dye:0"), Map.entry("minecraft:cocoa_beans", "minecraft:dye:3"),
            Map.entry("minecraft:charcoal", "minecraft:coal:1"),
            Map.entry("minecraft:chain", "minecraft:iron_bars"),
            Map.entry("minecraft:blue_ice", "minecraft:packed_ice"),
            Map.entry("minecraft:firework_rocket", "minecraft:fireworks"),
            Map.entry("minecraft:scaffolding", "minecraft:ladder"),
            Map.entry("minecraft:grindstone", "minecraft:stone_slab"),   // stand-in: a grindstone is a stone wheel
            Map.entry("minecraft:dried_kelp", "minecraft:vine")));       // stand-in: 1.12 has no kelp, vines are the renewable plant mass
        // colored blocks: 1.21 one id per color, 1.12 one id + meta (dye meta is reversed)
        String[] colors = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan",
                "purple", "blue", "brown", "green", "red", "black"};
        for (int i = 0; i < colors.length; i++) {
            String c = "minecraft:" + colors[i];
            m.put(c + "_wool", "minecraft:wool:" + i);
            m.put(c + "_carpet", "minecraft:carpet:" + i);
            m.put(c + "_concrete", "minecraft:concrete:" + i);
            m.put(c + "_concrete_powder", "minecraft:concrete_powder:" + i);
            m.put(c + "_stained_glass", "minecraft:stained_glass:" + i);
            m.put(c + "_stained_glass_pane", "minecraft:stained_glass_pane:" + i);
            m.put(c + "_terracotta", "minecraft:stained_hardened_clay:" + i);
            m.putIfAbsent(c + "_dye", "minecraft:dye:" + (15 - i));
        }
        return Map.copyOf(m);
    }

    /** an item id that is not registered (stage-3 items we set aside, or a 1.21 id with no mapping) */
    public static final class UnknownItemException extends IllegalStateException {
        public final String id;
        public UnknownItemException(String id) { super(id.startsWith("ore:") ? "no item for " + id + " in this pack" : "unknown item " + id); this.id = id; }
    }

    /** "mod:item" or "mod:item:meta" (after VANILLA_1_21 mapping) -> stack; meta defaults to {@code defMeta} */
    public static ItemStack stack(String id, int count, int defMeta) {
        int meta = defMeta;
        int c = id.lastIndexOf(':');
        if (c > id.indexOf(':')) { meta = Integer.parseInt(id.substring(c + 1)); id = id.substring(0, c); }
        Item it = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        if (it == null || it == Items.AIR) throw new UnknownItemException(id);
        return new ItemStack(it, count, meta);
    }

    /** a recipe output by 1.21 id: mapped to 1.12 (meta / ore dictionary item) */
    public static ItemStack resultStack(String id, int count) {
        id = VANILLA_1_21.getOrDefault(id, id);
        if (!id.startsWith("ore:")) return stack(id, count, 0);
        List<ItemStack> l = OreDictionary.getOres(id.substring(4), false);   // e.g. copper ingot from whichever mod has one
        if (l.isEmpty()) throw new UnknownItemException(id);
        ItemStack s = l.get(0).copy();
        s.setCount(count);
        if (s.getMetadata() == OreDictionary.WILDCARD_VALUE) s.setItemDamage(0);
        return s;
    }

    public static void init() {
        for (Map.Entry<String, List<String>> e : ORES.entrySet())
            for (String id : e.getValue()) {
                Item it = ForgeRegistries.ITEMS.getValue(new ResourceLocation(NuclearSQ.MODID, id));
                if (it != null) OreDictionary.registerOre(e.getKey(), it);
                else NuclearSQ.LOG.warn("ore dictionary: no item nuclearsq:{} for {}", id, e.getKey());
            }
        OreDictionary.registerOre("coals", new ItemStack(Items.COAL, 1, OreDictionary.WILDCARD_VALUE));   // tag minecraft:coals (Ingredient.tagToOre)

        int[] n = new int[2];
        try {
            RecipeManager.forEachJson((id, o) -> {
                String type = o.get("type").getAsString();
                if (!type.equals("minecraft:crafting_shaped") && !type.equals("minecraft:crafting_shapeless") && !type.equals("minecraft:smelting")) return;
                try {
                    if (!conditionsMet(o)) { n[1]++; return; }
                    if (type.equals("minecraft:smelting")) smelting(o); else crafting(id, o, type.endsWith("shaped"));
                    n[0]++;
                } catch (RuntimeException ex) {
                    n[1]++;
                    NuclearSQ.LOG.warn("SQ Nuclear: vanilla recipe {} skipped: {}", id, ex.getMessage());
                }
            });
        } catch (Exception e) {
            NuclearSQ.LOG.error("loading SQ Nuclear vanilla recipes failed", e);
        }
        NuclearSQ.LOG.info("SQ Nuclear: {} crafting/smelting recipes registered, {} skipped", n[0], n[1]);
    }

    static boolean conditionsMet(JsonObject o) {
        if (!o.has("neoforge:conditions")) return true;
        for (JsonElement c : o.getAsJsonArray("neoforge:conditions")) if (!condition(c.getAsJsonObject())) return false;
        return true;
    }
    private static boolean condition(JsonObject c) {
        switch (c.get("type").getAsString()) {
            case "neoforge:mod_loaded": return Loader.isModLoaded(c.get("modid").getAsString());
            case "neoforge:not": return !condition(c.getAsJsonObject("value"));
            case "neoforge:true": return true;
            default: return false;   // unknown condition (e.g. tag_empty): leave the recipe out
        }
    }

    /** a crafting ingredient for ShapedOreRecipe/ShapelessOreRecipe: ore name String or ItemStack */
    private static Object ingredient(JsonElement e) {
        if (e.isJsonArray()) {   // alternatives: an Ingredient over all of them
            List<ItemStack> all = new ArrayList<>();
            for (JsonElement x : e.getAsJsonArray()) {
                Object i = ingredient(x);
                if (i instanceof String ore) all.addAll(OreDictionary.getOres(ore)); else all.add((ItemStack) i);
            }
            return net.minecraft.item.crafting.Ingredient.fromStacks(all.toArray(new ItemStack[0]));
        }
        JsonObject o = e.getAsJsonObject();
        if (o.has("tag")) return Ingredient.tagToOre(o.get("tag").getAsString());
        String id = VANILLA_1_21.getOrDefault(o.get("item").getAsString(), o.get("item").getAsString());
        if (id.equals("ore:ingotCopper")) {
            // 1.12 vanilla has no copper: tin (our ore) stands in for copper ingots, any mod's copper still works
            return new net.minecraftforge.common.crafting.CompoundIngredient(java.util.Arrays.asList(
                    new net.minecraftforge.oredict.OreIngredient("ingotCopper"), new net.minecraftforge.oredict.OreIngredient("ingotTin"))) {};
        }
        return id.startsWith("ore:") ? id.substring(4) : stack(id, 1, 0);
    }
    private static ItemStack result(JsonObject r) {
        return resultStack(r.get("id").getAsString(), r.has("count") ? r.get("count").getAsInt() : 1);
    }

    private static void crafting(ResourceLocation id, JsonObject o, boolean shaped) {
        ItemStack out = result(o.getAsJsonObject("result"));
        ResourceLocation group = new ResourceLocation(NuclearSQ.MODID, "vanilla");
        IRecipe r;
        if (shaped) {
            List<Object> args = new ArrayList<>();
            for (JsonElement row : o.getAsJsonArray("pattern")) args.add(row.getAsString());
            for (Map.Entry<String, JsonElement> k : o.getAsJsonObject("key").entrySet()) {
                args.add(k.getKey().charAt(0));
                args.add(ingredient(k.getValue()));
            }
            r = new ShapedOreRecipe(group, out, args.toArray());
        } else {
            JsonArray ins = o.getAsJsonArray("ingredients");
            Object[] args = new Object[ins.size()];
            for (int i = 0; i < args.length; i++) args[i] = ingredient(ins.get(i));
            r = new ShapelessOreRecipe(group, out, args);
        }
        ForgeRegistries.RECIPES.register(r.setRegistryName(id));
    }

    private static void smelting(JsonObject o) {
        ItemStack out = result(o.getAsJsonObject("result"));
        float xp = o.has("experience") ? o.get("experience").getAsFloat() : 0F;
        Object in = ingredient(o.get("ingredient"));
        List<ItemStack> inputs = new ArrayList<>();
        if (in instanceof String ore) inputs.addAll(OreDictionary.getOres(ore, false));
        else if (in instanceof ItemStack s) inputs.add(s);
        else inputs.addAll(List.of(((net.minecraft.item.crafting.Ingredient) in).getMatchingStacks()));
        if (inputs.isEmpty()) throw new IllegalStateException("no input items");
        // a smelting recipe another mod already added for the same input wins (FurnaceRecipes logs and ignores ours)
        for (ItemStack s : inputs) FurnaceRecipes.instance().addSmeltingRecipe(s, out, xp);
    }
}
