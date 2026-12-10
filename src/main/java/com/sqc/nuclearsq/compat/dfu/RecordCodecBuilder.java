package com.sqc.nuclearsq.compat.dfu;

import com.google.gson.JsonObject;

import java.util.function.BiConsumer;
import java.util.function.Function;

/** RecordCodecBuilder.create(i -> i.group(a.fieldOf(..).forGetter(..), ...).apply(i, Ctor::new)) */
public final class RecordCodecBuilder {
    private RecordCodecBuilder() {}

    public static final class Field<O, A> {
        final MapCodec<A> codec; final Function<O, A> getter;
        Field(MapCodec<A> codec, Function<O, A> getter) { this.codec = codec; this.getter = getter; }
        void write(O v, JsonObject o) { codec.writeMap(getter.apply(v), o); }
    }

    public static final class App<O> {
        final Function<JsonObject, O> read; final BiConsumer<O, JsonObject> write;
        App(Function<JsonObject, O> read, BiConsumer<O, JsonObject> write) { this.read = read; this.write = write; }
    }

    public static final class Instance<O> {
        public <T1> Group1<O, T1> group(Field<O, T1> f1) { return new Group1<>(f1); }
        public <T1, T2> Group2<O, T1, T2> group(Field<O, T1> f1, Field<O, T2> f2) { return new Group2<>(f1, f2); }
        public <T1, T2, T3> Group3<O, T1, T2, T3> group(Field<O, T1> f1, Field<O, T2> f2, Field<O, T3> f3) { return new Group3<>(f1, f2, f3); }
        public <T1, T2, T3, T4> Group4<O, T1, T2, T3, T4> group(Field<O, T1> f1, Field<O, T2> f2, Field<O, T3> f3, Field<O, T4> f4) { return new Group4<>(f1, f2, f3, f4); }
        public <T1, T2, T3, T4, T5> Group5<O, T1, T2, T3, T4, T5> group(Field<O, T1> f1, Field<O, T2> f2, Field<O, T3> f3, Field<O, T4> f4, Field<O, T5> f5) { return new Group5<>(f1, f2, f3, f4, f5); }
        public <T1, T2, T3, T4, T5, T6> Group6<O, T1, T2, T3, T4, T5, T6> group(Field<O, T1> f1, Field<O, T2> f2, Field<O, T3> f3, Field<O, T4> f4, Field<O, T5> f5, Field<O, T6> f6) { return new Group6<>(f1, f2, f3, f4, f5, f6); }
        public <T1, T2, T3, T4, T5, T6, T7> Group7<O, T1, T2, T3, T4, T5, T6, T7> group(Field<O, T1> f1, Field<O, T2> f2, Field<O, T3> f3, Field<O, T4> f4, Field<O, T5> f5, Field<O, T6> f6, Field<O, T7> f7) { return new Group7<>(f1, f2, f3, f4, f5, f6, f7); }
        public <T1, T2, T3, T4, T5, T6, T7, T8> Group8<O, T1, T2, T3, T4, T5, T6, T7, T8> group(Field<O, T1> f1, Field<O, T2> f2, Field<O, T3> f3, Field<O, T4> f4, Field<O, T5> f5, Field<O, T6> f6, Field<O, T7> f7, Field<O, T8> f8) { return new Group8<>(f1, f2, f3, f4, f5, f6, f7, f8); }
        public <T1, T2, T3, T4, T5, T6, T7, T8, T9> Group9<O, T1, T2, T3, T4, T5, T6, T7, T8, T9> group(Field<O, T1> f1, Field<O, T2> f2, Field<O, T3> f3, Field<O, T4> f4, Field<O, T5> f5, Field<O, T6> f6, Field<O, T7> f7, Field<O, T8> f8, Field<O, T9> f9) { return new Group9<>(f1, f2, f3, f4, f5, f6, f7, f8, f9); }
        public <T1, T2, T3, T4, T5, T6, T7, T8, T9, T10> Group10<O, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10> group(Field<O, T1> f1, Field<O, T2> f2, Field<O, T3> f3, Field<O, T4> f4, Field<O, T5> f5, Field<O, T6> f6, Field<O, T7> f7, Field<O, T8> f8, Field<O, T9> f9, Field<O, T10> f10) { return new Group10<>(f1, f2, f3, f4, f5, f6, f7, f8, f9, f10); }
        public <T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11> Group11<O, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11> group(Field<O, T1> f1, Field<O, T2> f2, Field<O, T3> f3, Field<O, T4> f4, Field<O, T5> f5, Field<O, T6> f6, Field<O, T7> f7, Field<O, T8> f8, Field<O, T9> f9, Field<O, T10> f10, Field<O, T11> f11) { return new Group11<>(f1, f2, f3, f4, f5, f6, f7, f8, f9, f10, f11); }
        public <T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12> Group12<O, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12> group(Field<O, T1> f1, Field<O, T2> f2, Field<O, T3> f3, Field<O, T4> f4, Field<O, T5> f5, Field<O, T6> f6, Field<O, T7> f7, Field<O, T8> f8, Field<O, T9> f9, Field<O, T10> f10, Field<O, T11> f11, Field<O, T12> f12) { return new Group12<>(f1, f2, f3, f4, f5, f6, f7, f8, f9, f10, f11, f12); }
        public <A> App<O> point(A a) { throw new UnsupportedOperationException(); }
    }

