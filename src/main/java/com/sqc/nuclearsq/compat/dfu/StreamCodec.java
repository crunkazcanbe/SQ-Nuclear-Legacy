package com.sqc.nuclearsq.compat.dfu;

import java.util.function.Function;

/** 1.21 network StreamCodec over netty buffers (we always pass a PacketBuffer) */
public interface StreamCodec<B, V> extends StreamDecoder<B, V>, StreamEncoder<B, V> {
    static <B, V> StreamCodec<B, V> of(StreamEncoder<B, V> enc, StreamDecoder<B, V> dec) {
        return new StreamCodec<>() {
            public V decode(B b) { return dec.decode(b); }
            public void encode(B b, V v) { enc.encode(b, v); }
        };
    }
    /** ofMember: encoder is (value, buf) -> ... */
    static <B, V> StreamCodec<B, V> ofMember(StreamMemberEncoder<B, V> enc, StreamDecoder<B, V> dec) {
        return of((b, v) -> enc.encode(v, b), dec);
    }
    static <B, V> StreamCodec<B, V> unit(V value) { return of((b, v) -> {}, b -> value); }

    default <O> StreamCodec<B, O> map(Function<? super V, ? extends O> to, Function<? super O, ? extends V> from) {
        StreamCodec<B, V> self = this;
        return of((b, o) -> self.encode(b, from.apply(o)), b -> to.apply(self.decode(b)));
    }
    default <O> O apply(Function<? super StreamCodec<B, V>, O> op) { return op.apply(this); }
    @SuppressWarnings("unchecked")
    default <S extends B> StreamCodec<S, V> cast() { return (StreamCodec<S, V>) this; }
    default <U> StreamCodec<B, U> dispatch(Function<? super U, ? extends V> type, Function<? super V, ? extends StreamCodec<? super B, ? extends U>> codec) {
        StreamCodec<B, V> self = this;
        return new StreamCodec<>() {
            @SuppressWarnings("unchecked")
            public U decode(B b) { V t = self.decode(b); return (U) codec.apply(t).decode(b); }
            @SuppressWarnings("unchecked")
            public void encode(B b, U u) { V t = type.apply(u); self.encode(b, t); ((StreamCodec<B, U>) codec.apply(t)).encode(b, u); }
        };
    }

