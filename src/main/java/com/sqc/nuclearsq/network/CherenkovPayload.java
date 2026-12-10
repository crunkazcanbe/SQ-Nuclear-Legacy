package com.sqc.nuclearsq.network;

import com.sqc.nuclearsq.NuclearSQ;

import io.netty.buffer.ByteBuf;
import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.dfu.ByteBufCodecs;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import com.sqc.nuclearsq.compat.net.CustomPacketPayload;
import net.minecraft.util.ResourceLocation;

public record CherenkovPayload(BlockPos pos, int world) implements CustomPacketPayload {
    public static final Type<CherenkovPayload> TYPE =
            new Type<>(new ResourceLocation(NuclearSQ.MODID, "cherenkov"));
    public static final StreamCodec<ByteBuf, CherenkovPayload> STREAM_CODEC = StreamCodec.composite(
            com.sqc.nuclearsq.compat.dfu.McCodecs.BLOCK_POS_STREAM, CherenkovPayload::pos,
            ByteBufCodecs.VAR_INT, CherenkovPayload::world,
            CherenkovPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
