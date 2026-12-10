package com.sqc.nuclearsq.storage;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.sqc.nuclearsq.data.ChunkGuard;
import com.sqc.nuclearsq.data.DataNet;
import com.sqc.nuclearsq.data.DataSource;
import com.sqc.nuclearsq.machine.big.BigMachineBlockEntity;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class StorageNet {
    private StorageNet() {}

    public static List<BigMachineBlockEntity> racks(World world, BlockPos start) {
        return racks(world, List.of(start));
    }

    public static List<BigMachineBlockEntity> racks(World world, java.util.Collection<BlockPos> starts) {
        return scanRacks(world, starts).racks;
    }

    private record Found(List<BigMachineBlockEntity> racks, List<BigMachineBlockEntity> patternRacks, boolean complete, java.util.Set<Long> chunks) {}

    private static Found scanRacks(World world, java.util.Collection<BlockPos> starts) {
        BlockPos start = starts.iterator().next();
        List<BigMachineBlockEntity> out = new ArrayList<>();
        List<BigMachineBlockEntity> cards = new ArrayList<>();
        DataNet.Result scan = DataNet.scanChecked(world, starts);
        boolean complete = !scan.incomplete();
        java.util.Set<Long> chunks = new java.util.HashSet<>(scan.chunks());
        for (DataSource s : scan.sources()) {
            if (ChunkGuard.loaded(world, s.pos()) && world.getTileEntity(s.pos()) instanceof BigMachineBlockEntity be && be.rack() != null) {
                (be.rack().isPatternRack() ? cards : out).add(be);
                java.util.List<BlockPos> cells = be.cellPositions();
                if (!ChunkGuard.allLoaded(world, cells)) complete = false;
                for (BlockPos c : cells) chunks.add(net.minecraft.util.math.ChunkPos.asLong(c.getX() >> 4, c.getZ() >> 4));
            }
        }
        out.sort(Comparator.comparingInt((BigMachineBlockEntity be) -> -be.rack().priority())
                .thenComparingDouble(be -> be.getPos().distanceSq(start)));
        return new Found(out, cards, complete, chunks);
    }

    public record Patterns(List<Pattern> online, List<Pattern> known, boolean complete) {}

    public static Patterns patterns(World world, java.util.Collection<BlockPos> starts) {
        Found f = scanRacks(world, starts);
        List<Pattern> online = new ArrayList<>(), known = new ArrayList<>();
        for (BigMachineBlockEntity be : f.patternRacks) {
            if (!be.isFormed()) continue;
            List<Pattern> ps = be.rack().patterns();
            known.addAll(ps);
            if (be.rack().online()) online.addAll(ps);
        }
        return new Patterns(online, known, f.complete);
    }

    public static StorageAccess access(World world, BlockPos start) {
        return access(world, List.of(start));
    }

    public static StorageAccess access(World world, java.util.Collection<BlockPos> starts) {
        Found f = scanRacks(world, starts);
        return new StorageAccess(world, f.racks, f.complete, f.chunks);
    }

    public static List<BigMachineBlockEntity> assemblers(World world, BlockPos start) {
        return assemblers(world, List.of(start));
    }

    public static List<BigMachineBlockEntity> assemblers(World world, java.util.Collection<BlockPos> starts) {
        List<BigMachineBlockEntity> out = new ArrayList<>();
        for (DataSource s : DataNet.scan(world, starts)) {
            if (ChunkGuard.loaded(world, s.pos()) && world.getTileEntity(s.pos()) instanceof BigMachineBlockEntity be && be.assembler() != null && be.isFormed()) out.add(be);
        }
        return out;
    }
}
