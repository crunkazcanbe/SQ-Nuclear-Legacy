package com.sqc.nuclearsq.data;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.data.ControlWallBlockEntity.Line;
import com.sqc.nuclearsq.data.ControlWallBlockEntity.Tile;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import com.sqc.nuclearsq.compat.NbtUtils;
import net.minecraft.nbt.NBTBase;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;

public class DataMultiBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity {
    /** 1.12 loads tile entities with an empty constructor */
    public DataMultiBlockEntity() { this(BlockPos.ORIGIN, null); }

    public static final int ROWS = 4, PERIOD = 10;
    private static final int NET_PERIODS = 10;

    @Nullable
    private BlockPos source;
    private final String[] keys = new String[ROWS];
    @Nullable
    private Tile tile;
    @Nullable
    private List<BlockPos> netPorts;
    private int netAge;

    public DataMultiBlockEntity(BlockPos pos, IBlockState state) {
        super(DataRegistry.MULTI_BE.get(), pos, state);
        Arrays.fill(keys, "");
    }

    @Nullable public Tile tile() { return tile; }
    @Nullable public BlockPos source() { return source; }
    public String key(int row) { return keys[row]; }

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
        if (world != null) update(scanNet());
    }

    private void update(List<DataSource> net) {
        DataSource s = null;
        for (DataSource c : net) if (c.pos().equals(source)) s = c;
        if (s == null && source == null && !net.isEmpty()) {
            s = net.get(0);
            source = s.pos();
        }
        Tile now = null;
        if (s != null) {
            List<DataValue> first = s.display(ROWS);
            List<Line> lines = new ArrayList<>();
            for (int i = 0; i < ROWS; i++) {
                DataValue v = s.value(keys[i]);
                if (v == null && i < first.size()) {
                    v = first.get(i);
                    keys[i] = v.key();
                }
                lines.add(v == null ? new Line(new com.sqc.nuclearsq.compat.gui.SqText.Literal(""), "", 0, false) : new Line(v.label(), v.text(), v.frac(), v.max() > 0));
            }
            now = new Tile(s.pos(), s.name(), s.state(), s.stateText(), lines);
        }
        if (Objects.equals(now, tile)) return;
        tile = now;
        markDirty();
        world.notifyBlockUpdate(pos, getBlockState(), getBlockState(), 2);
    }

    public void cycleSource(int dir) {
        if (world == null) return;
        List<DataSource> net = scanNet();
        if (net.isEmpty()) return;
        int si = 0;
        for (int i = 0; i < net.size(); i++) if (net.get(i).pos().equals(source)) si = i;
        source = net.get(Math.floorMod(si + dir, net.size())).pos();
        Arrays.fill(keys, "");
        update(net);
    }

    public void cycleKey(int row, int dir) {
        if (world == null) return;
        List<DataSource> net = scanNet();
        for (DataSource s : net) {
            List<DataValue> values = s.pos().equals(source) ? DataDisplay.order(s) : List.of();
            if (values.isEmpty()) continue;
            int vi = 0;
            for (int i = 0; i < values.size(); i++) if (values.get(i).key().equals(keys[row])) vi = i;
            keys[row] = values.get(Math.floorMod(vi + dir, values.size())).key();
        }
        update(net);
    }

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (source != null) tag.setTag("source", NbtUtils.writeBlockPos(source));
        for (int i = 0; i < ROWS; i++) tag.setString("key" + i, keys[i]);
        tag.setTag("tile", ControlWallBlockEntity.writeTiles(tile == null ? List.of() : List.of(tile), registries));
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        source = NbtUtils.readBlockPos(tag, "source").orElse(null);
        for (int i = 0; i < ROWS; i++) keys[i] = tag.getString("key" + i);
        NBTTagList list = tag.getTagList("tile", net.minecraftforge.common.util.Constants.NBT.TAG_COMPOUND);
        tile = list.isEmpty() ? null : ControlWallBlockEntity.readTiles(list, registries).get(0);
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
