package com.sqc.nuclearsq.network;

import com.sqc.nuclearsq.NuclearSQ;

import io.netty.buffer.ByteBuf;
import com.sqc.nuclearsq.compat.dfu.ByteBufCodecs;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import com.sqc.nuclearsq.compat.net.CustomPacketPayload;
import net.minecraft.util.ResourceLocation;

public record RadiationDosePayload(float dose) implements CustomPacketPayload {
    public static final Type<RadiationDosePayload> TYPE =
            new Type<>(new ResourceLocation(NuclearSQ.MODID, "radiation_dose"));
    public static final StreamCodec<ByteBuf, RadiationDosePayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.FLOAT, RadiationDosePayload::dose, RadiationDosePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
