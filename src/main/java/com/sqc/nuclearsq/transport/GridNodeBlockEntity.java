package com.sqc.nuclearsq.transport;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.Vec3d;

public class GridNodeBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity implements GridNode {
    /** 1.12 loads tile entities with an empty constructor */
    public GridNodeBlockEntity() { this(BlockPos.ORIGIN, null); }

    private final List<BlockPos> links = new ArrayList<>();

    public GridNodeBlockEntity(BlockPos pos, IBlockState state) {
        super(GridRegistry.NODE_BE.get(), pos, state);
    }

    @Override
    public BlockPos nodePos() {
        return pos;
    }

    @Override
    public List<BlockPos> links() {
        return links;
    }

    @Override
    public List<Vec3d> attachPoints() {
        IBlockState st = getBlockState();
        return st.getBlock() instanceof PowerMastBlock m ? m.attach(pos, st) : List.of();
    }

    @Nullable
    @Override
    public Vec3d earthPoint() {
        IBlockState st = getBlockState();
        return st.getBlock() instanceof PowerMastBlock m ? m.earth(pos) : null;
    }

    @Override
    public int maxSpan() {
        return getBlockState().getBlock() instanceof PowerMastBlock m ? m.span() : MAX_SPAN;
    }

    public int unlinkAll() {
        return world == null ? 0 : GridNode.unlinkAll(world, this);
    }

    @Override
    public boolean addLink(BlockPos p) {
        if (links.contains(p)) return false;
        links.add(p.toImmutable());
        changed();
        return true;
    }

    @Override
    public boolean removeLink(BlockPos p) {
        if (!links.remove(p)) return false;
        changed();
        return true;
    }

    private void changed() {
        markDirty();
        if (world != null && !world.isRemote) world.notifyBlockUpdate(pos, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        com.sqc.nuclearsq.compat.M12.putLongArray(tag, "Links", links.stream().mapToLong(BlockPos::toLong).toArray());
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        links.clear();
        for (long l : com.sqc.nuclearsq.compat.M12.getLongArray(tag, "Links")) links.add(BlockPos.fromLong(l));
    }

    @Override
    public NBTTagCompound getUpdateTag(HolderLookup.Provider reg) {
        NBTTagCompound tag = new NBTTagCompound();
        com.sqc.nuclearsq.compat.M12.putLongArray(tag, "Links", links.stream().mapToLong(BlockPos::toLong).toArray());
        return tag;
    }

    @Override
    public net.minecraft.network.play.server.SPacketUpdateTileEntity getUpdatePacket() {
        return new net.minecraft.network.play.server.SPacketUpdateTileEntity(this.pos, 0, this.getUpdateTag());
    }
}
