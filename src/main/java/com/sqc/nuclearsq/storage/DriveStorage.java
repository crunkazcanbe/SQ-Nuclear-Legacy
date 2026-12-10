package com.sqc.nuclearsq.storage;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import com.sqc.nuclearsq.compat.reg.Registries;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTBase;
import com.sqc.nuclearsq.compat.reg.ResourceKey;
import net.minecraft.util.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraft.world.storage.WorldSavedData;

public final class DriveStorage extends com.sqc.nuclearsq.compat.SqSavedData {
    private static final String NAME = "nuclearsq_drives";
    private final Map<UUID, DriveContents> drives = new HashMap<>();
    private final Map<UUID, Seat> seats = new HashMap<>();
    private final Map<String, NBTTagCompound> parked = new HashMap<>();
    private final Map<String, ComponentAssembler> live = new HashMap<>();

    public record Seat(int dim, BlockPos pos, int slot) {}

    public static DriveStorage get(MinecraftServer server) {
        return com.sqc.nuclearsq.compat.SqSavedData.storage(server.getWorld(0)).computeIfAbsent(
                new com.sqc.nuclearsq.compat.SqSavedData.Factory<>(DriveStorage::new, DriveStorage::load, null), NAME);
    }

    public DriveContents contents(UUID id) {
        return drives.computeIfAbsent(id, k -> watch(new DriveContents()));
    }

    @Nullable
    public Seat seat(UUID id) {
        return seats.get(id);
    }

    public void seat(UUID id, Seat seat) {
        if (!seat.equals(seats.put(id, seat))) setDirty();
    }

    public void release(UUID id, Seat seat) {
        if (seats.remove(id, seat)) setDirty();
    }

    public static String assemblerKey(World world, BlockPos pos) {
        return world.provider.getDimension() + "|" + pos.toLong();
    }

    @Nullable
    NBTTagCompound attach(String key, ComponentAssembler a) {
        NBTTagCompound t = parked.remove(key);
        live.put(key, a);
        setDirty();
        return t;
    }

    void detach(String key, ComponentAssembler a, HolderLookup.Provider registries) {
        if (live.get(key) != a) return;
        live.remove(key);
        parked.put(key, a.saveState(registries));
        setDirty();
    }

    void forget(String key, ComponentAssembler a) {
        if (live.get(key) == a) live.remove(key);
        parked.remove(key);
        setDirty();
    }

    public void releaseJob(long job) {
        for (DriveContents c : drives.values()) c.release(job);
    }

    public boolean hasAssemblerState(String key) {
        return parked.containsKey(key) || live.containsKey(key);
    }

    private boolean knownJob(long job) {
        for (ComponentAssembler a : live.values()) if (a.hasJob(job)) return true;
        for (NBTTagCompound t : parked.values()) if (ComponentAssembler.stateHasJob(t, job)) return true;
        return false;
    }

    private DriveContents watch(DriveContents c) {
        c.onChange(this::setDirty);
        return c;
    }

    @Override
    public NBTTagCompound save(NBTTagCompound tag, HolderLookup.Provider registries) {
        NBTTagList list = new NBTTagList();
        drives.forEach((id, c) -> {
            if (c.types() == 0) return;
            NBTTagCompound t = new NBTTagCompound();
            t.setUniqueId("id", id);
            t.setTag("items", c.save(registries));
            t.setTag("reserved", c.saveReserved(registries));
            list.appendTag(t);
        });
        tag.setTag("drives", list);
        NBTTagList seatList = new NBTTagList();
        seats.forEach((id, st) -> {
            NBTTagCompound t = new NBTTagCompound();
            t.setUniqueId("id", id);
            t.setInteger("dim", st.dim());
            t.setLong("pos", st.pos().toLong());
            t.setInteger("slot", st.slot());
            seatList.appendTag(t);
        });
        tag.setTag("seats", seatList);
        NBTTagList asm = new NBTTagList();
        Map<String, NBTTagCompound> all = new HashMap<>(parked);
        live.forEach((k, a) -> all.put(k, a.saveState(registries)));
        all.forEach((k, st) -> {
            NBTTagCompound t = new NBTTagCompound();
            t.setString("key", k);
            t.setTag("state", st);
            asm.appendTag(t);
        });
        tag.setTag("assemblers", asm);
        return tag;
    }

    public static DriveStorage load(NBTTagCompound tag, HolderLookup.Provider registries) {
        DriveStorage s = new DriveStorage();
        for (net.minecraft.nbt.NBTBase e : tag.getTagList("drives", net.minecraftforge.common.util.Constants.NBT.TAG_COMPOUND)) {
            NBTTagCompound t = (NBTTagCompound) e;
            DriveContents c = DriveContents.load(t.getTagList("items", net.minecraftforge.common.util.Constants.NBT.TAG_COMPOUND), registries);
            c.loadReserved(t.getTagList("reserved", net.minecraftforge.common.util.Constants.NBT.TAG_COMPOUND), registries);
            s.drives.put(t.getUniqueId("id"), s.watch(c));
        }
        for (net.minecraft.nbt.NBTBase e : tag.getTagList("assemblers", net.minecraftforge.common.util.Constants.NBT.TAG_COMPOUND)) {
            NBTTagCompound t = (NBTTagCompound) e;
            s.parked.put(t.getString("key"), t.getCompoundTag("state"));
        }
        for (DriveContents c : s.drives.values()) {
            for (long job : c.reservingJobs()) if (!s.knownJob(job)) c.release(job);
        }
        for (net.minecraft.nbt.NBTBase e : tag.getTagList("seats", net.minecraftforge.common.util.Constants.NBT.TAG_COMPOUND)) {
            NBTTagCompound t = (NBTTagCompound) e;
            s.seats.put(t.getUniqueId("id"), new Seat(t.getInteger("dim"), BlockPos.fromLong(t.getLong("pos")), t.getInteger("slot")));
        }
        return s;
    }
}
