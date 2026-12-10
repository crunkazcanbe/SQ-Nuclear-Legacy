package com.sqc.nuclearsq.gamedata;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.machine.big.BigMachine;
import com.sqc.nuclearsq.multiblock.MultiblockStructure;
import com.sqc.nuclearsq.particle.ParticleClasses;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.CopyOnWriteArrayList;

import javax.annotation.Nullable;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import com.sqc.nuclearsq.compat.net.PacketDistributor;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class GameData {
    private GameData() {}

    public static final String COOLING = "cooling_values.json", PARTICLES = "particle_classes.json", MULTIBLOCKS = "multiblocks";

    private static volatile CoolingValues cooling;
    @Nullable
    private static volatile CoolingValues builtInCooling;
    private static final List<String> ERRORS = new CopyOnWriteArrayList<>();
    private static volatile GameDataPayload diff = GameDataPayload.EMPTY;

    public static CoolingValues cooling() {
        CoolingValues c = cooling;
        if (c == null) cooling = c = builtInCooling();
        return c;
    }

    public static List<String> errors() {
        return List.copyOf(ERRORS);
    }

    record Raw(@Nullable JsonObject cooling, @Nullable JsonObject particles, Map<String, JsonObject> multiblocks, List<String> errors) {}

    /**
     * 1.12 has no datapacks: the original's datapack files are read from config/nuclearsq/data/<path> when present
     * (same paths and format as data/nuclearsq/ in a datapack), else the built-in copies. Called on server start.
     */
    public static void reload(java.io.File configDir) {
        java.io.File root = new java.io.File(configDir, NuclearSQ.MODID + "/data");
        List<String> errors = new ArrayList<>();
        JsonObject c = read(root, COOLING, errors);
        JsonObject p = read(root, PARTICLES, errors);
        Map<String, JsonObject> mb = new TreeMap<>();
        for (String id : new java.util.TreeSet<>(MultiblockStructure.ALL.keySet())) {
            JsonObject o = read(root, MULTIBLOCKS + "/" + id + ".json", errors);
            if (o != null) mb.put(id, o);
        }
        Raw raw = new Raw(c, p, mb, errors);
        ERRORS.clear();
        ERRORS.addAll(raw.errors());
        List<String> errs = new ArrayList<>();
        applyAll(raw.cooling(), raw.particles(), raw.multiblocks(), errs);
        ERRORS.addAll(errs);
        for (String e : ERRORS) NuclearSQ.LOGGER.error("NuclearSQ Datenpaket: {}", e);
        diff = diffOf(raw);
    }

    @Nullable
    private static JsonObject read(java.io.File root, String path, List<String> errors) {
        java.io.File f = new java.io.File(root, path);
        if (!f.isFile()) {
            JsonObject b = builtInJsonOrNull(path);
            if (b == null) errors.add(file(path) + ": fehlt");
            return b;
        }
        try (Reader r = new InputStreamReader(new java.io.FileInputStream(f), StandardCharsets.UTF_8)) {
            return new com.google.gson.JsonParser().parse(r).getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            errors.add(file(path) + " (" + f + "): kein gueltiges JSON: " + e.getMessage());
            return null;
        }
    }

    static String file(String path) {
        return "data/" + NuclearSQ.MODID + "/" + path;
    }

    static void applyAll(@Nullable JsonObject coolingJson, @Nullable JsonObject particlesJson, Map<String, JsonObject> multiblocks,
                         List<String> errors) {
        if (coolingJson != null) applyCooling(coolingJson, errors);
        if (particlesJson != null) {
            try {
                ParticleClasses.set(ParticleClasses.parse(particlesJson));
            } catch (RuntimeException e) {
                errors.add(file(PARTICLES) + ": " + e.getMessage());
            }
        }
        for (MultiblockStructure s : MultiblockStructure.ALL.values()) s.reset();
        for (var e : multiblocks.entrySet()) {
            String name = file(MULTIBLOCKS + "/" + e.getKey() + ".json");
            MultiblockStructure s = MultiblockStructure.ALL.get(e.getKey());
            if (s == null) {
                errors.add(name + ": kein Blockmuster mit dieser ID");
                continue;
            }
            MultiblockStructure.Data data;
            try {
                data = MultiblockStructure.Data.fromJson(e.getValue());
            } catch (RuntimeException ex) {
                errors.add(name + ": " + ex.getMessage());
                continue;
            }
            for (String err : s.override(data, true)) errors.add(name + ": " + err);
        }
    }

    public static boolean applyCooling(JsonObject json, List<String> errors) {
        List<String> local = new ArrayList<>();
        CoolingValues v = CoolingValues.parse(json, local);
        if (v != null) CoolingValues.requireAll(v, local);
        if (!local.isEmpty()) {
            for (String e : local) errors.add(file(COOLING) + ": " + e);
            return false;
        }
        cooling = v;
        for (BigMachine m : BigMachine.values()) m.apply(v);
        return true;
    }

    public static void resetToBuiltIn() {
        CoolingValues v = builtInCooling();
        cooling = v;
        for (BigMachine m : BigMachine.values()) m.apply(v);
        ParticleClasses.set(ParticleClasses.builtIn());
        for (MultiblockStructure s : MultiblockStructure.ALL.values()) s.reset();
    }

    public static CoolingValues builtInCooling() {
        CoolingValues b = builtInCooling;
        if (b != null) return b;
        List<String> errors = new ArrayList<>();
        b = CoolingValues.parse(builtInJson(COOLING), errors);
        if (b == null) throw new IllegalStateException(file(COOLING) + " fehlerhaft: " + String.join("; ", errors));
        builtInCooling = b;
        return b;
    }

    @Nullable
    static JsonObject builtInJsonOrNull(String path) {
        String res = "/" + file(path);
        try (InputStream in = GameData.class.getResourceAsStream(res)) {
            if (in == null) return null;
            return new com.google.gson.JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(res + " nicht lesbar: " + e.getMessage(), e);
        }
    }

    static JsonObject builtInJson(String path) {
        JsonObject o = builtInJsonOrNull(path);
        if (o == null) throw new IllegalStateException(file(path) + " fehlt");
        return o;
    }

    private static GameDataPayload diffOf(Raw raw) {
        Optional<String> c = differs(raw.cooling(), COOLING);
        Optional<String> p = differs(raw.particles(), PARTICLES);
        Map<String, String> mb = new TreeMap<>();
        for (var e : raw.multiblocks().entrySet()) {
            differs(e.getValue(), MULTIBLOCKS + "/" + e.getKey() + ".json").ifPresent(s -> mb.put(e.getKey(), s));
        }
        return new GameDataPayload(c, p, mb);
    }

    private static Optional<String> differs(@Nullable JsonElement loaded, String path) {
        if (loaded == null || loaded.equals(builtInJsonOrNull(path))) return Optional.empty();
        return Optional.of(loaded.toString());
    }

    @SubscribeEvent
    public static void onDatapackSync(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof net.minecraft.entity.player.EntityPlayerMP mp) PacketDistributor.sendToPlayer(mp, diff);
    }

    public static void applyRemote(GameDataPayload p) {
        resetToBuiltIn();
        List<String> errors = new ArrayList<>();
        Map<String, JsonObject> mb = new TreeMap<>();
        p.multiblocks().forEach((k, v) -> mb.put(k, new com.google.gson.JsonParser().parse(v).getAsJsonObject()));
        applyAll(p.cooling().map(s -> new com.google.gson.JsonParser().parse(s).getAsJsonObject()).orElse(null),
                p.particles().map(s -> new com.google.gson.JsonParser().parse(s).getAsJsonObject()).orElse(null), mb, errors);
        for (String e : errors) NuclearSQ.LOGGER.error("NuclearSQ Datenpaket vom Server: {}", e);
    }
}
