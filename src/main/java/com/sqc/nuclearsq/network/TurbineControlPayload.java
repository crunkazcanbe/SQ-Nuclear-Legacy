package com.sqc.nuclearsq.network;

import com.sqc.nuclearsq.NuclearSQ;

import io.netty.buffer.ByteBuf;
import com.sqc.nuclearsq.compat.dfu.ByteBufCodecs;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import com.sqc.nuclearsq.compat.net.CustomPacketPayload;
import net.minecraft.util.ResourceLocation;

public record TurbineControlPayload(boolean running, int throttle) implements CustomPacketPayload {
    public static final Type<TurbineControlPayload> TYPE =
            new Type<>(new ResourceLocation(NuclearSQ.MODID, "turbine_control"));
    public static final StreamCodec<ByteBuf, TurbineControlPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, TurbineControlPayload::running,
            ByteBufCodecs.VAR_INT, TurbineControlPayload::throttle,
            TurbineControlPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
