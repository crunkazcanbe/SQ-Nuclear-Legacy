package com.sqc.nuclearsq.transport.client;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import javax.annotation.Nullable;
import javax.vecmath.Matrix4f;
import javax.vecmath.Vector3f;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.compat.model.ModelData;
import com.sqc.nuclearsq.transport.CableBlock;
import com.sqc.nuclearsq.transport.ConduitBlock;
import com.sqc.nuclearsq.transport.ConduitBlockEntity;
import com.sqc.nuclearsq.transport.ConduitFrameBlock;
import com.sqc.nuclearsq.transport.ConduitSide;
import com.sqc.nuclearsq.transport.ItemPipeBlock;
import com.sqc.nuclearsq.transport.TransportRegistry;

import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ItemOverrideList;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.model.ModelRotation;
import net.minecraft.client.renderer.block.statemap.StateMapperBase;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.model.ICustomModelLoader;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.common.model.IModelState;
import net.minecraftforge.common.model.TRSRTransformation;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;

/**
 * The original's "nuclearsq:cable" geometry loader on 1.12: a model json with {"loader": "nuclearsq:cable", "parts": [...]}
 * becomes a multipart-like baked model whose parts are picked per block from the conduit's ModelData
 * (connections, post, camo) carried in the extended block state.
 */
@Mod.EventBusSubscriber(modid = NuclearSQ.MODID, value = Side.CLIENT)
public final class CableModel implements IModel {
    public static final ResourceLocation LOADER = new ResourceLocation(NuclearSQ.MODID, "cable");

    @SubscribeEvent
    public static void onRegisterModels(ModelRegistryEvent event) {
        ModelLoaderRegistry.registerLoader(Loader.INSTANCE);
        // every state of a conduit renders through the one "normal" variant: the model reads the state itself
        for (Block b : ForgeRegistries.BLOCKS) {
            if (b instanceof ConduitBlock) ModelLoader.setCustomStateMapper(b, new StateMapperBase() {
                @Override
                protected ModelResourceLocation getModelResourceLocation(IBlockState state) {
                    return new ModelResourceLocation(state.getBlock().getRegistryName(), "normal");
                }
            });
        }
    }

    private static final Map<String, IBakedModel> PORTS = new HashMap<>();

    private static ResourceLocation port(boolean items, EnumFacing d) {
        return new ResourceLocation(NuclearSQ.MODID, "block/conduit_port_" + (items ? "item_pipe" : "pipe") + "_" + d.getName());
    }

    @SubscribeEvent
    public static void onStitch(TextureStitchEvent.Pre event) {
        for (EnumFacing d : EnumFacing.values()) for (boolean items : new boolean[]{false, true})
            for (ResourceLocation t : ModelLoaderRegistry.getModelOrMissing(port(items, d)).getTextures()) event.getMap().registerSprite(t);
    }

    @SubscribeEvent
    public static void onBake(ModelBakeEvent event) {
        PORTS.clear();
        for (EnumFacing d : EnumFacing.values()) for (boolean items : new boolean[]{false, true}) {
            ResourceLocation rl = port(items, d);
            PORTS.put(rl.toString(), ModelLoaderRegistry.getModelOrMissing(rl).bake(ModelRotation.X0_Y0, DefaultVertexFormats.ITEM, ModelLoader.defaultTextureGetter()));
        }
    }

    private static List<IBakedModel> ports(IBlockState state, ModelData data) {
        Integer c = data.get(ConduitBlockEntity.CONN);
        List<IBakedModel> out = new ArrayList<>();
        if (c == null || !(state.getBlock() instanceof ConduitBlock b) || !b.fluid && !b.items()) return out;
        for (EnumFacing d : EnumFacing.values()) {
            if (ConduitSide.of(c, d) != ConduitSide.NONE) {
                IBakedModel m = PORTS.get(port(b.items(), d).toString());
                if (m != null) out.add(m);
            }
        }
        return out;
    }

