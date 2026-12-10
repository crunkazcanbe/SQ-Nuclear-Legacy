package com.sqc.nuclearsq.data;

import java.util.List;

import com.sqc.nuclearsq.NuclearSQ;

import net.minecraft.network.PacketBuffer;
import com.sqc.nuclearsq.compat.dfu.ByteBufCodecs;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import com.sqc.nuclearsq.compat.net.CustomPacketPayload;
import net.minecraft.util.ResourceLocation;

public record LogbookPayload(int containerId, List<LogEntry> entries) implements CustomPacketPayload {
    public static final Type<LogbookPayload> TYPE = new Type<>(new ResourceLocation(NuclearSQ.MODID, "logbook_append"));
    public static final StreamCodec<PacketBuffer, LogbookPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, LogbookPayload::containerId, LogEntry.LIST_CODEC, LogbookPayload::entries, LogbookPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
