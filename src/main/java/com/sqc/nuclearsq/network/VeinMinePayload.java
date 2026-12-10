package com.sqc.nuclearsq.network;

import com.sqc.nuclearsq.NuclearSQ;

import io.netty.buffer.ByteBuf;
import com.sqc.nuclearsq.compat.dfu.ByteBufCodecs;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import com.sqc.nuclearsq.compat.net.CustomPacketPayload;
import net.minecraft.util.ResourceLocation;

public record VeinMinePayload(boolean held) implements CustomPacketPayload {
    public static final Type<VeinMinePayload> TYPE =
            new Type<>(new ResourceLocation(NuclearSQ.MODID, "vein_mine"));
    public static final StreamCodec<ByteBuf, VeinMinePayload> STREAM_CODEC =
            ByteBufCodecs.BOOL.map(VeinMinePayload::new, VeinMinePayload::held);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
