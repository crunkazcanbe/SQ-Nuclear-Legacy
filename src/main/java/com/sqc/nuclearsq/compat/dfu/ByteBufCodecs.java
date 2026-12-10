package com.sqc.nuclearsq.compat.dfu;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;

import java.io.IOException;
import java.util.*;
import java.util.function.Function;
import java.util.function.IntFunction;

/** 1.21 ByteBufCodecs subset on 1.12 PacketBuffer */
public final class ByteBufCodecs {
    private ByteBufCodecs() {}
    static PacketBuffer pb(ByteBuf b) { return b instanceof PacketBuffer p ? p : new PacketBuffer(b); }

    public static final StreamCodec<ByteBuf, Boolean> BOOL = StreamCodec.of(ByteBuf::writeBoolean, ByteBuf::readBoolean);
    public static final StreamCodec<ByteBuf, Byte> BYTE = StreamCodec.of((b, v) -> b.writeByte(v), ByteBuf::readByte);
    public static final StreamCodec<ByteBuf, Short> SHORT = StreamCodec.of((b, v) -> b.writeShort(v), ByteBuf::readShort);
    public static final StreamCodec<ByteBuf, Integer> INT = StreamCodec.of(ByteBuf::writeInt, ByteBuf::readInt);
    public static final StreamCodec<ByteBuf, Long> LONG = StreamCodec.of(ByteBuf::writeLong, ByteBuf::readLong);
    public static final StreamCodec<ByteBuf, Float> FLOAT = StreamCodec.of(ByteBuf::writeFloat, ByteBuf::readFloat);
    public static final StreamCodec<ByteBuf, Double> DOUBLE = StreamCodec.of(ByteBuf::writeDouble, ByteBuf::readDouble);
    public static final StreamCodec<ByteBuf, Integer> VAR_INT = StreamCodec.of((b, v) -> pb(b).writeVarInt(v), b -> pb(b).readVarInt());
    public static final StreamCodec<ByteBuf, Long> VAR_LONG = StreamCodec.of((b, v) -> pb(b).writeVarLong(v), b -> pb(b).readVarLong());
    public static final StreamCodec<ByteBuf, String> STRING_UTF8 = stringUtf8(32767);
    public static final StreamCodec<ByteBuf, byte[]> BYTE_ARRAY = byteArray(Integer.MAX_VALUE);
    public static final StreamCodec<ByteBuf, NBTTagCompound> COMPOUND_TAG = StreamCodec.of((b, v) -> pb(b).writeCompoundTag(v), b -> {
        try { return pb(b).readCompoundTag(); } catch (IOException e) { throw new IllegalStateException(e); }
    });
    public static final StreamCodec<ByteBuf, Optional<NBTTagCompound>> OPTIONAL_COMPOUND_TAG = optional(COMPOUND_TAG);

    public static StreamCodec<ByteBuf, String> stringUtf8(int max) {
        return StreamCodec.of((b, v) -> pb(b).writeString(v), b -> pb(b).readString(max));
    }
    public static StreamCodec<ByteBuf, byte[]> byteArray(int max) {
        return StreamCodec.of((b, v) -> pb(b).writeByteArray(v), b -> pb(b).readByteArray(max));
    }

    public static <B extends ByteBuf, V> StreamCodec<B, Optional<V>> optional(StreamCodec<? super B, V> c) {
        return StreamCodec.of((b, v) -> { b.writeBoolean(v.isPresent()); v.ifPresent(x -> c.encode(b, x)); },
                b -> b.readBoolean() ? Optional.of(c.decode(b)) : Optional.empty());
    }

    public static <B extends ByteBuf, V, C extends Collection<V>> StreamCodec<B, C> collection(IntFunction<C> factory, StreamCodec<? super B, V> c, int max) {
        return StreamCodec.of((b, col) -> { pb(b).writeVarInt(col.size()); for (V v : col) c.encode(b, v); }, b -> {
            int n = pb(b).readVarInt();
            if (n > max) throw new IllegalStateException(n + " elements exceeds max " + max);
            C col = factory.apply(Math.min(n, 65536));
            for (int i = 0; i < n; i++) col.add(c.decode(b));
            return col;
        });
    }
    public static <B extends ByteBuf, V, C extends Collection<V>> StreamCodec<B, C> collection(IntFunction<C> factory, StreamCodec<? super B, V> c) {
        return collection(factory, c, Integer.MAX_VALUE);
    }
    public static <B extends ByteBuf, V> Function<StreamCodec<? super B, V>, StreamCodec<B, List<V>>> list() {
        return c -> collection(ArrayList::new, c);
    }
    public static <B extends ByteBuf, V> Function<StreamCodec<? super B, V>, StreamCodec<B, List<V>>> list(int max) {
        return c -> collection(ArrayList::new, c, max);
    }
    public static <B extends ByteBuf, K, V, M extends Map<K, V>> StreamCodec<B, M> map(IntFunction<? extends M> factory, StreamCodec<? super B, K> k, StreamCodec<? super B, V> v) {
        return map(factory, k, v, Integer.MAX_VALUE);
    }
    public static <B extends ByteBuf, K, V, M extends Map<K, V>> StreamCodec<B, M> map(IntFunction<? extends M> factory, StreamCodec<? super B, K> k, StreamCodec<? super B, V> v, int max) {
        return StreamCodec.of((b, m) -> { pb(b).writeVarInt(m.size()); m.forEach((kk, vv) -> { k.encode(b, kk); v.encode(b, vv); }); }, b -> {
            int n = pb(b).readVarInt();
            if (n > max) throw new IllegalStateException(n + " entries exceeds max " + max);
            M m = factory.apply(Math.min(n, 65536));
            for (int i = 0; i < n; i++) m.put(k.decode(b), v.decode(b));
            return m;
        });
    }
}
