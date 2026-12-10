package com.sqc.nuclearsq.transport;

import java.util.List;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.machine.big.BigMachine;
import com.sqc.nuclearsq.machine.big.BigMachineBlockEntity;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.SectionPos;
import net.minecraft.world.World;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.Vec3d;

public interface GridNode {
    int MAX_SPAN = 64;
    int BLOCKS_PER_WIRE = 16;
    int SUBSTATION_RANGE = 6;

    BlockPos nodePos();

    List<BlockPos> links();

    List<Vec3d> attachPoints();

    @Nullable
    default Vec3d earthPoint() { return null; }

    default int maxSpan() { return MAX_SPAN; }

    boolean addLink(BlockPos p);

    boolean removeLink(BlockPos p);

    default boolean delivers() { return false; }

    default int fromLine(int max) { return 0; }

    default int lineSpace() { return 0; }

    @Nullable
    static GridNode at(World world, BlockPos pos) {
        IBlockState st = world.getBlockState(pos);
        if (st.getBlock() instanceof PowerMastBlock m) pos = pos.down(st.getValue(m.part()));
        TileEntity be = world.getTileEntity(pos);
        if (be instanceof GridNodeBlockEntity n) return n;
        if (be instanceof BigMachineBlockEntity c && c.substation() != null) return c.substation();
        for (int cx = SectionPos.blockToSectionCoord(pos.getX() - SUBSTATION_RANGE); cx <= SectionPos.blockToSectionCoord(pos.getX() + SUBSTATION_RANGE); cx++) {
            for (int cz = SectionPos.blockToSectionCoord(pos.getZ() - SUBSTATION_RANGE); cz <= SectionPos.blockToSectionCoord(pos.getZ() + SUBSTATION_RANGE); cz++) {
                if (!com.sqc.nuclearsq.compat.Vecs.hasChunk(world, cx, cz)) continue;
                for (TileEntity o : world.getChunk(cx, cz).getTileEntityMap().values()) {
                    if (!(o instanceof BigMachineBlockEntity c) || c.machine() != BigMachine.SUBSTATION || c.substation() == null) continue;
                    if (com.sqc.nuclearsq.compat.M12.distManhattan(o.getPos(), pos) > 3 * SUBSTATION_RANGE) continue;
                    if (c.cellPositions().contains(pos)) return c.substation();
                }
            }
        }
        return null;
    }

    @Nullable
    static GridNode node(World world, BlockPos nodePos) {
        TileEntity be = world.getTileEntity(nodePos);
        if (be instanceof GridNodeBlockEntity n) return n;
        if (be instanceof BigMachineBlockEntity c) return c.substation();
        return null;
    }

    static int wireCost(BlockPos a, BlockPos b) {
        return Math.max(1, (int) Math.ceil(Math.sqrt(a.distanceSq(b)) / BLOCKS_PER_WIRE));
    }

    static int span(GridNode a, GridNode b) {
        return Math.min(a.maxSpan(), b.maxSpan());
    }

    static void link(GridNode a, GridNode b) {
        a.addLink(b.nodePos());
        b.addLink(a.nodePos());
    }

    static int unlinkAll(World world, GridNode node) {
        int wires = 0;
        BlockPos me = node.nodePos();
        for (BlockPos o : List.copyOf(node.links())) {
            if (world.isRemote) break;
            if (!world.isBlockLoaded(o)) world.getChunk(o);
            GridNode other = node(world, o);
            if (other != null && other.removeLink(me)) wires += wireCost(me, o);
            node.removeLink(o);
        }
        return wires;
    }
}
