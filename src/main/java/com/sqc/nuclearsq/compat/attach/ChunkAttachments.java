package com.sqc.nuclearsq.compat.attach;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.compat.dfu.NbtOps;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.event.world.ChunkDataEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;

/** chunk.getData(TYPE) & co on 1.12: values kept per Chunk, saved in the chunk NBT ("sqc_attach") via ChunkDataEvent */
@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class ChunkAttachments {
    private ChunkAttachments() {}
    private static final String ROOT = "sqc_attach";
    private static final Map<Chunk, Map<AttachmentType<?>, Object>> DATA = new WeakHashMap<>();

    private static synchronized Map<AttachmentType<?>, Object> map(Chunk c, boolean create) {
        Map<AttachmentType<?>, Object> m = DATA.get(c);
        if (m == null && create) DATA.put(c, m = new HashMap<>());
        return m;
    }

    @SuppressWarnings("unchecked")
    public static <T> T get(Chunk c, Supplier<? extends AttachmentType<T>> s) {
        AttachmentType<T> t = s.get();
        Map<AttachmentType<?>, Object> m = map(c, true);
        Object v = m.get(t);
        if (v == null) { v = t.def.get(); m.put(t, v); c.markDirty(); }
        return (T) v;
    }
    public static boolean has(Chunk c, Supplier<? extends AttachmentType<?>> s) { Map<AttachmentType<?>, Object> m = map(c, false); return m != null && m.containsKey(s.get()); }
    public static <T> T getExisting(Chunk c, Supplier<? extends AttachmentType<T>> s) { return has(c, s) ? get(c, s) : null; }
    @SuppressWarnings("unchecked")
    public static <T> T set(Chunk c, Supplier<? extends AttachmentType<T>> s, T v) { c.markDirty(); return (T) map(c, true).put(s.get(), v); }
    @SuppressWarnings("unchecked")
    public static <T> T remove(Chunk c, Supplier<? extends AttachmentType<T>> s) { Map<AttachmentType<?>, Object> m = map(c, false); c.markDirty(); return m == null ? null : (T) m.remove(s.get()); }

    @SubscribeEvent
    public static void load(ChunkDataEvent.Load e) {
        NBTTagCompound root = e.getData().getCompoundTag(ROOT);
        if (root.isEmpty()) return;
        Map<AttachmentType<?>, Object> m = map(e.getChunk(), true);
        for (AttachmentType<?> t : Attachments.TYPES) {
            if (t.key == null || !root.hasKey(t.key)) continue;
            Object v = decode(t, root.getTag(t.key));
            if (v != null) m.put(t, v);
        }
    }

    @SubscribeEvent
    public static void save(ChunkDataEvent.Save e) {
        Map<AttachmentType<?>, Object> m = map(e.getChunk(), false);
        if (m == null || m.isEmpty()) return;
        NBTTagCompound root = new NBTTagCompound();
        for (Map.Entry<AttachmentType<?>, Object> en : m.entrySet()) {
            NBTBase b = encode(en.getKey(), en.getValue());
            if (b != null && en.getKey().key != null) root.setTag(en.getKey().key, b);
        }
        e.getData().setTag(ROOT, root);
    }

    @SuppressWarnings("unchecked")
    private static <T> T decode(AttachmentType<T> t, NBTBase tag) {
        if (t.nbt != null) return tag instanceof NBTTagCompound ? t.nbt.read(null, (NBTTagCompound) tag, null) : null;
        return t.codec == null ? null : t.codec.parse(NbtOps.INSTANCE, tag).result().orElse(null);
    }
    @SuppressWarnings("unchecked")
    private static <T> NBTBase encode(AttachmentType<T> t, Object v) {
        if (t.nbt != null) return t.nbt.write((T) v, null);
        return t.codec == null ? null : t.codec.encodeStart(NbtOps.INSTANCE, (T) v).result().orElse(null);
    }
}
