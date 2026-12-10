package com.sqc.nuclearsq.data;

import java.util.List;

import net.minecraft.util.math.BlockPos;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.text.ITextComponent;
import com.sqc.nuclearsq.compat.dfu.ByteBufCodecs;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import net.minecraft.item.ItemStack;

public record DataEntry(BlockPos pos, ITextComponent name, String type, int state, ITextComponent stateText, int dist,
                        List<Line> values, List<Line> controls, List<Slot> slots) {
    public static final int VALUE = 0, SWITCH = 1, STEP = 2;

    public record Line(int kind, String key, ITextComponent label, String text, double value, double max, double step) {
        public static final StreamCodec<PacketBuffer, Line> STREAM_CODEC = StreamCodec.of((buf, l) -> {
            buf.writeVarInt(l.kind);
            buf.writeString(l.key);
            com.sqc.nuclearsq.compat.dfu.McCodecs.TEXT_STREAM.encode(buf, l.label);
            buf.writeString(l.text);
            buf.writeDouble(l.value);
            buf.writeDouble(l.max);
            buf.writeDouble(l.step);
        }, buf -> new Line(buf.readVarInt(), buf.readString(32767), com.sqc.nuclearsq.compat.dfu.McCodecs.TEXT_STREAM.decode(buf),
                buf.readString(32767), buf.readDouble(), buf.readDouble(), buf.readDouble()));

        public float frac() {
            return max > 0 ? (float) Math.max(0, Math.min(1, value / max)) : -1f;
        }
    }

    public record Stock(ItemStack item, long count) {
        public static final StreamCodec<PacketBuffer, Stock> STREAM_CODEC = StreamCodec.of((buf, s) -> {
            com.sqc.nuclearsq.compat.dfu.McCodecs.ITEM_STACK_STREAM.encode(buf, s.item);
            buf.writeVarLong(s.count);
        }, buf -> new Stock(com.sqc.nuclearsq.compat.dfu.McCodecs.ITEM_STACK_STREAM.decode(buf), buf.readVarLong()));
    }

    public static final int EMPTY = 0, DRIVE = 1, MODULE = 2;

    public record Slot(int kind, ITextComponent name, String text, float frac, List<Stock> items, int more) {
        public static final StreamCodec<PacketBuffer, Slot> STREAM_CODEC = StreamCodec.of((buf, s) -> {
            buf.writeVarInt(s.kind);
            com.sqc.nuclearsq.compat.dfu.McCodecs.TEXT_STREAM.encode(buf, s.name);
            buf.writeString(s.text);
            buf.writeFloat(s.frac);
            Stock.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, s.items);
            buf.writeVarInt(s.more);
        }, buf -> new Slot(buf.readVarInt(), com.sqc.nuclearsq.compat.dfu.McCodecs.TEXT_STREAM.decode(buf), buf.readString(32767),
                buf.readFloat(), Stock.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf), buf.readVarInt()));
    }

    public static final StreamCodec<PacketBuffer, DataEntry> STREAM_CODEC = StreamCodec.of((buf, e) -> {
        com.sqc.nuclearsq.compat.dfu.McCodecs.BLOCK_POS_STREAM.encode(buf, e.pos);
        com.sqc.nuclearsq.compat.dfu.McCodecs.TEXT_STREAM.encode(buf, e.name);
        buf.writeString(e.type);
        buf.writeVarInt(e.state);
        com.sqc.nuclearsq.compat.dfu.McCodecs.TEXT_STREAM.encode(buf, e.stateText);
        buf.writeVarInt(e.dist);
        Line.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, e.values);
        Line.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, e.controls);
        Slot.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, e.slots);
    }, buf -> new DataEntry(com.sqc.nuclearsq.compat.dfu.McCodecs.BLOCK_POS_STREAM.decode(buf), com.sqc.nuclearsq.compat.dfu.McCodecs.TEXT_STREAM.decode(buf),
            buf.readString(32767), buf.readVarInt(), com.sqc.nuclearsq.compat.dfu.McCodecs.TEXT_STREAM.decode(buf), buf.readVarInt(),
            Line.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf), Line.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf),
            Slot.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf)));
    public static final StreamCodec<PacketBuffer, List<DataEntry>> LIST_CODEC = STREAM_CODEC.apply(ByteBufCodecs.list());

    public static DataEntry of(DataSource s, BlockPos from) {
        return new DataEntry(s.pos(), s.name(), s.type(), s.state(), s.stateText(), (int) Math.round(Math.sqrt(s.pos().distanceSq(from))),
                List.of(), List.of(), List.of());
    }

    public boolean rack() {
        return !slots.isEmpty();
    }

    @javax.annotation.Nullable
    public Line line(String key) {
        for (Line l : values) if (l.key.equals(key)) return l;
        for (Line l : controls) if (l.key.equals(key)) return l;
        return null;
    }

    public static int color(int state) {
        return switch (state) {
            case DataSource.OK -> 0xFF41FF7A;
            case DataSource.WARN -> 0xFFFFB23A;
            case DataSource.ALARM -> 0xFFFF5A4E;
            default -> 0xFF8792A0;
        };
    }
}