    public static final class Group1<O, T1> {
        final Field<O, T1> f1;
        Group1(Field<O, T1> f1) { this.f1 = f1; }
        public App<O> apply(Instance<O> i, Fn.F1<T1, O> ctor) {
            return new App<>(o -> ctor.apply(f1.codec.readMap(o)), (v, o) -> { f1.write(v, o); });
        }
    }
    public static final class Group2<O, T1, T2> {
        final Field<O, T1> f1; final Field<O, T2> f2;
        Group2(Field<O, T1> f1, Field<O, T2> f2) { this.f1 = f1; this.f2 = f2; }
        public App<O> apply(Instance<O> i, Fn.F2<T1, T2, O> ctor) {
            return new App<>(o -> ctor.apply(f1.codec.readMap(o), f2.codec.readMap(o)), (v, o) -> { f1.write(v, o); f2.write(v, o); });
        }
    }
    public static final class Group3<O, T1, T2, T3> {
        final Field<O, T1> f1; final Field<O, T2> f2; final Field<O, T3> f3;
        Group3(Field<O, T1> f1, Field<O, T2> f2, Field<O, T3> f3) { this.f1 = f1; this.f2 = f2; this.f3 = f3; }
        public App<O> apply(Instance<O> i, Fn.F3<T1, T2, T3, O> ctor) {
            return new App<>(o -> ctor.apply(f1.codec.readMap(o), f2.codec.readMap(o), f3.codec.readMap(o)), (v, o) -> { f1.write(v, o); f2.write(v, o); f3.write(v, o); });
        }
    }
    public static final class Group4<O, T1, T2, T3, T4> {
        final Field<O, T1> f1; final Field<O, T2> f2; final Field<O, T3> f3; final Field<O, T4> f4;
        Group4(Field<O, T1> f1, Field<O, T2> f2, Field<O, T3> f3, Field<O, T4> f4) { this.f1 = f1; this.f2 = f2; this.f3 = f3; this.f4 = f4; }
        public App<O> apply(Instance<O> i, Fn.F4<T1, T2, T3, T4, O> ctor) {
            return new App<>(o -> ctor.apply(f1.codec.readMap(o), f2.codec.readMap(o), f3.codec.readMap(o), f4.codec.readMap(o)), (v, o) -> { f1.write(v, o); f2.write(v, o); f3.write(v, o); f4.write(v, o); });
        }
    }
    public static final class Group5<O, T1, T2, T3, T4, T5> {
        final Field<O, T1> f1; final Field<O, T2> f2; final Field<O, T3> f3; final Field<O, T4> f4; final Field<O, T5> f5;
        Group5(Field<O, T1> f1, Field<O, T2> f2, Field<O, T3> f3, Field<O, T4> f4, Field<O, T5> f5) { this.f1 = f1; this.f2 = f2; this.f3 = f3; this.f4 = f4; this.f5 = f5; }
        public App<O> apply(Instance<O> i, Fn.F5<T1, T2, T3, T4, T5, O> ctor) {
            return new App<>(o -> ctor.apply(f1.codec.readMap(o), f2.codec.readMap(o), f3.codec.readMap(o), f4.codec.readMap(o), f5.codec.readMap(o)), (v, o) -> { f1.write(v, o); f2.write(v, o); f3.write(v, o); f4.write(v, o); f5.write(v, o); });
        }
    }
    public static final class Group6<O, T1, T2, T3, T4, T5, T6> {
        final Field<O, T1> f1; final Field<O, T2> f2; final Field<O, T3> f3; final Field<O, T4> f4; final Field<O, T5> f5; final Field<O, T6> f6;
        Group6(Field<O, T1> f1, Field<O, T2> f2, Field<O, T3> f3, Field<O, T4> f4, Field<O, T5> f5, Field<O, T6> f6) { this.f1 = f1; this.f2 = f2; this.f3 = f3; this.f4 = f4; this.f5 = f5; this.f6 = f6; }
        public App<O> apply(Instance<O> i, Fn.F6<T1, T2, T3, T4, T5, T6, O> ctor) {
            return new App<>(o -> ctor.apply(f1.codec.readMap(o), f2.codec.readMap(o), f3.codec.readMap(o), f4.codec.readMap(o), f5.codec.readMap(o), f6.codec.readMap(o)), (v, o) -> { f1.write(v, o); f2.write(v, o); f3.write(v, o); f4.write(v, o); f5.write(v, o); f6.write(v, o); });
        }
    }
    public static final class Group7<O, T1, T2, T3, T4, T5, T6, T7> {
        final Field<O, T1> f1; final Field<O, T2> f2; final Field<O, T3> f3; final Field<O, T4> f4; final Field<O, T5> f5; final Field<O, T6> f6; final Field<O, T7> f7;
        Group7(Field<O, T1> f1, Field<O, T2> f2, Field<O, T3> f3, Field<O, T4> f4, Field<O, T5> f5, Field<O, T6> f6, Field<O, T7> f7) { this.f1 = f1; this.f2 = f2; this.f3 = f3; this.f4 = f4; this.f5 = f5; this.f6 = f6; this.f7 = f7; }
        public App<O> apply(Instance<O> i, Fn.F7<T1, T2, T3, T4, T5, T6, T7, O> ctor) {
            return new App<>(o -> ctor.apply(f1.codec.readMap(o), f2.codec.readMap(o), f3.codec.readMap(o), f4.codec.readMap(o), f5.codec.readMap(o), f6.codec.readMap(o), f7.codec.readMap(o)), (v, o) -> { f1.write(v, o); f2.write(v, o); f3.write(v, o); f4.write(v, o); f5.write(v, o); f6.write(v, o); f7.write(v, o); });
        }
    }
    public static final class Group8<O, T1, T2, T3, T4, T5, T6, T7, T8> {
        final Field<O, T1> f1; final Field<O, T2> f2; final Field<O, T3> f3; final Field<O, T4> f4; final Field<O, T5> f5; final Field<O, T6> f6; final Field<O, T7> f7; final Field<O, T8> f8;
        Group8(Field<O, T1> f1, Field<O, T2> f2, Field<O, T3> f3, Field<O, T4> f4, Field<O, T5> f5, Field<O, T6> f6, Field<O, T7> f7, Field<O, T8> f8) { this.f1 = f1; this.f2 = f2; this.f3 = f3; this.f4 = f4; this.f5 = f5; this.f6 = f6; this.f7 = f7; this.f8 = f8; }
        public App<O> apply(Instance<O> i, Fn.F8<T1, T2, T3, T4, T5, T6, T7, T8, O> ctor) {
            return new App<>(o -> ctor.apply(f1.codec.readMap(o), f2.codec.readMap(o), f3.codec.readMap(o), f4.codec.readMap(o), f5.codec.readMap(o), f6.codec.readMap(o), f7.codec.readMap(o), f8.codec.readMap(o)), (v, o) -> { f1.write(v, o); f2.write(v, o); f3.write(v, o); f4.write(v, o); f5.write(v, o); f6.write(v, o); f7.write(v, o); f8.write(v, o); });
        }
    }
    public static final class Group9<O, T1, T2, T3, T4, T5, T6, T7, T8, T9> {
        final Field<O, T1> f1; final Field<O, T2> f2; final Field<O, T3> f3; final Field<O, T4> f4; final Field<O, T5> f5; final Field<O, T6> f6; final Field<O, T7> f7; final Field<O, T8> f8; final Field<O, T9> f9;
        Group9(Field<O, T1> f1, Field<O, T2> f2, Field<O, T3> f3, Field<O, T4> f4, Field<O, T5> f5, Field<O, T6> f6, Field<O, T7> f7, Field<O, T8> f8, Field<O, T9> f9) { this.f1 = f1; this.f2 = f2; this.f3 = f3; this.f4 = f4; this.f5 = f5; this.f6 = f6; this.f7 = f7; this.f8 = f8; this.f9 = f9; }
        public App<O> apply(Instance<O> i, Fn.F9<T1, T2, T3, T4, T5, T6, T7, T8, T9, O> ctor) {
            return new App<>(o -> ctor.apply(f1.codec.readMap(o), f2.codec.readMap(o), f3.codec.readMap(o), f4.codec.readMap(o), f5.codec.readMap(o), f6.codec.readMap(o), f7.codec.readMap(o), f8.codec.readMap(o), f9.codec.readMap(o)), (v, o) -> { f1.write(v, o); f2.write(v, o); f3.write(v, o); f4.write(v, o); f5.write(v, o); f6.write(v, o); f7.write(v, o); f8.write(v, o); f9.write(v, o); });
        }
    }
    public static final class Group10<O, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10> {
        final Field<O, T1> f1; final Field<O, T2> f2; final Field<O, T3> f3; final Field<O, T4> f4; final Field<O, T5> f5; final Field<O, T6> f6; final Field<O, T7> f7; final Field<O, T8> f8; final Field<O, T9> f9; final Field<O, T10> f10;
        Group10(Field<O, T1> f1, Field<O, T2> f2, Field<O, T3> f3, Field<O, T4> f4, Field<O, T5> f5, Field<O, T6> f6, Field<O, T7> f7, Field<O, T8> f8, Field<O, T9> f9, Field<O, T10> f10) { this.f1 = f1; this.f2 = f2; this.f3 = f3; this.f4 = f4; this.f5 = f5; this.f6 = f6; this.f7 = f7; this.f8 = f8; this.f9 = f9; this.f10 = f10; }
        public App<O> apply(Instance<O> i, Fn.F10<T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, O> ctor) {
            return new App<>(o -> ctor.apply(f1.codec.readMap(o), f2.codec.readMap(o), f3.codec.readMap(o), f4.codec.readMap(o), f5.codec.readMap(o), f6.codec.readMap(o), f7.codec.readMap(o), f8.codec.readMap(o), f9.codec.readMap(o), f10.codec.readMap(o)), (v, o) -> { f1.write(v, o); f2.write(v, o); f3.write(v, o); f4.write(v, o); f5.write(v, o); f6.write(v, o); f7.write(v, o); f8.write(v, o); f9.write(v, o); f10.write(v, o); });
        }
    }
    public static final class Group11<O, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11> {
        final Field<O, T1> f1; final Field<O, T2> f2; final Field<O, T3> f3; final Field<O, T4> f4; final Field<O, T5> f5; final Field<O, T6> f6; final Field<O, T7> f7; final Field<O, T8> f8; final Field<O, T9> f9; final Field<O, T10> f10; final Field<O, T11> f11;
        Group11(Field<O, T1> f1, Field<O, T2> f2, Field<O, T3> f3, Field<O, T4> f4, Field<O, T5> f5, Field<O, T6> f6, Field<O, T7> f7, Field<O, T8> f8, Field<O, T9> f9, Field<O, T10> f10, Field<O, T11> f11) { this.f1 = f1; this.f2 = f2; this.f3 = f3; this.f4 = f4; this.f5 = f5; this.f6 = f6; this.f7 = f7; this.f8 = f8; this.f9 = f9; this.f10 = f10; this.f11 = f11; }
        public App<O> apply(Instance<O> i, Fn.F11<T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, O> ctor) {
            return new App<>(o -> ctor.apply(f1.codec.readMap(o), f2.codec.readMap(o), f3.codec.readMap(o), f4.codec.readMap(o), f5.codec.readMap(o), f6.codec.readMap(o), f7.codec.readMap(o), f8.codec.readMap(o), f9.codec.readMap(o), f10.codec.readMap(o), f11.codec.readMap(o)), (v, o) -> { f1.write(v, o); f2.write(v, o); f3.write(v, o); f4.write(v, o); f5.write(v, o); f6.write(v, o); f7.write(v, o); f8.write(v, o); f9.write(v, o); f10.write(v, o); f11.write(v, o); });
        }
    }
    public static final class Group12<O, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12> {
        final Field<O, T1> f1; final Field<O, T2> f2; final Field<O, T3> f3; final Field<O, T4> f4; final Field<O, T5> f5; final Field<O, T6> f6; final Field<O, T7> f7; final Field<O, T8> f8; final Field<O, T9> f9; final Field<O, T10> f10; final Field<O, T11> f11; final Field<O, T12> f12;
        Group12(Field<O, T1> f1, Field<O, T2> f2, Field<O, T3> f3, Field<O, T4> f4, Field<O, T5> f5, Field<O, T6> f6, Field<O, T7> f7, Field<O, T8> f8, Field<O, T9> f9, Field<O, T10> f10, Field<O, T11> f11, Field<O, T12> f12) { this.f1 = f1; this.f2 = f2; this.f3 = f3; this.f4 = f4; this.f5 = f5; this.f6 = f6; this.f7 = f7; this.f8 = f8; this.f9 = f9; this.f10 = f10; this.f11 = f11; this.f12 = f12; }
        public App<O> apply(Instance<O> i, Fn.F12<T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, O> ctor) {
            return new App<>(o -> ctor.apply(f1.codec.readMap(o), f2.codec.readMap(o), f3.codec.readMap(o), f4.codec.readMap(o), f5.codec.readMap(o), f6.codec.readMap(o), f7.codec.readMap(o), f8.codec.readMap(o), f9.codec.readMap(o), f10.codec.readMap(o), f11.codec.readMap(o), f12.codec.readMap(o)), (v, o) -> { f1.write(v, o); f2.write(v, o); f3.write(v, o); f4.write(v, o); f5.write(v, o); f6.write(v, o); f7.write(v, o); f8.write(v, o); f9.write(v, o); f10.write(v, o); f11.write(v, o); f12.write(v, o); });
        }
    }

    public static <O> Codec<O> create(Function<Instance<O>, App<O>> builder) {
        App<O> app = builder.apply(new Instance<>());
        return Codec.of(e -> app.read.apply(e.getAsJsonObject()), v -> { JsonObject o = new JsonObject(); app.write.accept(v, o); return o; });
    }

    public static <O> MapCodec<O> mapCodec(Function<Instance<O>, App<O>> builder) {
        App<O> app = builder.apply(new Instance<>());
        return new MapCodec<>() {
            public O readMap(JsonObject o) { return app.read.apply(o); }
            public void writeMap(O v, JsonObject o) { app.write.accept(v, o); }
        };
    }
}
