package com.sqc.nuclearsq.data;

import java.util.List;
import java.util.Objects;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import com.sqc.nuclearsq.compat.NbtUtils;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;

public class DataInstrumentBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity {
    /** 1.12 loads tile entities with an empty constructor */
    public DataInstrumentBlockEntity() { this(BlockPos.ORIGIN, null); }

    public static final int PERIOD = 10;

    @Nullable
    private BlockPos source;
    private String key = "";
    private boolean linked;
    private ITextComponent name = new com.sqc.nuclearsq.compat.gui.SqText.Literal("");
    private ITextComponent label = new com.sqc.nuclearsq.compat.gui.SqText.Literal("");
    private String text = "";
    private float frac;
    private boolean scaled;
    private int state = DataSource.OFF;

    public DataInstrumentBlockEntity(BlockPos pos, IBlockState state) {
        super(DataRegistry.INSTRUMENT_BE.get(), pos, state);
    }

    public boolean linked() { return linked; }
    public ITextComponent name() { return name; }
    public ITextComponent label() { return label; }
    public String text() { return text; }
    public float frac() { return frac; }
    public boolean scaled() { return scaled; }
    public int state() { return state; }
    @Nullable public BlockPos source() { return source; }
    public String key() { return key; }

    public int comparator() {
        return linked && scaled ? Math.round(frac * 15) : 0;
    }

    private static final int NET_PERIODS = 10;
    @Nullable private List<BlockPos> netPorts;
    private int netAge;

    public void serverTick() {
        if (world == null || world.getTotalWorldTime() % PERIOD != Math.floorMod(pos.toLong(), PERIOD)) return;
        List<DataSource> net = netPorts == null || ++netAge >= NET_PERIODS ? null : DataNet.read(world, netPorts);
        update(net != null ? net : scanNet());
    }

    private List<DataSource> scanNet() {
        netPorts = DataNet.scanPorts(world, pos);
        netAge = 0;
        List<DataSource> net = DataNet.read(world, netPorts);
        return net != null ? net : List.of();
    }

    public void refresh() {
        if (world == null) return;
        update(scanNet());
    }

    private void update(List<DataSource> net) {
        DataSource s = null;
        for (DataSource c : net) if (c.pos().equals(source)) s = c;
        if (s == null && source == null && !net.isEmpty()) {
            s = net.get(0);
            source = s.pos();
        }
        DataValue v = null;
        if (s != null) {
            List<DataValue> values = DataDisplay.order(s);
            v = s.value(key);
            if (v == null && !values.isEmpty()) {
                v = values.get(0);
                key = v.key();
            }
        }
        boolean nowLinked = v != null;
        ITextComponent nowName = s == null ? new com.sqc.nuclearsq.compat.gui.SqText.Literal("") : s.name();
        ITextComponent nowLabel = v == null ? new com.sqc.nuclearsq.compat.gui.SqText.Literal("") : v.label();
        String nowText = v == null ? "" : v.text();
        float nowFrac = v == null ? 0 : v.frac();
        boolean nowScaled = v != null && v.max() > 0;
        int nowState = s == null ? DataSource.OFF : s.state();
        if (nowLinked == linked && nowName.equals(name) && nowLabel.equals(label) && nowText.equals(text)
                && (Math.abs(nowFrac - frac) < 1.0E-5F) && nowScaled == scaled && nowState == state) return;
        int oldCmp = comparator();
        linked = nowLinked;
        name = nowName;
        label = nowLabel;
        text = nowText;
        frac = nowFrac;
        scaled = nowScaled;
        state = nowState;
        markDirty();
        world.notifyBlockUpdate(pos, getBlockState(), getBlockState(), 2);
        if (oldCmp != comparator()) world.updateComparatorOutputLevel(pos, getBlockState().getBlock());
    }

    public void cycle(EntityPlayer player, boolean nextSource) {
        if (world == null) return;
        List<DataSource> net = DataNet.scan(world, pos);
        if (net.isEmpty()) {
            player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.msg.none"), true);
            return;
        }
        int si = 0;
        for (int i = 0; i < net.size(); i++) if (net.get(i).pos().equals(source)) si = i;
        if (nextSource) {
            si = (si + 1) % net.size();
            key = "";
        }
        DataSource s = net.get(si);
        source = s.pos();
        List<DataValue> values = DataDisplay.order(s);
        if (!values.isEmpty()) {
            int vi = -1;
            for (int i = 0; i < values.size(); i++) if (values.get(i).key().equals(key)) vi = i;
            key = values.get(nextSource ? 0 : (vi + 1) % values.size()).key();
        }
        refresh();
        DataValue v = s.value(key);
        player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.msg.instrument", s.name(),
                v == null ? new com.sqc.nuclearsq.compat.gui.SqText.Literal("-") : v.label()), true);
    }

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (source != null) tag.setTag("source", NbtUtils.writeBlockPos(source));
        tag.setString("key", key);
        tag.setBoolean("linked", linked);
        tag.setString("name", ITextComponent.Serializer.componentToJson(name));
        tag.setString("label", ITextComponent.Serializer.componentToJson(label));
        tag.setString("text", text);
        tag.setFloat("frac", frac);
        tag.setBoolean("scaled", scaled);
        tag.setInteger("state", state);
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        source = NbtUtils.readBlockPos(tag, "source").orElse(null);
        key = tag.getString("key");
        linked = tag.getBoolean("linked");
        name = json(tag.getString("name"), registries);
        label = json(tag.getString("label"), registries);
        text = tag.getString("text");
        frac = tag.getFloat("frac");
        scaled = tag.getBoolean("scaled");
        state = tag.getInteger("state");
    }

    static ITextComponent json(String s, HolderLookup.Provider registries) {
        if (s.isEmpty()) return new com.sqc.nuclearsq.compat.gui.SqText.Literal("");
        try {
            return Objects.requireNonNullElse(ITextComponent.Serializer.jsonToComponent(s), new com.sqc.nuclearsq.compat.gui.SqText.Literal(""));
        } catch (RuntimeException e) {
            return new com.sqc.nuclearsq.compat.gui.SqText.Literal("");
        }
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
