package com.sqc.nuclearsq.compat.dfu;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Optional;
import java.util.function.Function;

/** a codec for one or more named fields inside a json object */
public abstract class MapCodec<A> {
    public abstract A readMap(JsonObject o);
    public abstract void writeMap(A a, JsonObject o);

    public static <A> MapCodec<A> field(Codec<A> c, String name) {
        return new MapCodec<>() {
            public A readMap(JsonObject o) {
                JsonElement e = o.get(name);
                if (e == null) throw new IllegalStateException("No key " + name + " in " + o);
                return c.read(e);
            }
            public void writeMap(A a, JsonObject o) { o.add(name, c.write(a)); }
        };
    }
    public static <A> MapCodec<Optional<A>> optional(Codec<A> c, String name) {
        return new MapCodec<>() {
            public Optional<A> readMap(JsonObject o) { JsonElement e = o.get(name); return e == null || e.isJsonNull() ? Optional.empty() : Optional.of(c.read(e)); }
            public void writeMap(Optional<A> a, JsonObject o) { a.ifPresent(v -> o.add(name, c.write(v))); }
        };
    }
    public <B> MapCodec<B> xmap(Function<? super A, ? extends B> to, Function<? super B, ? extends A> from) {
        MapCodec<A> self = this;
        return new MapCodec<>() {
            public B readMap(JsonObject o) { return to.apply(self.readMap(o)); }
            public void writeMap(B b, JsonObject o) { self.writeMap(from.apply(b), o); }
        };
    }
    public <O> RecordCodecBuilder.Field<O, A> forGetter(Function<O, A> getter) { return new RecordCodecBuilder.Field<>(this, getter); }
    public MapCodec<A> validate(Function<? super A, DataResult<A>> check) {
        MapCodec<A> self = this;
        return new MapCodec<>() {
            public A readMap(JsonObject o) { return check.apply(self.readMap(o)).getOrThrow(); }
            public void writeMap(A a, JsonObject o) { self.writeMap(check.apply(a).getOrThrow(), o); }
        };
    }
    public Codec<A> codec() {
        MapCodec<A> self = this;
        return Codec.of(e -> self.readMap(e.getAsJsonObject()), a -> { JsonObject o = new JsonObject(); self.writeMap(a, o); return o; });
    }
    public static <A> MapCodec<A> unit(A value) {
        return new MapCodec<>() { public A readMap(JsonObject o) { return value; } public void writeMap(A a, JsonObject o) {} };
    }
}
