package com.sqc.nuclearsq.data;

import java.util.ArrayList;
import java.util.List;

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

public class ControlWallBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity {
    /** 1.12 loads tile entities with an empty constructor */
    public ControlWallBlockEntity() { this(BlockPos.ORIGIN, null); }

    public static final int LINES = 3, PERIOD = 20;

    public record Line(ITextComponent label, String text, float frac, boolean scaled) {}

    public record Tile(BlockPos pos, ITextComponent name, int state, ITextComponent stateText, List<Line> lines) {}

    private List<Tile> tiles = List.of();
    private NBTTagCompound lastSync = new NBTTagCompound();

    public ControlWallBlockEntity(BlockPos pos, IBlockState state) {
        super(DataRegistry.WALL_BE.get(), pos, state);
    }

    public List<Tile> tiles() {
        return tiles;
    }

    public void serverTick() {
        if (world == null || world.getTotalWorldTime() % PERIOD != 0) return;
        ControlWallBlock.Layout l = ControlWallBlock.originCandidate(world, pos) ? ControlWallBlock.layout(world, pos) : null;
        List<Tile> now = new ArrayList<>();
        if (l != null && l.origin().equals(pos)) {
            ComputeNet.Status c = ComputeNet.status(world, l.cells(), l.origin());
            if (!c.served()) now.add(ComputeNet.tile(pos, c));
            else {
                DataNet.Result r = DataNet.scanChecked(world, l.cells());
                if (r.capped()) now.add(DataNet.capTile(pos));
                for (DataSource s : r.sources()) now.add(tile(s, LINES));
            }
        }
        tiles = now;
        NBTTagCompound tag = new NBTTagCompound();
        write(tag, null);
        if (tag.equals(lastSync)) return;
        lastSync = tag;
        markDirty();
        world.notifyBlockUpdate(pos, getBlockState(), getBlockState(), 2);
    }

    public static Tile tile(DataSource s, int max) {
        List<Line> lines = new ArrayList<>();
        for (DataValue v : s.display(max)) lines.add(new Line(v.label(), v.text(), v.frac(), v.max() > 0));
        return new Tile(s.pos(), s.name(), s.state(), s.stateText(), lines);
    }

    private void write(NBTTagCompound tag, HolderLookup.Provider registries) {
        tag.setTag("tiles", writeTiles(tiles, registries));
    }

    public static NBTTagList writeTiles(List<Tile> tiles, HolderLookup.Provider registries) {
        NBTTagList list = new NBTTagList();
        for (Tile t : tiles) {
            NBTTagCompound c = new NBTTagCompound();
            c.setTag("pos", NbtUtils.writeBlockPos(t.pos()));
            c.setString("name", ITextComponent.Serializer.componentToJson(t.name()));
            c.setInteger("state", t.state());
            c.setString("stateText", ITextComponent.Serializer.componentToJson(t.stateText()));
            NBTTagList lines = new NBTTagList();
            for (Line ln : t.lines()) {
                NBTTagCompound lc = new NBTTagCompound();
                lc.setString("label", ITextComponent.Serializer.componentToJson(ln.label()));
                lc.setString("text", ln.text());
                lc.setFloat("frac", ln.frac());
                lc.setBoolean("scaled", ln.scaled());
                lines.appendTag(lc);
            }
            c.setTag("lines", lines);
            list.appendTag(c);
        }
        return list;
    }

    public static List<Tile> readTiles(NBTTagList list, HolderLookup.Provider registries) {
        List<Tile> out = new ArrayList<>();
        for (net.minecraft.nbt.NBTBase e : list) {
            NBTTagCompound c = (NBTTagCompound) e;
            List<Line> lines = new ArrayList<>();
            for (net.minecraft.nbt.NBTBase le : c.getTagList("lines", net.minecraftforge.common.util.Constants.NBT.TAG_COMPOUND)) {
                NBTTagCompound lc = (NBTTagCompound) le;
                lines.add(new Line(DataInstrumentBlockEntity.json(lc.getString("label"), registries), lc.getString("text"),
                        lc.getFloat("frac"), lc.getBoolean("scaled")));
            }
            out.add(new Tile(NbtUtils.readBlockPos(c, "pos").orElse(net.minecraft.util.math.BlockPos.ORIGIN),
                    DataInstrumentBlockEntity.json(c.getString("name"), registries), c.getInteger("state"),
                    DataInstrumentBlockEntity.json(c.getString("stateText"), registries), lines));
        }
        return out;
    }

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        write(tag, registries);
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tiles = readTiles(tag.getTagList("tiles", net.minecraftforge.common.util.Constants.NBT.TAG_COMPOUND), registries);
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
