package com.sqc.nuclearsq.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.sqc.nuclearsq.NuclearSQ;

import net.minecraft.util.math.BlockPos;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.text.ITextComponent;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import com.sqc.nuclearsq.compat.net.CustomPacketPayload;
import net.minecraft.util.ResourceLocation;

public record NetScanPayload(long[] cables, long[] devices, List<Machine> machines, boolean incomplete) implements CustomPacketPayload {
    public record Machine(BlockPos pos, BlockPos min, BlockPos max, BlockPos port, int state, ITextComponent name) {}

    public static final int MAX = 4096;

    public static final NetScanPayload EMPTY = new NetScanPayload(new long[0], new long[0], Collections.emptyList(), false);

    public static final Type<NetScanPayload> TYPE = new Type<>(new ResourceLocation(NuclearSQ.MODID, "net_scan"));
    public static final StreamCodec<PacketBuffer, NetScanPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                writeLongs(buf, p.cables);
                writeLongs(buf, p.devices);
                buf.writeInt(p.machines.size());
                for (Machine m : p.machines) {
                    buf.writeBlockPos(m.pos);
                    buf.writeBlockPos(m.min);
                    buf.writeBlockPos(m.max);
                    buf.writeBlockPos(m.port);
                    buf.writeByte(m.state);
                    com.sqc.nuclearsq.compat.dfu.McCodecs.TEXT_STREAM.encode(buf, m.name);
                }
                buf.writeBoolean(p.incomplete);
            },
            buf -> {
                long[] cables = readLongs(buf);
                long[] devices = readLongs(buf);
                int n = Math.max(0, Math.min(buf.readInt(), MAX));
                List<Machine> machines = new ArrayList<Machine>(n);
                for (int i = 0; i < n; i++) {
                    BlockPos pos = buf.readBlockPos(), min = buf.readBlockPos(), max = buf.readBlockPos(), port = buf.readBlockPos();
                    int state = buf.readByte();
                    machines.add(new Machine(pos, min, max, port, state, com.sqc.nuclearsq.compat.dfu.McCodecs.TEXT_STREAM.decode(buf)));
                }
                return new NetScanPayload(cables, devices, machines, buf.readBoolean());
            });

    private static void writeLongs(PacketBuffer buf, long[] a) {
        buf.writeInt(a.length);
        for (long l : a) buf.writeLong(l);
    }

    private static long[] readLongs(PacketBuffer buf) {
        long[] a = new long[Math.max(0, Math.min(buf.readInt(), MAX))];
        for (int i = 0; i < a.length; i++) a[i] = buf.readLong();
        return a;
    }

    public boolean isEmpty() {
        return cables.length == 0 && devices.length == 0 && machines.isEmpty();
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
