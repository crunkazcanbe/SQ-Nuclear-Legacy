package com.sqc.nuclearsq.transport.client;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import javax.annotation.Nullable;
import javax.vecmath.Vector3f;
import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sqc.nuclearsq.NuclearSQ;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ICustomModelLoader;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.client.model.obj.OBJLoader;
import net.minecraftforge.common.model.IModelState;
import net.minecraftforge.common.model.TRSRTransformation;
import net.minecraftforge.client.model.SimpleModelState;
import net.minecraftforge.client.model.ModelStateComposition;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

/**
 * The original's {"loader": "neoforge:obj", "model": ..., "textures": {"texture": ...}} jsons on 1.12: loaded with Forge's
 * OBJ loader (+ flip-v, retextured #texture). Item jsons whose parent is such a json get the same model with the vanilla
 * block item transforms. Before this the 84 obj parts (vent grille, pumps, turbines, pipes, fuel rods ...) were empty
 * models = invisible in the creative tab and inventory (bigcheck 12-06).
 */
@Mod.EventBusSubscriber(modid = NuclearSQ.MODID, value = Side.CLIENT)
public final class ObjJsonModel implements IModel {
    private static final String OBJ = "neoforge:obj";

    private final IModel obj;
    /** BLOCK_ITEM, or the item json's own "display" (slot-fitted icons, bcicons check 12-10) */
    private final IModelState items;

    private ObjJsonModel(IModel obj, IModelState items) { this.obj = obj; this.items = items; }

    @SubscribeEvent
    public static void onRegisterModels(ModelRegistryEvent event) {
        OBJLoader.INSTANCE.addDomain(NuclearSQ.MODID);
        ModelLoaderRegistry.registerLoader(Loader.INSTANCE);
    }

    @Override public Collection<ResourceLocation> getDependencies() { return obj.getDependencies(); }
    @Override public Collection<ResourceLocation> getTextures() { return obj.getTextures(); }
    @Override public IModelState getDefaultState() { return items; }

    @Override
    public IBakedModel bake(IModelState state, VertexFormat format, Function<ResourceLocation, TextureAtlasSprite> textures) {
        if (items != BLOCK_ITEM && state == items) return obj.bake(items, format, textures);   // item json display: exactly as written
        return obj.bake(new ModelStateComposition(state, BLOCK_ITEM), format, textures);
    }

    /** vanilla block/block.json display transforms */
    private static final IModelState BLOCK_ITEM;
    static {
        Map<TransformType, TRSRTransformation> m = new HashMap<>();
        m.put(TransformType.GUI, t(0, 0, 0, 30, 225, 0, 0.625f));
        m.put(TransformType.GROUND, t(0, 3, 0, 0, 0, 0, 0.25f));
        m.put(TransformType.FIXED, t(0, 0, 0, 0, 0, 0, 0.5f));
        m.put(TransformType.THIRD_PERSON_RIGHT_HAND, t(0, 2.5f, 0, 75, 45, 0, 0.375f));
        m.put(TransformType.THIRD_PERSON_LEFT_HAND, t(0, 2.5f, 0, 75, 45, 0, 0.375f));
        m.put(TransformType.FIRST_PERSON_RIGHT_HAND, t(0, 0, 0, 0, 45, 0, 0.4f));
        m.put(TransformType.FIRST_PERSON_LEFT_HAND, t(0, 0, 0, 0, 225, 0, 0.4f));
        BLOCK_ITEM = new SimpleModelState(ImmutableMap.copyOf(m));
    }

    /** an item json "display" block (vanilla semantics) on top of the block defaults */
    static IModelState display(JsonObject d) {
        Map<TransformType, TRSRTransformation> m = new HashMap<>();
        for (TransformType tt : TransformType.values()) {
            if (tt == TransformType.NONE) continue;
            String k = tt.name().toLowerCase().replace("_person_", "person_").replace("_hand", "hand");   // THIRD_PERSON_RIGHT_HAND -> thirdperson_righthand
            JsonObject o = d.has(k) ? d.getAsJsonObject(k) : null;
            if (o == null) { TRSRTransformation def = BLOCK_ITEM.apply(java.util.Optional.of(tt)).orElse(null); if (def != null) m.put(tt, def); continue; }
            float[] r = v(o, "rotation", 0), tr = v(o, "translation", 0), sc = v(o, "scale", 1);
            m.put(tt, TRSRTransformation.blockCenterToCorner(TRSRTransformation.from(new net.minecraft.client.renderer.block.model.ItemTransformVec3f(
                    new org.lwjgl.util.vector.Vector3f(r[0], r[1], r[2]), new org.lwjgl.util.vector.Vector3f(tr[0] / 16f, tr[1] / 16f, tr[2] / 16f),
                    new org.lwjgl.util.vector.Vector3f(sc[0], sc[1], sc[2])))));
        }
        return new SimpleModelState(ImmutableMap.copyOf(m));
    }