    @SubscribeEvent
    public static void onBlockColors(ColorHandlerEvent.Block event) {
        event.getBlockColors().registerBlockColorHandler((state, world, pos, tint) -> camo(world, pos) != null ? camoColor(world, pos, tint)
                        : !full(world, pos) ? 0xFFFFFF : state.getBlock() instanceof ItemPipeBlock ? 0xFFC040 : 0x6FA8FF,
                java.util.stream.Stream.concat(TransportRegistry.PIPES.values().stream(), TransportRegistry.ITEM_PIPES.values().stream())
                        .map(b -> b.get()).toArray(Block[]::new));
        event.getBlockColors().registerBlockColorHandler((state, world, pos, tint) -> camo(world, pos) != null ? camoColor(world, pos, tint) : full(world, pos) ? 0xFFFFFF : 0x707070,
                TransportRegistry.CABLES.values().stream().map(b -> b.get()).toArray(Block[]::new));
    }

    private static boolean full(@Nullable IBlockAccess world, @Nullable BlockPos pos) {
        return world != null && pos != null && world.getTileEntity(pos) instanceof ConduitBlockEntity c && c.full();
    }

    @Nullable
    private static IBlockState camo(@Nullable IBlockAccess world, @Nullable BlockPos pos) {
        return world != null && pos != null && world.getTileEntity(pos) instanceof ConduitBlockEntity c ? c.camo() : null;
    }

    private static int camoColor(IBlockAccess world, BlockPos pos, int tint) {
        return Minecraft.getMinecraft().getBlockColors().colorMultiplier(camo(world, pos), world, pos, tint);
    }

    private static IBakedModel look(IBlockState camo) {
        return Minecraft.getMinecraft().getBlockRendererDispatcher().getModelForState(camo);
    }

    record Part(Rule when, ResourceLocation model, int x, int y, int dy) {}

    private final List<Part> parts;

    CableModel(List<Part> parts) {
        this.parts = parts;
    }

    @Override
    public Collection<ResourceLocation> getDependencies() {
        Set<ResourceLocation> models = new LinkedHashSet<>();
        for (Part p : parts) models.add(p.model());
        return models;
    }

    @Override
    public Collection<ResourceLocation> getTextures() {
        Set<ResourceLocation> tex = new LinkedHashSet<>();
        for (ResourceLocation m : getDependencies()) tex.addAll(ModelLoaderRegistry.getModelOrMissing(m).getTextures());
        return tex;
    }

    @Override
    public IBakedModel bake(IModelState state, VertexFormat format, Function<ResourceLocation, TextureAtlasSprite> spriteGetter) {
        Rule[] rules = new Rule[parts.size()];
        IBakedModel[] models = new IBakedModel[parts.size()];
        for (int i = 0; i < parts.size(); i++) {
            Part p = parts.get(i);
            rules[i] = p.when();
            ModelRotation rot = ModelRotation.getModelRotation(p.x(), p.y());
            IModelState st = rot;
            if (p.dy() != 0) {
                Matrix4f m = new Matrix4f();
                m.setIdentity();
                m.setTranslation(new Vector3f(0, p.dy(), 0));
                st = new TRSRTransformation(m).compose(TRSRTransformation.from(rot));
            }
            models[i] = ModelLoaderRegistry.getModelOrMissing(p.model()).bake(st, format, spriteGetter);
        }
        return new Baked(rules, models);
    }

    static final class Baked implements IBakedModel {
        private final Rule[] rules;
        private final IBakedModel[] models;
        private final IBakedModel first;
        private final Map<Long, IBakedModel[]> selected = new ConcurrentHashMap<>();

        Baked(Rule[] rules, IBakedModel[] models) {
            this.rules = rules;
            this.models = models;
            this.first = models[0];
        }

