package com.sqc.nuclearsq.compat.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.sqc.nuclearsq.compat.dfu.Codec;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.oredict.OreDictionary;

import java.util.*;
import java.util.function.Predicate;

/**
 * 1.21 Ingredient: items and tags. A tag like "c:ingots/lead" becomes the Ore Dictionary name "ingotLead",
 * so any mod's lead counts, like on 1.21.
 */
public final class Ingredient implements Predicate<ItemStack> {
    public static final Ingredient EMPTY = new Ingredient(List.of(), List.of());
    private final List<Item> items; private final List<String> ores;
    /** exact item + meta (1.21 ids that are meta items on 1.12: lapis = dye:4, yellow_wool = wool:4 ...) */
    private final List<ItemStack> metaStacks;
    private Ingredient(List<Item> items, List<String> ores) { this(items, ores, List.of()); }
    private Ingredient(List<Item> items, List<String> ores, List<ItemStack> metaStacks) { this.items = items; this.ores = ores; this.metaStacks = metaStacks; }
    private ICustomIngredient custom;
    /** NeoForge custom ingredient (ICustomIngredient.toVanilla()) */
    public static Ingredient of(ICustomIngredient c) { Ingredient i = new Ingredient(List.of(), List.of()); i.custom = c; return i; }
    public ICustomIngredient getCustomIngredient() { return custom; }
    public boolean isCustom() { return custom != null; }

    public static Ingredient of(Item... items) { return new Ingredient(List.of(items), List.of()); }
    public static Ingredient of(Block... blocks) { List<Item> l = new ArrayList<>(); for (Block b : blocks) l.add(Item.getItemFromBlock(b)); return new Ingredient(l, List.of()); }
    public static Ingredient of(ItemStack... stacks) { List<Item> l = new ArrayList<>(); for (ItemStack s : stacks) l.add(s.getItem()); return new Ingredient(l, List.of()); }
    public static Ingredient ofOre(String ore) { return new Ingredient(List.of(), List.of(ore)); }
    /** matches this item with this exact meta only */
    public static Ingredient ofExact(ItemStack stack) { return new Ingredient(List.of(), List.of(), List.of(stack.copy())); }

    @Override
    public boolean test(ItemStack s) {
        if (s == null || s.isEmpty()) return false;
        if (custom != null) return custom.test(s);
        if (items.contains(s.getItem())) return true;
        for (ItemStack m : metaStacks) if (m.getItem() == s.getItem() && m.getMetadata() == s.getMetadata()) return true;
        for (int id : OreDictionary.getOreIDs(s)) if (ores.contains(OreDictionary.getOreName(id))) return true;
        return false;
    }
    public boolean isEmpty() { return custom == null && items.isEmpty() && ores.isEmpty() && metaStacks.isEmpty(); }
    public ItemStack[] getItems() {
        if (custom != null) return custom.getItems().toArray(ItemStack[]::new);
        List<ItemStack> out = new ArrayList<>();
        for (Item i : items) out.add(new ItemStack(i));
        for (ItemStack m : metaStacks) out.add(m.copy());
        for (String o : ores) out.addAll(OreDictionary.getOres(o, false));
        return out.toArray(new ItemStack[0]);
    }
    public net.minecraft.item.crafting.Ingredient toVanilla() { return net.minecraft.item.crafting.Ingredient.fromStacks(getItems()); }

    /** "c:ingots/lead" -> ingotLead, "c:dusts/sulfur" -> dustSulfur, "c:ores/uranium" -> oreUranium ... */
    public static String tagToOre(String tag) {
        String path = tag.contains(":") ? tag.substring(tag.indexOf(':') + 1) : tag;
        String[] parts = path.split("/");
        if (parts.length < 2) return path;
        String kind = parts[0].endsWith("s") ? parts[0].substring(0, parts[0].length() - 1) : parts[0];
        if (kind.equals("raw_material")) kind = "raw";
        StringBuilder b = new StringBuilder(kind);
        for (String w : parts[1].split("_")) if (!w.isEmpty()) b.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        return b.toString();
    }

