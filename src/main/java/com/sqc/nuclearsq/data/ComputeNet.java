package com.sqc.nuclearsq.data;
import com.sqc.nuclearsq.compat.reg.BuiltInRegistries;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.NuclearConfig;
import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.machine.big.BigMachineBlockEntity;
import com.sqc.nuclearsq.storage.ServerRack;
import com.sqc.nuclearsq.storage.StorageValues;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.World;

public final class ComputeNet {
    private ComputeNet() {}

    public record Status(int cpu, int ram, int cpuUsed, int ramUsed, int modules, int users,
                         @Nullable StorageValues.Demand need, boolean served) {
        public int cpuFree() {
            return Math.max(0, cpu - cpuUsed);
        }

        public int ramFree() {
            return Math.max(0, ram - ramUsed);
        }
    }

    public static boolean required() {
        return NuclearConfig.value(NuclearConfig.COMPUTE_REQUIRED);
    }

    @Nullable
    public static StorageValues.Demand demandAt(World world, BlockPos pos) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(world.getBlockState(pos).getBlock());
        return NuclearSQ.MODID.equals(id.getNamespace()) ? StorageValues.demand(id.getPath()) : null;
    }

    public static Status status(World world, BlockPos pos) {
        BigMachineBlockEntity desk = ControlDesk.at(world, pos);
        if (desk != null) return status(world, desk.cellPositions(), pos);
        ControlWallBlock.Layout l = ControlWallBlock.layout(world, pos);
        if (l != null) return status(world, l.cells(), l.origin());
        return status(world, List.of(pos), pos);
    }

    public record Share(int cpu, int ram) {}

    private static boolean takesShare(BigMachineBlockEntity be) {
        return be.assembler() != null && be.machine() != com.sqc.nuclearsq.machine.big.BigMachine.QUANTUM_COMPUTER
                || com.sqc.nuclearsq.machine.big.ProductionTier.handles(be.machine());
    }

    public static Share share(World world, BigMachineBlockEntity be) {
        Status st = status(world, be.dataStarts(), be.getPos());
        List<BigMachineBlockEntity> peers = new ArrayList<>();
        for (DataSource ds : DataNet.scan(world, be.dataStarts())) {
            if (world.getTileEntity(ds.pos()) instanceof BigMachineBlockEntity o && o != be && o.isFormed() && takesShare(o)) peers.add(o);
        }
        peers.add(be);
        peers.sort(java.util.Comparator.comparingLong(b -> b.getPos().toLong()));
        int n = Math.max(1, peers.size()), idx = Math.max(0, peers.indexOf(be));
        int cpu = st.cpuFree() / n + (idx < st.cpuFree() % n ? 1 : 0);
        int ram = st.ramFree() / n + (idx < st.ramFree() % n ? 1 : 0);
        return new Share(cpu, ram);
    }

    public static Status status(World world, Collection<BlockPos> starts, BlockPos self) {
        Map<BlockPos, StorageValues.Demand> users = new TreeMap<>();
        StorageValues.Demand own = demandAt(world, self);
        if (own != null) users.put(self.toImmutable(), own);
        ServerRack.Compute supply = ServerRack.Compute.NONE;
        Set<BlockPos> racks = new HashSet<>();
        Set<BlockPos> seen = new HashSet<>(starts);
        ArrayDeque<BlockPos> queue = new ArrayDeque<>(starts);
        int cables = 0;
        while (!queue.isEmpty()) {
            BlockPos p = queue.poll();
            for (EnumFacing d : EnumFacing.values()) {
                BlockPos n = p.offset(d);
                if (DataCableBlock.off(world, p, d) || !seen.add(n) || !world.isBlockLoaded(n)) continue;
                if (world.getBlockState(n).getBlock() instanceof DataCableBlock) {
                    if (DataCableBlock.off(world, n, d.getOpposite())) {
                        seen.remove(n);
                        continue;
                    }
                    if (++cables <= DataNet.MAX_CABLES) queue.add(n);
                } else if (DataSources.isPort(world, n)) {
                    DataNet.bridge(world, n, seen, queue);
                    DataSource s = DataSources.at(world, n);
                    if (s == null) continue;
                    if (!(world.getTileEntity(s.pos()) instanceof BigMachineBlockEntity be)) {
                        StorageValues.Demand single = demandAt(world, s.pos());
                        if (single != null) users.putIfAbsent(s.pos().toImmutable(), single);
                        continue;
                    }
                    if (be.rack() != null) {
                        if (racks.add(s.pos()) && be.rack().online()) supply = supply.plus(be.rack().compute());
                    } else if (be.cluster() != null) {
                        if (racks.add(s.pos())) supply = supply.plus(be.cluster().supply());
                    } else {
                        StorageValues.Demand need = demandAt(world, s.pos());
                        if (need != null) users.putIfAbsent(s.pos().toImmutable(), need);
                    }
                } else {
                    BlockPos key = n;
                    if (world.getBlockState(n).getBlock() instanceof ControlWallBlock) {
                        ControlWallBlock.Layout l = ControlWallBlock.layout(world, n);
                        if (l == null) continue;
                        key = l.origin();
                    }
                    StorageValues.Demand need = demandAt(world, key);
                    if (need != null) users.putIfAbsent(key.toImmutable(), need);
                }
            }
        }
        int cpuUsed = 0, ramUsed = 0;
        boolean served = false;
        for (var e : users.entrySet()) {
            StorageValues.Demand need = e.getValue();
            if (cpuUsed + need.cpu() > supply.cpu() || ramUsed + need.ram() > supply.ram()) continue;
            cpuUsed += need.cpu();
            ramUsed += need.ram();
            if (e.getKey().equals(self)) served = true;
        }
        return new Status(supply.cpu(), supply.ram(), cpuUsed, ramUsed, supply.modules(), users.size(), own,
                own == null || served || !required());
    }

    public static ITextComponent missing(Status s) {
        StorageValues.Demand need = s.need() == null ? new StorageValues.Demand(0, 0) : s.need();
        if (s.modules() == 0) return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.compute.none", need.cpu(), StorageValues.gb(need.ram())).withStyle(TextFormatting.RED);
        return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.compute.short", need.cpu(), StorageValues.gb(need.ram()), s.cpuFree(), StorageValues.gb(s.ramFree()))
                .withStyle(TextFormatting.RED);
    }

    public static boolean allow(EntityPlayerMP sp, World world, BlockPos pos) {
        Status s = status(world, pos);
        if (s.served()) return true;
        sp.sendStatusMessage(missing(s), false);
        return false;
    }

    public static ControlWallBlockEntity.Tile tile(BlockPos pos, Status s) {
        List<ControlWallBlockEntity.Line> lines = new ArrayList<>();
        lines.add(new ControlWallBlockEntity.Line(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.val.cpu"), s.cpuUsed() + " / " + s.cpu(),
                s.cpu() <= 0 ? 0 : s.cpuUsed() / (float) s.cpu(), true));
        lines.add(new ControlWallBlockEntity.Line(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.val.ram"), StorageValues.gb(s.ramUsed()) + " / " + StorageValues.gb(s.ram()) + " GB",
                s.ram() <= 0 ? 0 : s.ramUsed() / (float) s.ram(), true));
        StorageValues.Demand need = s.need() == null ? new StorageValues.Demand(0, 0) : s.need();
        lines.add(new ControlWallBlockEntity.Line(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.compute.need"), need.cpu() + " / " + StorageValues.gb(need.ram()) + " GB", 0, false));
        return new ControlWallBlockEntity.Tile(pos, new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.compute.title"), DataSource.ALARM,
                new com.sqc.nuclearsq.compat.gui.SqText.Translatable(s.modules() == 0 ? "data.nuclearsq.compute.state.none" : "data.nuclearsq.compute.state.short"), lines);
    }

    public static List<ITextComponent> report(Status s) {
        List<ITextComponent> out = new ArrayList<>();
        out.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.compute.title").withStyle(TextFormatting.BOLD));
        out.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.compute.modules", s.modules()).withStyle(TextFormatting.GRAY));
        out.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.compute.cpu", s.cpuUsed(), s.cpu()).withStyle(TextFormatting.WHITE));
        out.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.compute.ram", StorageValues.gb(s.ramUsed()), StorageValues.gb(s.ram())).withStyle(TextFormatting.WHITE));
        out.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.compute.users", s.users()).withStyle(TextFormatting.GRAY));
        if (!required()) out.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.compute.off").withStyle(TextFormatting.GRAY));
        else if (s.served()) out.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.compute.ok").withStyle(TextFormatting.GREEN));
        else out.add(missing(s));
        return out;
    }
}
