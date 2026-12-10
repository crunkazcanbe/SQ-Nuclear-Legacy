package com.sqc.nuclearsq.data;

import java.util.List;

import com.sqc.nuclearsq.NuclearSQ;

import net.minecraft.network.PacketBuffer;
import com.sqc.nuclearsq.compat.dfu.ByteBufCodecs;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import com.sqc.nuclearsq.compat.net.CustomPacketPayload;
import net.minecraft.util.ResourceLocation;

public record PowerPayload(int containerId, List<PowerSample> fine, boolean replaceCoarse, List<PowerSample> coarse, PowerSummary summary)
        implements CustomPacketPayload {
    public static final Type<PowerPayload> TYPE = new Type<>(new ResourceLocation(NuclearSQ.MODID, "power_monitor"));
    public static final StreamCodec<PacketBuffer, PowerPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PowerPayload::containerId, PowerSample.LIST_CODEC, PowerPayload::fine,
            ByteBufCodecs.BOOL, PowerPayload::replaceCoarse, PowerSample.LIST_CODEC, PowerPayload::coarse,
            PowerSummary.CODEC, PowerPayload::summary, PowerPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
