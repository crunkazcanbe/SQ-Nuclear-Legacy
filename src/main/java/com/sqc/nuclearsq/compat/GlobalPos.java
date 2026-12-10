package com.sqc.nuclearsq.compat;

import com.sqc.nuclearsq.compat.dfu.Codec;
import com.sqc.nuclearsq.compat.dfu.McCodecs;
import com.sqc.nuclearsq.compat.dfu.RecordCodecBuilder;
import com.sqc.nuclearsq.compat.dfu.ByteBufCodecs;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import io.netty.buffer.ByteBuf;
import net.minecraft.util.math.BlockPos;

/** 1.21 GlobalPos: a dimension (1.12 int id) + position */
public record GlobalPos(int dimension, BlockPos pos) {
    public static GlobalPos of(int dimension, BlockPos pos) { return new GlobalPos(dimension, pos.toImmutable()); }
    public static final Codec<GlobalPos> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("dimension").forGetter(GlobalPos::dimension),
            McCodecs.BLOCK_POS.fieldOf("pos").forGetter(GlobalPos::pos)).apply(i, GlobalPos::new));
    public static final StreamCodec<ByteBuf, GlobalPos> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, GlobalPos::dimension, McCodecs.BLOCK_POS_STREAM, GlobalPos::pos, GlobalPos::new);
}