        private IBakedModel[] select(IBlockState state, ModelData data) {
            Integer c = data.get(ConduitBlockEntity.CONN);
            int conn = c == null ? 0 : c;
            int mount = state.getPropertyKeys().contains(CableBlock.MOUNT) ? state.getValue(CableBlock.MOUNT).ordinal() + 1 : 0;
            Integer post = data.get(ConduitBlockEntity.POST);
            long key = (conn | mount << 12) & 0xFFFFFFFFL | (post == null ? 0L : (long) post << 32);
            IBakedModel[] hit = selected.get(key);
            if (hit != null) return hit;
            List<IBakedModel> out = new ArrayList<>();
            for (int i = 0; i < rules.length; i++) if (rules[i].test(state, key)) out.add(models[i]);
            hit = out.toArray(new IBakedModel[0]);
            selected.put(key, hit);
            return hit;
        }

        /** the conduit's own parts draw in its block layer; a camo block draws in the camo's layers (ConduitBlock renders in all) */
        private static boolean ownLayer(IBlockState state, @Nullable BlockRenderLayer layer) {
            return layer == null || layer == state.getBlock().getRenderLayer();
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable IBlockState state, @Nullable EnumFacing side, long rand) {
            if (state == null) return Collections.emptyList();
            ModelData data = ModelData.of(state);
            BlockRenderLayer layer = MinecraftForgeClient.getRenderLayer();
            IBlockState camo = data.get(ConduitBlockEntity.CAMO);
            List<BakedQuad> out = new ArrayList<>();
            if (camo != null) {
                if (layer == null || camo.getBlock().canRenderInLayer(camo, layer)) out.addAll(look(camo).getQuads(camo, side, rand));
                if (!(camo.getBlock() instanceof ConduitFrameBlock)) {
                    if (ownLayer(state, layer)) for (IBakedModel p : ports(state, data)) out.addAll(p.getQuads(state, side, rand));
                    return out;
                }
            }
            if (!ownLayer(state, layer)) return out;
            for (IBakedModel m : select(state, data)) out.addAll(m.getQuads(state, side, rand));
            return out;
        }

        @Override public boolean isAmbientOcclusion() { return first.isAmbientOcclusion(); }
        @Override public boolean isAmbientOcclusion(IBlockState state) {
            IBlockState camo = ModelData.of(state).get(ConduitBlockEntity.CAMO);
            if (camo != null && !(camo.getBlock() instanceof ConduitFrameBlock)) return look(camo).isAmbientOcclusion(camo);
            return first.isAmbientOcclusion(state);
        }
        @Override public boolean isGui3d() { return first.isGui3d(); }
        @Override public boolean isBuiltInRenderer() { return false; }
        @Override public TextureAtlasSprite getParticleTexture() { return first.getParticleTexture(); }
        @SuppressWarnings("deprecation")
        @Override public ItemCameraTransforms getItemCameraTransforms() { return first.getItemCameraTransforms(); }
        @Override public ItemOverrideList getOverrides() { return first.getOverrides(); }
    }

    interface Rule {
        boolean test(IBlockState state, long conn);

