package com.sqc.nuclearsq.compat;

import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;

import java.util.function.BiFunction;
import java.util.function.Supplier;

/**
 * 1.21 SavedData on 1.12: the data class extends this; a {@link Slot} (WorldSavedData with the String constructor
 * MapStorage needs) holds it in the dimension's data folder. {@code level.getDataStorage().computeIfAbsent(FACTORY, KEY)}
 * becomes {@code SqSavedData.storage(level).computeIfAbsent(FACTORY, KEY)}.
 */
public abstract class SqSavedData {
    private Slot slot;
    private boolean dirty;

    public abstract NBTTagCompound save(NBTTagCompound tag, HolderLookup.Provider registries);
    public void setDirty() { setDirty(true); }
    public void setDirty(boolean d) { dirty = d; if (d && slot != null) slot.markDirty(); }
    public boolean isDirty() { return dirty; }

    public static final class Factory<T extends SqSavedData> {
        final Supplier<T> create; final BiFunction<NBTTagCompound, HolderLookup.Provider, T> load;
        public Factory(Supplier<T> create, BiFunction<NBTTagCompound, HolderLookup.Provider, T> load, Object fixer) { this.create = create; this.load = load; }
    }

    public static final class Storage {
        private final World world;
        Storage(World w) { world = w; }
        @SuppressWarnings("unchecked")
        public <T extends SqSavedData> T computeIfAbsent(Factory<T> f, String key) {
            MapStorage ms = world.getPerWorldStorage();
            Slot s = (Slot) ms.getOrLoadData(Slot.class, key);
            if (s == null) { s = new Slot(key); ms.setData(key, s); }
            if (s.data == null) {
                s.data = s.pending != null ? f.load.apply(s.pending, null) : f.create.get();
                s.pending = null;
                s.data.slot = s;
            }
            return (T) s.data;
        }
        @SuppressWarnings("unchecked")
        public <T extends SqSavedData> T get(Factory<T> f, String key) {
            Slot s = (Slot) world.getPerWorldStorage().getOrLoadData(Slot.class, key);
            return s == null ? null : computeIfAbsent(f, key);
        }
    }
    public static Storage storage(World w) { return new Storage(w); }

    public static final class Slot extends WorldSavedData {
        SqSavedData data; NBTTagCompound pending;
        public Slot(String name) { super(name); }
        @Override public void readFromNBT(NBTTagCompound tag) { pending = tag; }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) { return data == null ? (pending != null ? pending : tag) : data.save(tag, null); }
        @Override public boolean isDirty() { return super.isDirty() || data != null && data.dirty; }
        @Override public void setDirty(boolean d) { super.setDirty(d); if (!d && data != null) data.dirty = false; }
    }
}
