package com.sqc.nuclearsq.compat.attach;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.compat.dfu.NbtOps;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;

/**
 * entity.getData(TYPE) / setData / hasData / removeData on 1.12: values live in the entity's own saved NBT
 * (players: the persisted section, which respawn keeps); copyOnDeath types are copied in PlayerEvent.Clone, others reset.
 */
@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class Attachments {
    private Attachments() {}
    private static final String ROOT = "sqc_attach";
    private static final Map<Entity, Map<AttachmentType<?>, Object>> CACHE = new WeakHashMap<>();

    private static NBTTagCompound root(Entity e) {
        NBTTagCompound data = e.getEntityData();
        NBTTagCompound base = e instanceof EntityPlayer ? data.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG) : data;
        if (e instanceof EntityPlayer && !data.hasKey(EntityPlayer.PERSISTED_NBT_TAG)) data.setTag(EntityPlayer.PERSISTED_NBT_TAG, base);
        if (!base.hasKey(ROOT, 10)) base.setTag(ROOT, new NBTTagCompound());
        return base.getCompoundTag(ROOT);
    }

    @SuppressWarnings("unchecked")
    public static <T> T get(Entity e, Supplier<? extends AttachmentType<T>> s) {
        AttachmentType<T> t = s.get();
        Map<AttachmentType<?>, Object> m = CACHE.computeIfAbsent(e, k -> new HashMap<>());
        Object v = m.get(t);
        if (v != null) return (T) v;
        NBTTagCompound r = root(e);
        T val = r.hasKey(t.key) && t.codec != null ? t.codec.parse(NbtOps.INSTANCE, r.getTag(t.key)).result().orElseGet(t.def) : t.def.get();
        m.put(t, val);
        return val;
    }
    public static <T> T getExisting(Entity e, Supplier<? extends AttachmentType<T>> s) { return has(e, s) ? get(e, s) : null; }
    public static <T> java.util.Optional<T> getExistingOpt(Entity e, Supplier<? extends AttachmentType<T>> s) { return java.util.Optional.ofNullable(getExisting(e, s)); }
    public static boolean has(Entity e, Supplier<? extends AttachmentType<?>> s) {
        AttachmentType<?> t = s.get();
        Map<AttachmentType<?>, Object> m = CACHE.get(e);
        return (m != null && m.containsKey(t)) || root(e).hasKey(t.key);
    }
    public static <T> T set(Entity e, Supplier<? extends AttachmentType<T>> s, T value) {
        AttachmentType<T> t = s.get();
        T old = has(e, s) ? get(e, s) : null;
        CACHE.computeIfAbsent(e, k -> new HashMap<>()).put(t, value);
        if (t.codec != null) root(e).setTag(t.key, t.codec.encodeStart(NbtOps.INSTANCE, value).getOrThrow());
        return old;
    }
    public static <T> T remove(Entity e, Supplier<? extends AttachmentType<T>> s) {
        AttachmentType<T> t = s.get();
        T old = has(e, s) ? get(e, s) : null;
        Map<AttachmentType<?>, Object> m = CACHE.get(e);
        if (m != null) m.remove(t);
        root(e).removeTag(t.key);
        return old;
    }

    /** respawn: the persisted section was copied by vanilla; drop the types that must not survive death */
    @SubscribeEvent
    public static void clone(PlayerEvent.Clone ev) {
        NBTTagCompound oldRoot = root(ev.getOriginal()), newRoot = root(ev.getEntityPlayer());
        for (String k : oldRoot.getKeySet()) newRoot.setTag(k, oldRoot.getTag(k).copy());
        if (ev.isWasDeath()) for (AttachmentType<?> t : TYPES) if (!t.copyOnDeath && t.key != null) newRoot.removeTag(t.key);
        CACHE.remove(ev.getEntityPlayer());
    }
    static final java.util.List<AttachmentType<?>> TYPES = new java.util.ArrayList<>();
}
