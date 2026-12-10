package com.sqc.nuclearsq.compat.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.compat.reg.DeferredHolder;
import com.sqc.nuclearsq.compat.reg.DeferredRegister;
import com.sqc.nuclearsq.compat.reg.Registries;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import java.io.InputStreamReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

/** 1.21 RecipeManager: SQ Nuclear's machine recipes, loaded once from data/nuclearsq/recipe/** in the mod jar */
public final class RecipeManager {
    private static RecipeManager INSTANCE;
    private final Map<ResourceLocation, RecipeHolder<?>> byId = new LinkedHashMap<>();
    private final Map<RecipeType<?>, List<RecipeHolder<?>>> byType = new HashMap<>();

    public static RecipeManager get() {
        if (INSTANCE == null) { INSTANCE = new RecipeManager(); INSTANCE.load(); }
        return INSTANCE;
    }

    static Map<String, RecipeSerializer<?>> serializers() {
        Map<String, RecipeSerializer<?>> m = new HashMap<>();
        for (DeferredRegister<?> r : DeferredRegister.ALL)
            if (r.key == Registries.RECIPE_SERIALIZER)
                for (DeferredHolder<?, ?> h : r.getEntries()) m.put(h.getId().toString(), (RecipeSerializer<?>) h.get());
        return m;
    }

    /** every data/nuclearsq/recipe/**.json in the mod jar (also read by VanillaRecipes for the crafting/smelting files) */
    public static void forEachJson(java.util.function.BiConsumer<ResourceLocation, JsonObject> fn) throws Exception {
        URI uri = NuclearSQ.class.getResource("/data/nuclearsq/recipe").toURI();
        FileSystem fs = null;
        Path root;
        if ("jar".equals(uri.getScheme())) {
            try { fs = FileSystems.newFileSystem(uri, Map.of()); } catch (FileSystemAlreadyExistsException e) { /* reuse below */ }
            root = (fs != null ? fs : FileSystems.getFileSystem(uri)).getPath("/data/nuclearsq/recipe");
        }
        else root = Paths.get(uri);
        try (Stream<Path> files = Files.walk(root)) {
            for (Path p : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".json"))::iterator) {
                String rel = root.relativize(p).toString().replace('\\', '/');
                ResourceLocation id = new ResourceLocation(NuclearSQ.MODID, rel.substring(0, rel.length() - 5));
                try (InputStreamReader r = new InputStreamReader(Files.newInputStream(p), StandardCharsets.UTF_8)) {
                    fn.accept(id, new JsonParser().parse(r).getAsJsonObject());
                }
            }
        } finally {
            if (fs != null) fs.close();
        }
    }

    /** one recipe file: the recipe, or null when it is not ours to load (vanilla type / unmet neoforge:conditions); throws when it is broken */
    static Recipe<?> parse(JsonObject o, Map<String, RecipeSerializer<?>> ser) {
        RecipeSerializer<?> s = ser.get(o.get("type").getAsString());
        if (s == null || !VanillaRecipes.conditionsMet(o)) return null;   // vanilla crafting/smelting: registered by VanillaRecipes
        return s.codec().readMap(o);
    }

    private void load() {
        Map<String, RecipeSerializer<?>> ser = serializers();
        int[] n = new int[4];   // ok, skipped, set aside, failed
        try {
            forEachJson((id, o) -> {
                try {
                    Recipe<?> r = parse(o, ser);
                    if (r == null) { n[1]++; return; }
                    RecipeHolder<?> h = new RecipeHolder<>(id, r);
                    byId.put(id, h);
                    byType.computeIfAbsent(r.getType(), k -> new ArrayList<>()).add(h);
                    n[0]++;
                } catch (VanillaRecipes.UnknownItemException ex) {
                    // a stage-3 item we set aside (exo, nanobot, crate, robotics ...), or an ore-dictionary output (netherite scrap) no mod in the pack has
                    if (ex.id.startsWith(NuclearSQ.MODID + ":") || ex.id.startsWith("ore:")) {
                        n[2]++;
                        NuclearSQ.LOG.debug("recipe {} skipped: {}", id, ex.getMessage());
                    } else {
                        n[3]++;
                        NuclearSQ.LOG.error("recipe {} failed: {}", id, ex.getMessage());
                    }
                } catch (RuntimeException ex) {
                    n[3]++;
                    NuclearSQ.LOG.error("recipe {} failed: {}", id, ex.toString());
                }
            });
        } catch (Exception e) {
            NuclearSQ.LOG.error("loading SQ Nuclear recipes failed", e);
        }
        NuclearSQ.LOG.info("SQ Nuclear: {} machine recipes loaded, {} failed, {} skipped (set-aside items / output not in this pack), {} vanilla-type/conditional files skipped",
                n[0], n[3], n[2], n[1]);
    }

    @SuppressWarnings("unchecked")
    public <T extends Recipe<?>> List<RecipeHolder<T>> getAllRecipesFor(RecipeType<T> type) {
        return (List<RecipeHolder<T>>) (List<?>) byType.getOrDefault(type, List.of());
    }
    @SuppressWarnings({"unchecked", "rawtypes"})
    public <I extends RecipeInput, T extends Recipe<I>> Optional<RecipeHolder<T>> getRecipeFor(RecipeType<T> type, I input, World level) {
        for (RecipeHolder<T> h : getAllRecipesFor(type)) if (((Recipe) h.value()).matches(input, level)) return Optional.of(h);
        return Optional.empty();
    }
    public Optional<RecipeHolder<?>> byKey(ResourceLocation id) { return Optional.ofNullable(byId.get(id)); }
    public Collection<RecipeHolder<?>> getRecipes() { return Collections.unmodifiableCollection(byId.values()); }
}