    private static Ingredient read(JsonElement e) {
        if (e.isJsonArray()) {
            List<Item> it = new ArrayList<>(); List<String> or = new ArrayList<>(); List<ItemStack> ms = new ArrayList<>();
            for (JsonElement x : e.getAsJsonArray()) { Ingredient i = read(x); it.addAll(i.items); or.addAll(i.ores); ms.addAll(i.metaStacks); }
            return new Ingredient(it, or, ms);
        }
        if (e.isJsonPrimitive()) {     // 1.21.2+ "minecraft:iron_ingot" or "#c:ingots/lead"
            String s = e.getAsString();
            return s.startsWith("#") ? ofOre(tagToOre(s.substring(1))) : itemOf(s);
        }
        JsonObject o = e.getAsJsonObject();
        String type = o.has("neoforge:ingredient_type") ? o.get("neoforge:ingredient_type").getAsString() : o.has("type") ? o.get("type").getAsString() : null;
        if (type != null) {
            IngredientType<?> t = IngredientType.byId(new ResourceLocation(type));
            if (t == null) throw new IllegalStateException("unknown ingredient type " + type);
            return of(t.codec().readMap(o));
        }
        if (o.has("tag")) return ofOre(tagToOre(o.get("tag").getAsString()));
        if (o.has("ore")) return ofOre(o.get("ore").getAsString());   // our own write() form
        if (o.has("data")) return ofExact(VanillaRecipes.stack(o.get("item").getAsString(), 1, o.get("data").getAsInt()));
        return itemOf(o.get("item").getAsString());
    }
    private static Ingredient itemOf(String id) {
        String mapped = VanillaRecipes.VANILLA_1_21.get(id);   // 1.21-only vanilla items
        if (mapped != null) {
            if (mapped.equals("ore:ingotCopper")) return new Ingredient(List.of(), List.of("ingotCopper", "ingotTin"));   // no copper in 1.12: tin stands in
            if (mapped.startsWith("ore:")) return ofOre(mapped.substring(4));
            id = mapped;
        }
        ItemStack s = VanillaRecipes.stack(id, 1, 0);   // "mod:item:meta" keeps its meta
        // a meta item (dye, wool, coal ...) or a mapped meta id matches that meta only; anything else any damage, like 1.21
        if (s.getItem().getHasSubtypes() || mapped != null && mapped.lastIndexOf(':') > mapped.indexOf(':')) return ofExact(s);
        return of(s.getItem());
    }
    @SuppressWarnings("unchecked")
    private JsonElement write() {
        if (custom != null) {
            JsonObject o = new JsonObject();
            ((IngredientType<ICustomIngredient>) custom.getType()).codec().writeMap(custom, o);
            o.addProperty("neoforge:ingredient_type", String.valueOf(custom.getType().id()));
            return o;
        }
        JsonArray a = new JsonArray();
        for (Item i : items) { JsonObject o = new JsonObject(); o.addProperty("item", String.valueOf(i.getRegistryName())); a.add(o); }
        for (ItemStack m : metaStacks) { JsonObject o = new JsonObject(); o.addProperty("item", String.valueOf(m.getItem().getRegistryName())); o.addProperty("data", m.getMetadata()); a.add(o); }
        for (String s : ores) { JsonObject o = new JsonObject(); o.addProperty("ore", s); a.add(o); }
        return a.size() == 1 ? a.get(0) : a;
    }

    public static final Codec<Ingredient> CODEC = Codec.of(Ingredient::read, Ingredient::write);
    /** network form: the JSON of the ingredient as a string */
    public static final com.sqc.nuclearsq.compat.dfu.StreamCodec<io.netty.buffer.ByteBuf, Ingredient> CONTENTS_STREAM_CODEC =
            com.sqc.nuclearsq.compat.dfu.ByteBufCodecs.STRING_UTF8.map(str -> read(new com.google.gson.JsonParser().parse(str)), i -> i.write().toString());
    public static final Codec<Ingredient> CODEC_NONEMPTY = CODEC.xmap(i -> { if (i.isEmpty()) throw new IllegalStateException("empty ingredient"); return i; }, i -> i);
}
