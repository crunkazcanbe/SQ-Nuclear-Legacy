package com.sqc.nuclearsq.radiation;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.sqc.nuclearsq.compat.dfu.Codec;
import com.sqc.nuclearsq.compat.dfu.RecordCodecBuilder;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import com.sqc.nuclearsq.compat.dfu.NbtOps;
import net.minecraft.world.WorldServer;
import net.minecraft.util.math.Vec3d;

public final class RadiationWorldData extends com.sqc.nuclearsq.compat.SqSavedData {
    static final String KEY = "nuclearsq_radiation";
    private static final com.sqc.nuclearsq.compat.SqSavedData.Factory<RadiationWorldData> FACTORY =
            new com.sqc.nuclearsq.compat.SqSavedData.Factory<>(RadiationWorldData::new, RadiationWorldData::load, null);

    public record Core(Vec3d pos, double strength, long start, long end) {
        static final Codec<Core> CODEC = RecordCodecBuilder.create(i -> i.group(
                com.sqc.nuclearsq.compat.dfu.McCodecs.VEC3.fieldOf("pos").forGetter(Core::pos),
                Codec.DOUBLE.fieldOf("strength").forGetter(Core::strength),
                Codec.LONG.fieldOf("start").forGetter(Core::start),
                Codec.LONG.fieldOf("end").forGetter(Core::end)).apply(i, Core::new));

        public double rateAt(long now) {
            return strength * Math.pow(RadiationValues.DOSE_DECAY, Math.max(0, now - start) / 20.0);
        }
    }

    record Emitter(double svH, long until) {}

    final List<Core> cores = new ArrayList<>();
    final ChunkIndexedPositions fallout = new ChunkIndexedPositions();
    final Contamination.Zones zones = new Contamination.Zones(this);
    final Long2ObjectOpenHashMap<Emitter> emitters = new Long2ObjectOpenHashMap<>();
    final Set<UUID> dosed = new java.util.HashSet<>();

    public static RadiationWorldData get(WorldServer lv) {
        return com.sqc.nuclearsq.compat.SqSavedData.storage(lv).computeIfAbsent(FACTORY, KEY);
    }

    boolean hasSources() {
        return !cores.isEmpty() || !fallout.isEmpty() || !emitters.isEmpty() || zones.size() > 0;
    }

    public List<Core> cores() {
        return java.util.Collections.unmodifiableList(cores);
    }

    public Contamination.Zones zones() {
        return zones;
    }

    public void addCore(Core c) {
        cores.add(c);
        setDirty();
    }

    public void removeCoresAt(Vec3d pos) {
        if (cores.removeIf(c -> c.pos().squareDistanceTo(pos) < 1e-6)) setDirty();
    }

    void pruneCores(long now) {
        if (cores.removeIf(c -> now >= c.end())) setDirty();
    }

    public boolean addFallout(long pos) {
        if (!fallout.add(pos)) return false;
        setDirty();
        return true;
    }

    public boolean removeFallout(long pos) {
        if (!fallout.remove(pos)) return false;
        setDirty();
        return true;
    }

    public boolean hasFallout(long pos) {
        return fallout.contains(pos);
    }

    public int falloutCount() {
        return fallout.size();
    }

    public static RadiationWorldData load(NBTTagCompound tag, HolderLookup.Provider registries) {
        RadiationWorldData d = new RadiationWorldData();
        Core.CODEC.listOf().parse(NbtOps.INSTANCE, tag.getTag("cores")).ifSuccess(d.cores::addAll);
        for (long l : com.sqc.nuclearsq.compat.M12.getLongArray(tag, "fallout")) d.fallout.add(l);
        long[] pos = com.sqc.nuclearsq.compat.M12.getLongArray(tag, "contamination");
        int[] lv = tag.getIntArray("contaminationLevel");
        for (int i = 0; i < pos.length && i < lv.length; i++) d.zones.put(pos[i], Float.intBitsToFloat(lv[i]));
        return d;
    }

    @Override
    public NBTTagCompound save(NBTTagCompound tag, HolderLookup.Provider registries) {
        Core.CODEC.listOf().encodeStart(NbtOps.INSTANCE, cores).ifSuccess(t -> tag.setTag("cores", t));
        com.sqc.nuclearsq.compat.M12.putLongArray(tag, "fallout", fallout.toLongArray());
        long[] pos = zones.positions();
        int[] lv = new int[pos.length];
        for (int i = 0; i < pos.length; i++) lv[i] = Float.floatToIntBits(zones.world.get(pos[i]));
        com.sqc.nuclearsq.compat.M12.putLongArray(tag, "contamination", pos);
        tag.setIntArray("contaminationLevel", lv);
        return tag;
    }
}
