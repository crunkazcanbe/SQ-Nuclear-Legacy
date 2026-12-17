package com.sqc.nuclearsq.machine.big;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.sqc.nuclearsq.transport.ConduitBlockEntity;
import com.sqc.nuclearsq.transport.ConduitSide;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** SQ-Nuclear 0.99.8: loop machines find their fuel rod drive through connected primary pipes (no range). */
public final class PrimaryPipes {
    private PrimaryPipes() {}

    public static final int MAX_PIPES = 8192;

    public static List<BigMachineBlockEntity> drives(World level, BigMachineBlockEntity from) {
        List<BigMachineBlockEntity> found = new ArrayList<>();
        if (level == null || !from.isFormed()) return found;
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        for (BigMachine.Port p : from.machine().ports) if (p.kind() == BigPortKind.PRIMARY) enter(level, from.portPos(p), seen, queue);
        while (!queue.isEmpty() && seen.size() <= MAX_PIPES) {
            BlockPos pos = queue.poll();
            TileEntity te = level.getTileEntity(pos);
            if (!(te instanceof ConduitBlockEntity)) continue;
            ConduitBlockEntity c = (ConduitBlockEntity) te;
            for (EnumFacing d : EnumFacing.values()) {
                if (c.side(d) == ConduitSide.NONE || c.fluidSide(d) == null) continue;
                BlockPos n = pos.offset(d);
                if (!level.isBlockLoaded(n)) continue;
                TileEntity be = level.getTileEntity(n);
                if (be instanceof ConduitBlockEntity) {
                    if (((ConduitBlockEntity) be).fluidSide(d.getOpposite()) != null && seen.add(n)) queue.add(n);
                    continue;
                }
                if (!(be instanceof BigPortBlockEntity)) continue;
                BigPortBlockEntity pe = (BigPortBlockEntity) be;
                BigMachineBlockEntity m = pe.findController();
                if (m == null || !m.isFormed()) continue;
                if (m.machine() == BigMachine.CONTROL_ROD_DRIVE) {
                    if (!found.contains(m)) found.add(m);
                    continue;
                }
                for (BigMachine.Port p : passes(m, pe.portName())) enter(level, m.portPos(p), seen, queue);
            }
        }
        return found;
    }

    private static List<BigMachine.Port> passes(BigMachineBlockEntity m, String port) {
        BigMachine mm = m.machine();
        List<BigMachine.Port> out = new ArrayList<>();
        if (mm == BigMachine.CONTAINMENT) {
            String other = port.endsWith("_in") ? port.substring(0, port.length() - 3) + "_out"
                    : port.endsWith("_out") ? port.substring(0, port.length() - 4) + "_in" : null;
            BigMachine.Port p = other == null ? null : mm.port(other);
            if (p != null && p.kind() == BigPortKind.PRIMARY) out.add(p);
            return out;
        }
        boolean tank = mm == BigMachine.FLUID_BUFFER;
        if (!(mm.isPump() || mm == BigMachine.STEAM_GENERATOR || mm == BigMachine.ION_EXCHANGER || tank)) return out;
        for (BigMachine.Port p : mm.ports) if (p.kind().isFluid() && (p.kind() == BigPortKind.PRIMARY || tank) && !p.name().equals(port)) out.add(p);
        return out;
    }

    private static void enter(World level, BlockPos port, Set<BlockPos> seen, ArrayDeque<BlockPos> queue) {
        if (port == null) return;
        for (EnumFacing d : EnumFacing.values()) {
            BlockPos n = port.offset(d);
            if (!level.isBlockLoaded(n)) continue;
            TileEntity te = level.getTileEntity(n);
            if (te instanceof ConduitBlockEntity && ((ConduitBlockEntity) te).fluidSide(d.getOpposite()) != null
                    && ((ConduitBlockEntity) te).side(d.getOpposite()) != ConduitSide.NONE && seen.add(n)) queue.add(n);
        }
    }
}
