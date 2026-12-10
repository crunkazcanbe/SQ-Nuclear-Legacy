package com.sqc.nuclearsq.network;

import com.sqc.nuclearsq.NuclearSQ;

import io.netty.buffer.ByteBuf;
import com.sqc.nuclearsq.compat.dfu.ByteBufCodecs;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import com.sqc.nuclearsq.compat.net.CustomPacketPayload;
import net.minecraft.util.ResourceLocation;

public record MushroomCloudPayload(double x, double y, double z, float scale, boolean heavy) implements CustomPacketPayload {
    public static final Type<MushroomCloudPayload> TYPE =
            new Type<>(new ResourceLocation(NuclearSQ.MODID, "mushroom_cloud"));
    public static final StreamCodec<ByteBuf, MushroomCloudPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, MushroomCloudPayload::x,
            ByteBufCodecs.DOUBLE, MushroomCloudPayload::y,
            ByteBufCodecs.DOUBLE, MushroomCloudPayload::z,
            ByteBufCodecs.FLOAT, MushroomCloudPayload::scale,
            ByteBufCodecs.BOOL, MushroomCloudPayload::heavy,
            MushroomCloudPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
