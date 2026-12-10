package com.sqc.nuclearsq.compat.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sqc.nuclearsq.NuclearSQ;
import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.statemap.StateMapperBase;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fluids.BlockFluidBase;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * 1.21 blockstate semantics on 1.12: a variant key names only SOME properties (or none: ""), and matches every state
 * that has those values. 1.12 wants the full property string, so each block gets a state mapper that picks the
 * first JSON variant key whose listed values match the state. Runs first; blocks with their own mapper override it.
 */
@Mod.EventBusSubscriber(modid = NuclearSQ.MODID, value = Side.CLIENT)
public final class BlockStateMapping {
    private BlockStateMapping() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void models(ModelRegistryEvent e) {
        for (Block b : ForgeRegistries.BLOCKS) {
            ResourceLocation id = b.getRegistryName();
            if (id == null || !NuclearSQ.MODID.equals(id.getNamespace()) || b instanceof BlockFluidBase) continue;
            if (b.getBlockState().getProperties().isEmpty()) continue;
            JsonObject json = read(id);
            if (json == null || !json.has("variants")) continue;   // multipart / forge format: default mapping works
            List<String> keys = new ArrayList<>(); for (Map.Entry<String, com.google.gson.JsonElement> en : json.getAsJsonObject("variants").entrySet()) keys.add(en.getKey());
            keys.remove("inventory");
            List<Map<String, String>> parsed = new ArrayList<>();
            for (String k : keys) parsed.add(parse(k));
            ModelLoader.setCustomStateMapper(b, new StateMapperBase() {
                @Override
                protected ModelResourceLocation getModelResourceLocation(IBlockState state) {
                    for (int i = 0; i < keys.size(); i++) if (matches(state, parsed.get(i))) return new ModelResourceLocation(id, keys.get(i));
                    return new ModelResourceLocation(id, keys.isEmpty() ? "normal" : keys.get(0));
                }
            });
        }
    }

    private static Map<String, String> parse(String key) {
        Map<String, String> m = new HashMap<>();
        if (key.isEmpty() || key.equals("normal")) return m;
        for (String p : key.split(",")) { int i = p.indexOf('='); if (i > 0) m.put(p.substring(0, i), p.substring(i + 1)); }
        return m;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static boolean matches(IBlockState s, Map<String, String> want) {
        for (Map.Entry<String, String> w : want.entrySet()) {
            IProperty prop = null;
            for (IProperty<?> p : s.getPropertyKeys()) if (p.getName().equals(w.getKey())) prop = p;
            if (prop == null) continue;   // property the 1.12 block doesn't have (e.g. dropped): ignore
            if (!prop.getName(s.getValue(prop)).equals(w.getValue())) return false;
        }
        return true;
    }

    private static JsonObject read(ResourceLocation id) {
        String path = "/assets/" + id.getNamespace() + "/blockstates/" + id.getPath() + ".json";
        try (InputStream in = BlockStateMapping.class.getResourceAsStream(path)) {
            if (in == null) return null;
            return new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception ex) {
            return null;
        }
    }
}
