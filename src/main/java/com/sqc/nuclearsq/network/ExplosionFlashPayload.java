package com.sqc.nuclearsq.network;

import com.sqc.nuclearsq.NuclearSQ;

import io.netty.buffer.ByteBuf;
import com.sqc.nuclearsq.compat.dfu.ByteBufCodecs;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import com.sqc.nuclearsq.compat.net.CustomPacketPayload;
import net.minecraft.util.ResourceLocation;

public record ExplosionFlashPayload(int ticks, double x, double y, double z, float range) implements CustomPacketPayload {
    public static final Type<ExplosionFlashPayload> TYPE =
            new Type<>(new ResourceLocation(NuclearSQ.MODID, "explosion_flash"));
    public static final StreamCodec<ByteBuf, ExplosionFlashPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, ExplosionFlashPayload::ticks,
                    ByteBufCodecs.DOUBLE, ExplosionFlashPayload::x, ByteBufCodecs.DOUBLE, ExplosionFlashPayload::y,
                    ByteBufCodecs.DOUBLE, ExplosionFlashPayload::z, ByteBufCodecs.FLOAT, ExplosionFlashPayload::range,
                    ExplosionFlashPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
