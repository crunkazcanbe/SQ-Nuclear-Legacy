package com.sqc.nuclearsq.data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTBase;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;

public class LogbookBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity {
    /** 1.12 loads tile entities with an empty constructor */
    public LogbookBlockEntity() { this(BlockPos.ORIGIN, null); }

    public static final int PERIOD = 20;
    public static final int MAX_ENTRIES = 500;
    public static final int COOLDOWN = 60;
    public static final int MAX_PER_SCAN = 24;
    private static final int NET_PERIODS = 10;

    private record Seen(int state, ITextComponent text, ITextComponent name, long loggedAt) {}

    private final List<LogEntry> entries = new ArrayList<>();
    private long nextSeq = 1;
    private final Map<BlockPos, Seen> seen = new HashMap<>();
    private boolean initialized;
    @Nullable private List<BlockPos> netPorts;
    private int netAge;

    public LogbookBlockEntity(BlockPos pos, IBlockState state) {
        super(DataRegistry.LOGBOOK_BE.get(), pos, state);
    }

    public List<LogEntry> entries() {
        return entries;
    }

    public long nextSeq() {
        return nextSeq;
    }

    public List<LogEntry> since(long from) {
        List<LogEntry> out = new ArrayList<>();
        for (LogEntry e : entries) if (e.seq() >= from) out.add(e);
        return out;
    }

    public void serverTick() {
        if (world == null || world.getTotalWorldTime() % PERIOD != Math.floorMod(pos.toLong(), PERIOD)) return;
        if (!LogbookBlock.layout(world, pos).origin().equals(pos)) return;
        scan();
    }

    public void scan() {
        if (world == null || world.isRemote) return;
        List<DataSource> net = netPorts == null || ++netAge >= NET_PERIODS ? null : DataNet.read(world, netPorts);
        boolean full = net == null;
        boolean complete = true;
        if (full) {
            List<BlockPos> cells = LogbookBlock.layout(world, pos).cells();
            DataNet.Result r = DataNet.scanChecked(world, cells);
            netPorts = DataNet.scanPorts(world, cells);
            netAge = 0;
            net = r.sources();
            complete = !r.incomplete();
        }
        long now = world.getTotalWorldTime();
        int added = 0;
        java.util.Set<BlockPos> present = new java.util.HashSet<>();
        for (DataSource s : net) present.add(s.pos());
        for (DataSource s : net) {
            if (added >= MAX_PER_SCAN) break;
            if (observe(s, now)) added++;
        }
        if (full && complete) {
            for (var it = seen.entrySet().iterator(); it.hasNext() && added < MAX_PER_SCAN; ) {
                var e = it.next();
                if (present.contains(e.getKey())) continue;
                it.remove();
                add(LogEntry.INFO, new com.sqc.nuclearsq.compat.gui.SqText.Translatable("logbook.nuclearsq.lost", e.getValue().name()));
                added++;
            }
        }
        if (!initialized) {
            initialized = true;
            add(LogEntry.INFO, new com.sqc.nuclearsq.compat.gui.SqText.Translatable("logbook.nuclearsq.start", net.size()));
            added++;
        }
        if (added > 0) markDirty();
    }

    private boolean observe(DataSource s, long now) {
        int state = s.state();
        ITextComponent text = s.stateText();
        ITextComponent name = s.name();
        Seen prev = seen.get(s.pos());
        if (prev == null) {
            seen.put(s.pos(), new Seen(state, text, name, now));
            if (state == DataSource.WARN || state == DataSource.ALARM) {
                add(severity(state), new com.sqc.nuclearsq.compat.gui.SqText.Translatable("logbook.nuclearsq.state", name, text));
                return true;
            }
            if (initialized) {
                add(LogEntry.INFO, new com.sqc.nuclearsq.compat.gui.SqText.Translatable("logbook.nuclearsq.linked", name));
                return true;
            }
            return false;
        }
        boolean raised = state == DataSource.WARN || state == DataSource.ALARM;
        boolean wasRaised = prev.state == DataSource.WARN || prev.state == DataSource.ALARM;
        boolean changed = raised ? state != prev.state || !text.equals(prev.text) : state != prev.state;
        if (!changed) {
            if (!name.equals(prev.name)) seen.put(s.pos(), new Seen(prev.state, prev.text, name, prev.loggedAt));
            return false;
        }
        if (now - prev.loggedAt < COOLDOWN) return false;
        seen.put(s.pos(), new Seen(state, text, name, now));
        if (raised) add(severity(state), new com.sqc.nuclearsq.compat.gui.SqText.Translatable("logbook.nuclearsq.state", name, text));
        else if (wasRaised) add(LogEntry.CLEAR, new com.sqc.nuclearsq.compat.gui.SqText.Translatable("logbook.nuclearsq.clear", name, text));
        else add(LogEntry.INFO, new com.sqc.nuclearsq.compat.gui.SqText.Translatable("logbook.nuclearsq.state", name, text));
        return true;
    }

