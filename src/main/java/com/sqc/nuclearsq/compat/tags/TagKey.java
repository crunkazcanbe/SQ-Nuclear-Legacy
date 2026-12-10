package com.sqc.nuclearsq.compat.tags;

import com.sqc.nuclearsq.compat.reg.Registries;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.oredict.OreDictionary;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * 1.21 tag on 1.12. Membership = an explicit predicate (vanilla tags, see BlockTags/FluidTags) OR the ore dictionary
 * name derived from the tag path (c:ingots/uranium -> ingotUranium, nuclearsq:reactor_parts -> nuclearsqReactorParts)
 * OR blocks/items added with {@link #add}.
 */
public final class TagKey<T> {
    private final Object registry;
    private final ResourceLocation id;
    private final Predicate<Object> test;
    private final Set<Object> extra = Collections.newSetFromMap(new java.util.IdentityHashMap<>());

    private TagKey(Object registry, ResourceLocation id, Predicate<Object> test) { this.registry = registry; this.id = id; this.test = test; }

    public static <T> TagKey<T> create(Object registry, ResourceLocation id) { return new TagKey<>(registry, id, null); }
    @SuppressWarnings("unchecked")
    public static <T> TagKey<T> of(Object registry, String id, Predicate<T> test) { return new TagKey<>(registry, rl(id), (Predicate<Object>) test); }
    /** 1.12 ResourceLocation("c:x") drops a one-letter namespace (-> minecraft:x); split it ourselves so c: tags stay c: */
    private static ResourceLocation rl(String s) {
        if (s.startsWith("#")) s = s.substring(1);
        int i = s.indexOf(':');
        return i < 0 ? new ResourceLocation(s) : new ResourceLocation(s.substring(0, i), s.substring(i + 1));
    }

    public ResourceLocation location() { return id; }
    /** "ns:path" or "#ns:path" */
    public static <T> com.sqc.nuclearsq.compat.dfu.Codec<TagKey<T>> codec(Object registry) {
        return com.sqc.nuclearsq.compat.dfu.Codec.STRING.xmap(s -> create(registry, rl(s)), t -> t.location().toString());
    }
    public static <T> com.sqc.nuclearsq.compat.dfu.Codec<TagKey<T>> hashedCodec(Object registry) {
        return com.sqc.nuclearsq.compat.dfu.Codec.STRING.xmap(s -> create(registry, rl(s)), t -> "#" + t.location());
    }
    public Object registry() { return registry; }
    public TagKey<T> add(T value) { extra.add(value); return this; }

    /** ore dictionary name: c:ingots/uranium -> ingotUranium, other namespaces: ns + CamelPath */
    public String oreName() {
        String p = id.getPath();
        if (id.getNamespace().equals("c") || id.getNamespace().equals("forge")) {
            String[] s = p.split("/", 2);
            String kind = s[0].endsWith("s") ? s[0].substring(0, s[0].length() - 1) : s[0];
            if (kind.equals("raw_material")) kind = "raw";   // same as Ingredient.tagToOre: c:raw_materials/uranium -> rawUranium
            return s.length == 1 ? kind : kind + camel(s[1]);
        }
        return id.getNamespace() + camel(p);
    }
    private static String camel(String s) {
        StringBuilder b = new StringBuilder();
        for (String part : s.split("[/_]")) if (!part.isEmpty()) b.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        return b.toString();
    }

    public boolean contains(Object v) {
        if (v == null) return false;
        if (v instanceof IBlockState) v = ((IBlockState) v).getBlock();
        if (extra.contains(v)) return true;
        if (jsonContains(v)) return true;
        if (test != null && test.test(v)) return true;
        ItemStack s = v instanceof ItemStack ? (ItemStack) v : v instanceof Item ? new ItemStack((Item) v) : v instanceof Block ? new ItemStack((Block) v) : ItemStack.EMPTY;
        if (s.isEmpty() || !OreDictionary.doesOreNameExist(oreName())) return false;
        for (int oid : OreDictionary.getOreIDs(s)) if (OreDictionary.getOreName(oid).equals(oreName())) return true;
        return false;
    }

    /** all items in the tag (ore dictionary + explicit adds) */
    public List<ItemStack> stacks() {
        List<ItemStack> out = new ArrayList<>();
        for (Object o : extra) out.add(o instanceof Block ? new ItemStack((Block) o) : new ItemStack((Item) o));
        if (OreDictionary.doesOreNameExist(oreName())) out.addAll(OreDictionary.getOres(oreName(), false));
        return out;
    }

    public boolean isFor(Object reg) { return registry == reg || (reg == Registries.ITEM && registry == Registries.BLOCK); }
    @Override public String toString() { return "TagKey[" + id + "]"; }
    @Override public boolean equals(Object o) { return o instanceof TagKey && ((TagKey<?>) o).id.equals(id); }
    @Override public int hashCode() { return id.hashCode(); }

    // ---- data/<ns>/tags/<block|item|fluid>/<path>.json shipped in the jar (the original's tag files) ----
    private java.util.Set<String> json;
    private java.util.List<TagKey<?>> jsonTags;
    private void loadJson() {
        json = new java.util.HashSet<>(); jsonTags = new ArrayList<>();
        String reg = registry instanceof Registries.Key ? ((Registries.Key<?>) registry).name() : "block";
        java.io.InputStream in = TagKey.class.getResourceAsStream("/data/" + id.getNamespace() + "/tags/" + reg + "/" + id.getPath() + ".json");
        if (in == null) return;
        try (java.io.Reader r = new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)) {
            com.google.gson.JsonObject o = new com.google.gson.JsonParser().parse(r).getAsJsonObject();
            for (com.google.gson.JsonElement e : o.getAsJsonArray("values")) {
                String v = e.isJsonObject() ? e.getAsJsonObject().get("id").getAsString() : e.getAsString();
                if (v.startsWith("#")) jsonTags.add(create(registry, new ResourceLocation(v.substring(1))));
                else json.add(new ResourceLocation(v).toString());
            }
        } catch (Exception ignored) {}
    }
    private boolean jsonContains(Object v) {
        if (json == null) loadJson();
        if (json.isEmpty() && jsonTags.isEmpty()) return false;
        Object key = v instanceof Block ? ((Block) v).getRegistryName() : v instanceof Item ? ((Item) v).getRegistryName()
                : v instanceof ItemStack ? ((ItemStack) v).getItem().getRegistryName()
                : v instanceof net.minecraftforge.fluids.Fluid ? com.sqc.nuclearsq.compat.reg.BuiltInRegistries.fluidKey((net.minecraftforge.fluids.Fluid) v) : null;
        if (key != null && json.contains(key.toString())) return true;
        for (TagKey<?> t : jsonTags) if (t.contains(v)) return true;
        return false;
    }
}
