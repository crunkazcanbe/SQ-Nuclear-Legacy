package com.sqc.nuclearsq.data;

import java.util.List;

import com.sqc.nuclearsq.NuclearSQ;

import io.netty.buffer.ByteBuf;
import net.minecraft.util.math.BlockPos;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.text.ITextComponent;
import com.sqc.nuclearsq.compat.dfu.ByteBufCodecs;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import com.sqc.nuclearsq.compat.net.CustomPacketPayload;
import net.minecraft.util.ResourceLocation;

public final class DataPayloads {
    private DataPayloads() {}

    private static ResourceLocation id(String path) {
        return new ResourceLocation(NuclearSQ.MODID, path);
    }

    public record Select(BlockPos source) implements CustomPacketPayload {
        public static final Type<Select> TYPE = new Type<>(id("data_select"));
        public static final StreamCodec<ByteBuf, Select> STREAM_CODEC = StreamCodec.composite(
                com.sqc.nuclearsq.compat.dfu.McCodecs.BLOCK_POS_STREAM, Select::source, Select::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Control(BlockPos source, String key, double value) implements CustomPacketPayload {
        public static final Type<Control> TYPE = new Type<>(id("data_control"));
        public static final StreamCodec<ByteBuf, Control> STREAM_CODEC = StreamCodec.composite(
                com.sqc.nuclearsq.compat.dfu.McCodecs.BLOCK_POS_STREAM, Control::source, ByteBufCodecs.stringUtf8(64), Control::key,
                ByteBufCodecs.DOUBLE, Control::value, Control::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Locate(BlockPos source) implements CustomPacketPayload {
        public static final Type<Locate> TYPE = new Type<>(id("data_locate"));
        public static final StreamCodec<ByteBuf, Locate> STREAM_CODEC = StreamCodec.composite(
                com.sqc.nuclearsq.compat.dfu.McCodecs.BLOCK_POS_STREAM, Locate::source, Locate::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Tree(int containerId, List<DataEntry> entries, DataTerminalMenu.Summary summary) implements CustomPacketPayload {
        public static final Type<Tree> TYPE = new Type<>(id("data_tree"));
        public static final StreamCodec<PacketBuffer, Tree> STREAM_CODEC = StreamCodec.of((buf, t) -> {
            buf.writeVarInt(t.containerId);
            DataEntry.LIST_CODEC.encode(buf, t.entries);
            t.summary.write(buf);
        }, buf -> new Tree(buf.readVarInt(), DataEntry.LIST_CODEC.decode(buf), DataTerminalMenu.Summary.read(buf)));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Command(String line) implements CustomPacketPayload {
        public static final Type<Command> TYPE = new Type<>(id("console_command"));
        public static final StreamCodec<ByteBuf, Command> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(256), Command::line, Command::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Output(List<ITextComponent> lines) implements CustomPacketPayload {
        public static final Type<Output> TYPE = new Type<>(id("console_output"));
        public static final StreamCodec<PacketBuffer, Output> STREAM_CODEC = StreamCodec.composite(
                com.sqc.nuclearsq.compat.dfu.McCodecs.TEXT_STREAM.apply(ByteBufCodecs.list()), Output::lines, Output::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
