package com.sqc.nuclearsq.compat.net;

import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import net.minecraft.network.PacketBuffer;

import java.util.function.BiConsumer;

/** same calls as NeoForge's PayloadRegistrar; everything rides one 1.12 SimpleNetworkWrapper channel */
public final class PayloadRegistrar {
    public <T extends CustomPacketPayload> PayloadRegistrar playToClient(CustomPacketPayload.Type<T> type, StreamCodec<? super PacketBuffer, T> codec, BiConsumer<T, IPayloadContext> handler) {
        PacketDistributor.register(type, codec, handler, true, false); return this;
    }
    public <T extends CustomPacketPayload> PayloadRegistrar playToServer(CustomPacketPayload.Type<T> type, StreamCodec<? super PacketBuffer, T> codec, BiConsumer<T, IPayloadContext> handler) {
        PacketDistributor.register(type, codec, handler, false, true); return this;
    }
    public <T extends CustomPacketPayload> PayloadRegistrar playBidirectional(CustomPacketPayload.Type<T> type, StreamCodec<? super PacketBuffer, T> codec, BiConsumer<T, IPayloadContext> handler) {
        PacketDistributor.register(type, codec, handler, true, true); return this;
    }
    public PayloadRegistrar optional() { return this; }
}