    private static int severity(int state) {
        return state == DataSource.ALARM ? LogEntry.ALARM : LogEntry.WARN;
    }

    public void add(int severity, ITextComponent text) {
        if (world == null) return;
        entries.add(new LogEntry(nextSeq++, world.getWorldTime(), System.currentTimeMillis(), severity, text));
        while (entries.size() > MAX_ENTRIES) entries.remove(0);
        markDirty();
        world.notifyBlockUpdate(pos, getBlockState(), getBlockState(), 2);
    }

    public void clear() {
        entries.clear();
        markDirty();
        if (world != null) world.notifyBlockUpdate(pos, getBlockState(), getBlockState(), 2);
    }

    public static final int SHOWN = 40;
    public static final int TEXT_SIZES = 5, DEFAULT_TEXT_SIZE = 1;
    private int textSize = DEFAULT_TEXT_SIZE;

    public int textSize() {
        return textSize;
    }

    public int nextTextSize() {
        textSize = (textSize + 1) % TEXT_SIZES;
        markDirty();
        if (world != null) world.notifyBlockUpdate(pos, getBlockState(), getBlockState(), 2);
        return textSize;
    }

    @Override
    public NBTTagCompound getUpdateTag(HolderLookup.Provider registries) {
        NBTTagCompound tag = new NBTTagCompound();
        NBTTagList list = new NBTTagList();
        for (LogEntry e : entries.subList(Math.max(0, entries.size() - SHOWN), entries.size())) list.appendTag(e.save(registries));
        tag.setTag("entries", list);
        tag.setLong("next", nextSeq);
        tag.setInteger("size", textSize);
        return tag;
    }

    @Override
    public net.minecraft.network.play.server.SPacketUpdateTileEntity getUpdatePacket() {
        return com.sqc.nuclearsq.compat.M12.create(this);
    }

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        NBTTagList list = new NBTTagList();
        for (LogEntry e : entries) list.appendTag(e.save(registries));
        tag.setTag("entries", list);
        tag.setLong("next", nextSeq);
        tag.setInteger("size", textSize);
        tag.setBoolean("init", initialized);
        NBTTagList known = new NBTTagList();
        for (var e : seen.entrySet()) {
            NBTTagCompound t = new NBTTagCompound();
            t.setLong("pos", e.getKey().toLong());
            t.setInteger("state", e.getValue().state);
            t.setString("text", ITextComponent.Serializer.componentToJson(e.getValue().text));
            t.setString("name", ITextComponent.Serializer.componentToJson(e.getValue().name));
            known.appendTag(t);
        }
        tag.setTag("seen", known);
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        entries.clear();
        for (net.minecraft.nbt.NBTBase t : tag.getTagList("entries", net.minecraftforge.common.util.Constants.NBT.TAG_COMPOUND)) entries.add(LogEntry.load((NBTTagCompound) t, registries));
        nextSeq = Math.max(tag.getLong("next"), entries.isEmpty() ? 1 : entries.get(entries.size() - 1).seq() + 1);
        initialized = tag.getBoolean("init");
        textSize = tag.hasKey("size") ? Math.max(0, Math.min(TEXT_SIZES - 1, tag.getInteger("size"))) : DEFAULT_TEXT_SIZE;
        seen.clear();
        for (net.minecraft.nbt.NBTBase t : tag.getTagList("seen", net.minecraftforge.common.util.Constants.NBT.TAG_COMPOUND)) {
            NBTTagCompound c = (NBTTagCompound) t;
            seen.put(BlockPos.fromLong(c.getLong("pos")), new Seen(c.getInteger("state"),
                    DataInstrumentBlockEntity.json(c.getString("text"), registries),
                    DataInstrumentBlockEntity.json(c.getString("name"), registries), Long.MIN_VALUE / 2));
        }
    }
}
