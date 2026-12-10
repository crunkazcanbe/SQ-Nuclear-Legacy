package com.sqc.nuclearsq.storage;

import java.util.ArrayList;
import java.util.List;

import com.sqc.nuclearsq.machine.big.BigMachineBlockEntity;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTBase;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;

public class StorageMonitorBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity {
    /** 1.12 loads tile entities with an empty constructor */
    public StorageMonitorBlockEntity() { this(BlockPos.ORIGIN, null); }

    public static final int PERIOD = 20;
    public static final int SORT = 0, PAGE = 1, HIDE = 2, WARN = 3;
    private static final int[] PAGE_TICKS = {100, 200, 600};
    private static final float[] WARN_FROM = {0.9f, 0.8f, 2f};

    public record Row(BlockPos pos, String machine, boolean online, long used, long capacity, int drives, int slots, int priority,
                      int types, int typeCapacity) {
        public float frac() {
            return capacity <= 0 ? 0 : Math.min(1f, used / (float) capacity);
        }
    }

    private List<Row> rows = List.of();
    private final int[] settings = new int[4];
    private NBTTagCompound lastSync = new NBTTagCompound();

    public StorageMonitorBlockEntity(BlockPos pos, IBlockState state) {
        super(StorageRegistry.MONITOR_BE.get(), pos, state);
    }

    public List<Row> rows() {
        return rows;
    }

    public int setting(int kind) {
        return settings[kind];
    }

    public int pageTicks() {
        return PAGE_TICKS[settings[PAGE]];
    }

    public float warnFrom() {
        return WARN_FROM[settings[WARN]];
    }

    public List<Row> sorted(boolean all) {
        List<Row> out = new ArrayList<>();
        for (Row r : rows) if (all || settings[HIDE] == 0 || r.online()) out.add(r);
        if (settings[SORT] == 1) out.sort(java.util.Comparator.comparingDouble((Row r) -> -r.frac()));
        else if (settings[SORT] == 2) out.sort(java.util.Comparator.comparingDouble((Row r) -> r.pos().distanceSq(pos)));
        return out;
    }

    public boolean apply(int button) {
        int kind = button / 4, value = button % 4;
        int[] max = {3, 3, 2, 3};
        if (kind < 0 || kind >= settings.length || value >= max[kind] || world == null) return false;
        if (settings[kind] != value) {
            settings[kind] = value;
            markDirty();
            world.notifyBlockUpdate(pos, getBlockState(), getBlockState(), 2);
        }
        return true;
    }

    public int types() {
        int n = 0;
        for (Row r : rows) n += r.types();
        return n;
    }

    public int typeCapacity() {
        int n = 0;
        for (Row r : rows) n += r.typeCapacity();
        return n;
    }

    public long used() {
        long n = 0;
        for (Row r : rows) n += r.used();
        return n;
    }

    public long capacity() {
        long n = 0;
        for (Row r : rows) n += r.capacity();
        return n;
    }

    public int online() {
        int n = 0;
        for (Row r : rows) if (r.online()) n++;
        return n;
    }

    public int comparator() {
        long cap = capacity(), used = used();
        if (cap <= 0 || used <= 0) return 0;
        return Math.max(1, (int) Math.min(15, used * 15 / cap));
    }

    public void serverTick() {
        if (world == null || world.getTotalWorldTime() % PERIOD != 0) return;
        StorageMonitorBlock.Layout l = StorageMonitorBlock.layout(world, pos);
        List<Row> now = new ArrayList<>();
        if (l.origin().equals(pos)) {
            for (BigMachineBlockEntity be : StorageNet.racks(world, l.cells())) {
                ServerRack r = be.rack();
                ServerRack.Space sp = r.space();
                now.add(new Row(be.getPos(), be.machine().id, r.online(), sp.used(), sp.capacity(), sp.drives(), r.slots(), r.priority(),
                        sp.types(), sp.typeCapacity()));
            }
        }
        int oldCmp = comparator();
        rows = now;
        NBTTagCompound tag = new NBTTagCompound();
        write(tag);
        if (tag.equals(lastSync)) return;
        lastSync = tag;
        markDirty();
        world.notifyBlockUpdate(pos, getBlockState(), getBlockState(), 2);
        if (oldCmp != comparator()) {
            for (BlockPos p : l.cells()) world.updateComparatorOutputLevel(p, getBlockState().getBlock());
        }
    }

    private void write(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        for (Row r : rows) {
            NBTTagCompound c = new NBTTagCompound();
            c.setLong("pos", r.pos().toLong());
            c.setString("machine", r.machine());
            c.setBoolean("online", r.online());
            c.setLong("used", r.used());
            c.setLong("capacity", r.capacity());
            c.setInteger("drives", r.drives());
            c.setInteger("slots", r.slots());
            c.setInteger("priority", r.priority());
            c.setInteger("types", r.types());
            c.setInteger("typeCap", r.typeCapacity());
            list.appendTag(c);
        }
        tag.setTag("racks", list);
    }

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        write(tag);
        tag.setIntArray("settings", settings);
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        List<Row> out = new ArrayList<>();
        for (net.minecraft.nbt.NBTBase e : tag.getTagList("racks", net.minecraftforge.common.util.Constants.NBT.TAG_COMPOUND)) {
            NBTTagCompound c = (NBTTagCompound) e;
            out.add(new Row(BlockPos.fromLong(c.getLong("pos")), c.getString("machine"), c.getBoolean("online"), c.getLong("used"),
                    c.getLong("capacity"), c.getInteger("drives"), c.getInteger("slots"), c.getInteger("priority"),
                    c.getInteger("types"), c.getInteger("typeCap")));
        }
        rows = out;
        int[] s = tag.getIntArray("settings");
        for (int i = 0; i < settings.length; i++) settings[i] = i < s.length ? Math.max(0, s[i]) : 0;
    }

    @Override
    public NBTTagCompound getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public net.minecraft.network.play.server.SPacketUpdateTileEntity getUpdatePacket() {
        return new net.minecraft.network.play.server.SPacketUpdateTileEntity(this.pos, 0, this.getUpdateTag());
    }
}
