package com.sqc.nuclearsq.gamedata;

import com.sqc.nuclearsq.NuclearSQ;

import java.util.Map;
import java.util.Optional;

import io.netty.buffer.ByteBuf;
import com.sqc.nuclearsq.compat.dfu.ByteBufCodecs;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import com.sqc.nuclearsq.compat.net.CustomPacketPayload;
import net.minecraft.util.ResourceLocation;

public record GameDataPayload(Optional<String> cooling, Optional<String> particles, Map<String, String> multiblocks)
        implements CustomPacketPayload {
    public static final GameDataPayload EMPTY = new GameDataPayload(Optional.empty(), Optional.empty(), Map.of());

    private static final StreamCodec<ByteBuf, String> TEXT = ByteBufCodecs.stringUtf8(1 << 20);

    public static final Type<GameDataPayload> TYPE = new Type<>(new ResourceLocation(NuclearSQ.MODID, "game_data"));
    public static final StreamCodec<ByteBuf, GameDataPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(TEXT), GameDataPayload::cooling,
            ByteBufCodecs.optional(TEXT), GameDataPayload::particles,
            ByteBufCodecs.map(java.util.HashMap::new, ByteBufCodecs.STRING_UTF8, TEXT), GameDataPayload::multiblocks,
            GameDataPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