        static Rule parse(JsonObject o) {
            if (o.has("OR")) {
                Rule[] any = list(JsonUtils.getJsonArray(o, "OR"));
                return (s, c) -> {
                    for (Rule r : any) if (r.test(s, c)) return true;
                    return false;
                };
            }
            if (o.has("AND")) {
                Rule[] all = list(JsonUtils.getJsonArray(o, "AND"));
                return (s, c) -> {
                    for (Rule r : all) if (!r.test(s, c)) return false;
                    return true;
                };
            }
            List<String> keys = new ArrayList<>();
            List<Set<String>> values = new ArrayList<>();
            for (Map.Entry<String, JsonElement> e : o.entrySet()) {
                keys.add(e.getKey());
                values.add(Set.of(e.getValue().getAsString().split("\\|")));
            }
            return (s, c) -> {
                for (int i = 0; i < keys.size(); i++) {
                    String key = keys.get(i);
                    if (key.equals("post")) {
                        if (!values.get(i).contains(Long.toString(c >>> 32))) return false;
                        continue;
                    }
                    int shift = key.startsWith("plain_") ? ConduitBlockEntity.PLAIN_SHIFT : key.startsWith("hold_") ? ConduitBlockEntity.HOLD_SHIFT : -1;
                    if (shift >= 0) {
                        EnumFacing pd = EnumFacing.byName(key.substring(key.indexOf('_') + 1));
                        if (!values.get(i).contains((c >>> (shift + pd.ordinal()) & 1) == 1 ? "1" : "0")) return false;
                        continue;
                    }
                    EnumFacing side = EnumFacing.byName(key);
                    if (side != null) {
                        if (!values.get(i).contains(ConduitSide.of((int) c, side).getSerializedName())) return false;
                        continue;
                    }
                    IProperty<?> p = s.getBlock().getBlockState().getProperty(key);
                    if (p == null || !values.get(i).contains(name(s, p))) return false;
                }
                return true;
            };
        }

        private static Rule[] list(JsonArray a) {
            Rule[] out = new Rule[a.size()];
            for (int i = 0; i < out.length; i++) out[i] = parse(a.get(i).getAsJsonObject());
            return out;
        }

        private static <T extends Comparable<T>> String name(IBlockState s, IProperty<T> p) {
            return p.getName(s.getValue(p));
        }
    }

    /** accepts every model json of ours that names the "nuclearsq:cable" loader */
    static final class Loader implements ICustomModelLoader {
        static final Loader INSTANCE = new Loader();
        private IResourceManager resources;
        private final Map<ResourceLocation, JsonObject> cache = new HashMap<>();

        @Override
        public void onResourceManagerReload(IResourceManager manager) {
            resources = manager;
            cache.clear();
        }

        @Nullable
        private JsonObject json(ResourceLocation rl) {
            if (!NuclearSQ.MODID.equals(rl.getNamespace()) || rl instanceof ModelResourceLocation) return null;
            return cache.computeIfAbsent(rl, k -> {
                IResourceManager rm = resources != null ? resources : Minecraft.getMinecraft().getResourceManager();
                try (IResource r = rm.getResource(new ResourceLocation(k.getNamespace(), (k.getPath().startsWith("models/") ? "" : "models/") + k.getPath() + ".json"));
                     Reader in = new InputStreamReader(r.getInputStream(), StandardCharsets.UTF_8)) {
                    JsonObject o = new JsonParser().parse(in).getAsJsonObject();
                    return LOADER.toString().equals(JsonUtils.getString(o, "loader", "")) ? o : new JsonObject();
                } catch (Exception e) {
                    return new JsonObject();
                }
            });
        }

        @Override
        public boolean accepts(ResourceLocation rl) {
            JsonObject o = json(rl);
            return o != null && o.has("parts");
        }

        @Override
        public IModel loadModel(ResourceLocation rl) {
            JsonObject json = json(rl);
            List<Part> parts = new ArrayList<>();
            for (JsonElement e : JsonUtils.getJsonArray(json, "parts")) {
                JsonObject p = e.getAsJsonObject();
                JsonObject apply = JsonUtils.getJsonObject(p, "apply");
                Rule when = p.has("when") ? Rule.parse(JsonUtils.getJsonObject(p, "when")) : (s, c) -> true;
                parts.add(new Part(when, new ResourceLocation(JsonUtils.getString(apply, "model")),
                        JsonUtils.getInt(apply, "x", 0), JsonUtils.getInt(apply, "y", 0), JsonUtils.getInt(apply, "dy", 0)));
            }
            if (parts.isEmpty()) throw new JsonParseException("Kabelmodell ohne Teile");
            return new CableModel(parts);
        }
    }
}