    static <B, C, T1> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1, Fn.F1<T1, C> ctor) {
        return of((b, v) -> { c1.encode(b, g1.apply(v)); }, b -> { T1 v1 = c1.decode(b); return ctor.apply(v1); });
    }
    static <B, C, T1, T2> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1, StreamCodec<? super B, T2> c2, Function<C, T2> g2, Fn.F2<T1, T2, C> ctor) {
        return of((b, v) -> { c1.encode(b, g1.apply(v)); c2.encode(b, g2.apply(v)); }, b -> { T1 v1 = c1.decode(b); T2 v2 = c2.decode(b); return ctor.apply(v1, v2); });
    }
    static <B, C, T1, T2, T3> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1, StreamCodec<? super B, T2> c2, Function<C, T2> g2, StreamCodec<? super B, T3> c3, Function<C, T3> g3, Fn.F3<T1, T2, T3, C> ctor) {
        return of((b, v) -> { c1.encode(b, g1.apply(v)); c2.encode(b, g2.apply(v)); c3.encode(b, g3.apply(v)); }, b -> { T1 v1 = c1.decode(b); T2 v2 = c2.decode(b); T3 v3 = c3.decode(b); return ctor.apply(v1, v2, v3); });
    }
    static <B, C, T1, T2, T3, T4> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1, StreamCodec<? super B, T2> c2, Function<C, T2> g2, StreamCodec<? super B, T3> c3, Function<C, T3> g3, StreamCodec<? super B, T4> c4, Function<C, T4> g4, Fn.F4<T1, T2, T3, T4, C> ctor) {
        return of((b, v) -> { c1.encode(b, g1.apply(v)); c2.encode(b, g2.apply(v)); c3.encode(b, g3.apply(v)); c4.encode(b, g4.apply(v)); }, b -> { T1 v1 = c1.decode(b); T2 v2 = c2.decode(b); T3 v3 = c3.decode(b); T4 v4 = c4.decode(b); return ctor.apply(v1, v2, v3, v4); });
    }
    static <B, C, T1, T2, T3, T4, T5> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1, StreamCodec<? super B, T2> c2, Function<C, T2> g2, StreamCodec<? super B, T3> c3, Function<C, T3> g3, StreamCodec<? super B, T4> c4, Function<C, T4> g4, StreamCodec<? super B, T5> c5, Function<C, T5> g5, Fn.F5<T1, T2, T3, T4, T5, C> ctor) {
        return of((b, v) -> { c1.encode(b, g1.apply(v)); c2.encode(b, g2.apply(v)); c3.encode(b, g3.apply(v)); c4.encode(b, g4.apply(v)); c5.encode(b, g5.apply(v)); }, b -> { T1 v1 = c1.decode(b); T2 v2 = c2.decode(b); T3 v3 = c3.decode(b); T4 v4 = c4.decode(b); T5 v5 = c5.decode(b); return ctor.apply(v1, v2, v3, v4, v5); });
    }
    static <B, C, T1, T2, T3, T4, T5, T6> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1, StreamCodec<? super B, T2> c2, Function<C, T2> g2, StreamCodec<? super B, T3> c3, Function<C, T3> g3, StreamCodec<? super B, T4> c4, Function<C, T4> g4, StreamCodec<? super B, T5> c5, Function<C, T5> g5, StreamCodec<? super B, T6> c6, Function<C, T6> g6, Fn.F6<T1, T2, T3, T4, T5, T6, C> ctor) {
        return of((b, v) -> { c1.encode(b, g1.apply(v)); c2.encode(b, g2.apply(v)); c3.encode(b, g3.apply(v)); c4.encode(b, g4.apply(v)); c5.encode(b, g5.apply(v)); c6.encode(b, g6.apply(v)); }, b -> { T1 v1 = c1.decode(b); T2 v2 = c2.decode(b); T3 v3 = c3.decode(b); T4 v4 = c4.decode(b); T5 v5 = c5.decode(b); T6 v6 = c6.decode(b); return ctor.apply(v1, v2, v3, v4, v5, v6); });
    }
    static <B, C, T1, T2, T3, T4, T5, T6, T7> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1, StreamCodec<? super B, T2> c2, Function<C, T2> g2, StreamCodec<? super B, T3> c3, Function<C, T3> g3, StreamCodec<? super B, T4> c4, Function<C, T4> g4, StreamCodec<? super B, T5> c5, Function<C, T5> g5, StreamCodec<? super B, T6> c6, Function<C, T6> g6, StreamCodec<? super B, T7> c7, Function<C, T7> g7, Fn.F7<T1, T2, T3, T4, T5, T6, T7, C> ctor) {
        return of((b, v) -> { c1.encode(b, g1.apply(v)); c2.encode(b, g2.apply(v)); c3.encode(b, g3.apply(v)); c4.encode(b, g4.apply(v)); c5.encode(b, g5.apply(v)); c6.encode(b, g6.apply(v)); c7.encode(b, g7.apply(v)); }, b -> { T1 v1 = c1.decode(b); T2 v2 = c2.decode(b); T3 v3 = c3.decode(b); T4 v4 = c4.decode(b); T5 v5 = c5.decode(b); T6 v6 = c6.decode(b); T7 v7 = c7.decode(b); return ctor.apply(v1, v2, v3, v4, v5, v6, v7); });
    }
    static <B, C, T1, T2, T3, T4, T5, T6, T7, T8> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1, StreamCodec<? super B, T2> c2, Function<C, T2> g2, StreamCodec<? super B, T3> c3, Function<C, T3> g3, StreamCodec<? super B, T4> c4, Function<C, T4> g4, StreamCodec<? super B, T5> c5, Function<C, T5> g5, StreamCodec<? super B, T6> c6, Function<C, T6> g6, StreamCodec<? super B, T7> c7, Function<C, T7> g7, StreamCodec<? super B, T8> c8, Function<C, T8> g8, Fn.F8<T1, T2, T3, T4, T5, T6, T7, T8, C> ctor) {
        return of((b, v) -> { c1.encode(b, g1.apply(v)); c2.encode(b, g2.apply(v)); c3.encode(b, g3.apply(v)); c4.encode(b, g4.apply(v)); c5.encode(b, g5.apply(v)); c6.encode(b, g6.apply(v)); c7.encode(b, g7.apply(v)); c8.encode(b, g8.apply(v)); }, b -> { T1 v1 = c1.decode(b); T2 v2 = c2.decode(b); T3 v3 = c3.decode(b); T4 v4 = c4.decode(b); T5 v5 = c5.decode(b); T6 v6 = c6.decode(b); T7 v7 = c7.decode(b); T8 v8 = c8.decode(b); return ctor.apply(v1, v2, v3, v4, v5, v6, v7, v8); });
    }
}