    private static float[] v(JsonObject o, String k, float def) {
        if (!o.has(k)) return new float[]{def, def, def};
        com.google.gson.JsonArray a = o.getAsJsonArray(k);
        return new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()};
    }

    private static TRSRTransformation t(float tx, float ty, float tz, float rx, float ry, float rz, float s) {
        return TRSRTransformation.blockCenterToCorner(new TRSRTransformation(new Vector3f(tx / 16f, ty / 16f, tz / 16f),
                TRSRTransformation.quatFromXYZDegrees(new Vector3f(rx, ry, rz)), new Vector3f(s, s, s), null));
    }

    static final class Loader implements ICustomModelLoader {
        static final Loader INSTANCE = new Loader();
        private IResourceManager resources;
        private final Map<ResourceLocation, JsonObject> cache = new HashMap<>();

        @Override
        public void onResourceManagerReload(IResourceManager manager) {
            resources = manager;
            cache.clear();
        }

        private JsonObject json(ResourceLocation rl) {
            return cache.computeIfAbsent(rl, k -> {
                IResourceManager rm = resources != null ? resources : Minecraft.getMinecraft().getResourceManager();
                try (IResource r = rm.getResource(new ResourceLocation(k.getNamespace(), (k.getPath().startsWith("models/") ? "" : "models/") + k.getPath() + ".json"));
                     Reader in = new InputStreamReader(r.getInputStream(), StandardCharsets.UTF_8)) {
                    return new JsonParser().parse(in).getAsJsonObject();
                } catch (Exception e) {
                    return new JsonObject();
                }
            });
        }

        /** the obj json itself, or the obj json an item json points at through "parent" */
        @Nullable
        private JsonObject objJson(ResourceLocation rl) {
            if (!NuclearSQ.MODID.equals(rl.getNamespace()) || rl instanceof ModelResourceLocation || rl.getPath().endsWith(".obj")) return null;
            JsonObject o = json(rl);
            if (OBJ.equals(JsonUtils.getString(o, "loader", ""))) return o;
            if (o.has("parent")) {
                ResourceLocation p = new ResourceLocation(JsonUtils.getString(o, "parent"));
                if (NuclearSQ.MODID.equals(p.getNamespace())) {
                    JsonObject po = json(p);
                    if (OBJ.equals(JsonUtils.getString(po, "loader", ""))) return po;
                }
            }
            return null;
        }

        @Override
        public boolean accepts(ResourceLocation rl) {
            return objJson(rl) != null;
        }

        @Override
        public IModel loadModel(ResourceLocation rl) throws Exception {
            JsonObject j = objJson(rl);
            ResourceLocation m = new ResourceLocation(JsonUtils.getString(j, "model"));
            String path = m.getPath().startsWith("models/") ? m.getPath().substring("models/".length()) : m.getPath();
            IModel model = ModelLoaderRegistry.getModel(new ResourceLocation(m.getNamespace(), path));
            ImmutableMap.Builder<String, String> custom = ImmutableMap.builder();
            custom.put("flip-v", String.valueOf(JsonUtils.getBoolean(j, "flip_v", false)));
            custom.put("ambient", String.valueOf(JsonUtils.getBoolean(j, "ambient_occlusion", true)));
            model = model.process(custom.build());
            if (j.has("textures")) {
                ImmutableMap.Builder<String, String> tex = ImmutableMap.builder();
                for (Map.Entry<String, com.google.gson.JsonElement> e : j.getAsJsonObject("textures").entrySet())
                    tex.put("#" + e.getKey(), e.getValue().getAsString());
                model = model.retexture(tex.build());
            }
            JsonObject own = json(rl);
            return new ObjJsonModel(model, own != j && own.has("display") ? display(own.getAsJsonObject("display")) : BLOCK_ITEM);
        }
    }
}
