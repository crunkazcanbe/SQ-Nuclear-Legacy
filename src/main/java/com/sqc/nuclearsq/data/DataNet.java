package com.sqc.nuclearsq.data;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

public final class DataNet {
    private DataNet() {}

    public static final int MAX_CABLES = 8192;

    public static List<DataSource> scan(World world, BlockPos start) {
        com.sqc.nuclearsq.machine.big.BigMachineBlockEntity desk = ControlDesk.at(world, start);
        return desk != null ? ControlDesk.scan(world, desk) : scan(world, Arrays.asList(start));
    }

    public static boolean isTerminal(World world, BlockPos pos) {
        return world.getBlockState(pos).getBlock() instanceof DataDevice || ControlDesk.at(world, pos) != null;
    }

    public static List<DataSource> scan(World world, Collection<BlockPos> starts) {
        return scan(world, starts, null, null);
    }

    public static final class Result {
        public final List<DataSource> sources;
        public final boolean incomplete;
        public final Set<Long> chunks;
        public final boolean capped;

        public Result(List<DataSource> sources, boolean incomplete, Set<Long> chunks, boolean capped) {
            this.sources = sources;
            this.incomplete = incomplete;
            this.chunks = chunks;
            this.capped = capped;
        }

        public List<DataSource> sources() { return sources; }
        public boolean incomplete() { return incomplete; }
        public Set<Long> chunks() { return chunks; }
        public boolean capped() { return capped; }
    }

    private static final class Probe {
        boolean cut;
        boolean capped;
        final Set<Long> chunks = new HashSet<>();
        List<BlockPos> cables;
        List<BlockPos> devices;
    }

    public static final class Trace {
        public final List<BlockPos> cables;
        public final List<DataSource> sources;
        public final Map<BlockPos, BlockPos> ports;
        public final List<BlockPos> devices;
        public final boolean incomplete;
        public final boolean capped;

        public Trace(List<BlockPos> cables, List<DataSource> sources, Map<BlockPos, BlockPos> ports, List<BlockPos> devices,
                     boolean incomplete, boolean capped) {
            this.cables = cables;
            this.sources = sources;
            this.ports = ports;
            this.devices = devices;
            this.incomplete = incomplete;
            this.capped = capped;
        }

        public List<BlockPos> cables() { return cables; }
        public List<DataSource> sources() { return sources; }
        public Map<BlockPos, BlockPos> ports() { return ports; }
        public List<BlockPos> devices() { return devices; }
        public boolean incomplete() { return incomplete; }
        public boolean capped() { return capped; }
    }

    public static Trace trace(World world, Collection<BlockPos> starts) {
        Probe probe = new Probe();
        probe.cables = new ArrayList<>();
        probe.devices = new ArrayList<>();
        Map<BlockPos, BlockPos> ports = new LinkedHashMap<>();
        List<DataSource> found = scan(world, starts, ports, probe);
        for (BlockPos st : starts) {
            if (world.getBlockState(st).getBlock() instanceof DataCableBlock && !probe.cables.contains(st)) probe.cables.add(0, st);
        }
        return new Trace(probe.cables, found, ports, probe.devices, probe.cut || probe.capped, probe.capped);
    }

    public static Result scanChecked(World world, Collection<BlockPos> starts) {
        return scanChecked(world, starts, MAX_CABLES);
    }

    public static Result scanChecked(World world, Collection<BlockPos> starts, int maxCables) {
        Probe probe = new Probe();
        List<DataSource> found = scan(world, starts, null, probe, maxCables);
        return new Result(found, probe.cut || probe.capped, probe.chunks, probe.capped);
    }

    public static ControlWallBlockEntity.Tile capTile(BlockPos pos) {
        List<ControlWallBlockEntity.Line> lines = new ArrayList<>();
        lines.add(new ControlWallBlockEntity.Line(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.cap.cables"),
                MAX_CABLES + " / " + MAX_CABLES, 1f, true));
        return new ControlWallBlockEntity.Tile(pos, new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.cap.title"), DataSource.ALARM,
                new com.sqc.nuclearsq.compat.gui.SqText.Translatable("data.nuclearsq.cap.state"), lines);
    }

    public static List<BlockPos> scanPorts(World world, BlockPos start) {
        return scanPorts(world, Arrays.asList(start));
    }

    public static List<BlockPos> scanPorts(World world, Collection<BlockPos> starts) {
        Map<BlockPos, BlockPos> ports = new LinkedHashMap<>();
        List<BlockPos> out = new ArrayList<>();
        for (DataSource s : scan(world, starts, ports, null)) out.add(ports.get(s.pos()));
        return out;
    }

    @Nullable
    public static List<DataSource> read(World world, List<BlockPos> ports) {
        List<DataSource> out = new ArrayList<>(ports.size());
        for (BlockPos p : ports) {
            DataSource s = ChunkGuard.loaded(world, p) && DataSources.isPort(world, p) ? DataSources.at(world, p) : null;
            if (s == null) return null;
            out.add(s);
        }
        return out;
    }

    private static List<DataSource> scan(World world, Collection<BlockPos> starts, @Nullable Map<BlockPos, BlockPos> ports, @Nullable Probe probe) {
        return scan(world, starts, ports, probe, MAX_CABLES);
    }

    private static List<DataSource> scan(World world, Collection<BlockPos> starts, @Nullable Map<BlockPos, BlockPos> ports, @Nullable Probe probe,
                                         int maxCables) {
        Map<BlockPos, DataSource> found = new LinkedHashMap<>();
        Set<BlockPos> seen = new HashSet<>(starts);
        ArrayDeque<BlockPos> queue = new ArrayDeque<>(starts);
        int cables = 0;
        if (probe != null) for (BlockPos st : starts) probe.chunks.add(net.minecraft.util.math.ChunkPos.asLong(st.getX() >> 4, st.getZ() >> 4));
        while (!queue.isEmpty()) {
            BlockPos p = queue.poll();
            for (EnumFacing d : EnumFacing.values()) {
                BlockPos n = p.offset(d);
                if (DataCableBlock.off(world, p, d) || !seen.add(n)) continue;
                if (!ChunkGuard.loaded(world, n)) {
                    if (probe != null) {
                        probe.cut = true;
                        probe.chunks.add(net.minecraft.util.math.ChunkPos.asLong(n.getX() >> 4, n.getZ() >> 4));
                    }
                    continue;
                }
                if (world.getBlockState(n).getBlock() instanceof DataCableBlock) {
                    if (DataCableBlock.off(world, n, d.getOpposite())) {
                        seen.remove(n);
                        continue;
                    }
                    if (++cables <= maxCables) queue.add(n);
                    else if (probe != null) probe.capped = true;
                    if (probe != null) probe.chunks.add(net.minecraft.util.math.ChunkPos.asLong(n.getX() >> 4, n.getZ() >> 4));
                    if (probe != null && probe.cables != null && probe.cables.size() < maxCables) probe.cables.add(n);
                } else if (DataSources.isPort(world, n)) {
                    DataSource s = DataSources.at(world, n);
                    if (s == null && probe != null && DataSources.controllerUnloaded(world, n)) probe.cut = true;
                    if (s != null && found.putIfAbsent(s.pos(), s) == null && ports != null) ports.put(s.pos(), n);
                    bridge(world, n, seen, queue);
                } else if (probe != null && probe.devices != null && isTerminal(world, n)) {
                    probe.devices.add(n);
                }
            }
        }
        BlockPos o = starts.iterator().next();
        List<DataSource> out = new ArrayList<>(found.values());
        out.sort(Comparator.comparingDouble((DataSource s) -> s.pos().distanceSq(o)).thenComparing(s -> s.pos()));
        return out;
    }

    public static void bridge(World world, BlockPos port, Set<BlockPos> seen, java.util.Queue<BlockPos> queue) {
        if (!(world.getTileEntity(port) instanceof com.sqc.nuclearsq.machine.big.BigPortBlockEntity)) return;
        com.sqc.nuclearsq.machine.big.BigPortBlockEntity bp = (com.sqc.nuclearsq.machine.big.BigPortBlockEntity) world.getTileEntity(port);
        if (!(bp.findController() instanceof com.sqc.nuclearsq.machine.big.BigMachineBlockEntity)) return;
        com.sqc.nuclearsq.machine.big.BigMachineBlockEntity c = (com.sqc.nuclearsq.machine.big.BigMachineBlockEntity) bp.findController();
        BlockPos other = c.dataBridge(bp.portName());
        if (other != null && seen.add(other)) queue.add(other);
    }

    @Nullable
    public static DataSource find(World world, Collection<BlockPos> starts, BlockPos source) {
        for (DataSource s : scan(world, starts)) if (s.pos().equals(source)) return s;
        return null;
    }

    @Nullable
    public static DataSource find(World world, BlockPos start, BlockPos source) {
        for (DataSource s : scan(world, start)) if (s.pos().equals(source)) return s;
        return null;
    }
}
