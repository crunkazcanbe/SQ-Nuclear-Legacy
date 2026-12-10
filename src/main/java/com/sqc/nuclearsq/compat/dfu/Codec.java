package com.sqc.nuclearsq.compat.dfu;

import com.google.gson.*;

import java.nio.ByteBuffer;
import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;

/** Mojang DFU Codec subset over Gson trees (1.12 has no DFU) */
public interface Codec<A> {
    A read(JsonElement e);               // throws on bad input
    JsonElement write(A a);

    default <T> DataResult<A> parse(Ops<T> ops, T input) {
        try { return DataResult.success(read(ops.toJson(input))); }
        catch (RuntimeException ex) { return DataResult.error(() -> String.valueOf(ex.getMessage())); }
    }
    default <T> DataResult<Pair<A, T>> decode(Ops<T> ops, T input) {
        return parse(ops, input).map(a -> Pair.of(a, input));
    }
    default <T> DataResult<T> encodeStart(Ops<T> ops, A value) {
        try { return DataResult.success(ops.fromJson(write(value))); }
        catch (RuntimeException ex) { return DataResult.error(() -> String.valueOf(ex.getMessage())); }
    }
    default <T> DataResult<T> encode(A value, Ops<T> ops, T prefix) { return encodeStart(ops, value); }

    default MapCodec<A> fieldOf(String name) { return MapCodec.field(this, name); }
    default MapCodec<Optional<A>> optionalFieldOf(String name) { return MapCodec.optional(this, name); }
    default MapCodec<A> optionalFieldOf(String name, A def) {
        return MapCodec.optional(this, name).xmap(o -> o.orElse(def), a -> Objects.equals(a, def) ? Optional.empty() : Optional.of(a));
    }
    default MapCodec<A> lenientOptionalFieldOf(String name, A def) { return optionalFieldOf(name, def); }
    default MapCodec<Optional<A>> lenientOptionalFieldOf(String name) { return optionalFieldOf(name); }

    default Codec<List<A>> listOf() { return listOf(0, Integer.MAX_VALUE); }
    default Codec<List<A>> listOf(int min, int max) {
        Codec<A> self = this;
        return of(e -> {
            List<A> out = new ArrayList<>();
            for (JsonElement x : e.getAsJsonArray()) out.add(self.read(x));
            if (out.size() < min || out.size() > max) throw new IllegalStateException("list size " + out.size() + " not in " + min + ".." + max);
            return List.copyOf(out);
        }, l -> { JsonArray a = new JsonArray(); for (A x : l) a.add(self.write(x)); return a; });
    }
    default Codec<Set<A>> setOf() { return listOf().xmap(LinkedHashSet::new, ArrayList::new); }

    default <B> Codec<B> xmap(Function<? super A, ? extends B> to, Function<? super B, ? extends A> from) {
        Codec<A> self = this;
        return of(e -> to.apply(self.read(e)), b -> self.write(from.apply(b)));
    }
    default <B> Codec<B> flatXmap(Function<? super A, DataResult<B>> to, Function<? super B, DataResult<A>> from) {
        Codec<A> self = this;
        return of(e -> to.apply(self.read(e)).getOrThrow(), b -> self.write(from.apply(b).getOrThrow()));
    }
    default <B> Codec<B> comapFlatMap(Function<? super A, DataResult<B>> to, Function<? super B, ? extends A> from) {
        Codec<A> self = this;
        return of(e -> to.apply(self.read(e)).getOrThrow(), b -> self.write(from.apply(b)));
    }
    default <B> Codec<B> flatComapMap(Function<? super A, ? extends B> to, Function<? super B, DataResult<A>> from) {
        Codec<A> self = this;
        return of(e -> to.apply(self.read(e)), b -> self.write(from.apply(b).getOrThrow()));
    }
    @SuppressWarnings("unchecked")
    default <E> Codec<E> dispatch(String typeKey, Function<? super E, ? extends A> type, Function<? super A, ? extends MapCodec<? extends E>> codec) {
        Codec<A> self = this;
        return of(e -> {
            JsonObject o = e.getAsJsonObject();
            A t = self.read(o.get(typeKey));
            return ((MapCodec<E>) codec.apply(t)).readMap(o);
        }, v -> {
            A t = type.apply(v);
            JsonObject o = new JsonObject();
            ((MapCodec<E>) codec.apply(t)).writeMap(v, o);
            o.add(typeKey, self.write(t));
            return o;
        });
    }
    default <E> Codec<E> dispatch(Function<? super E, ? extends A> type, Function<? super A, ? extends MapCodec<? extends E>> codec) {
        return dispatch("type", type, codec);
    }
    default MapCodec<A> mapCodecView() { return null; }
    default Codec<A> validate(Function<? super A, DataResult<A>> check) { return flatXmap(check, check); }

    static <A> Codec<A> of(Function<JsonElement, A> r, Function<A, JsonElement> w) {
        return new Codec<>() {
            public A read(JsonElement e) { return r.apply(e); }
            public JsonElement write(A a) { return w.apply(a); }
        };
    }
    static <A> Codec<A> unit(A value) { return of(e -> value, a -> new JsonObject()); }
    static <A> Codec<A> unit(Supplier<A> value) { return of(e -> value.get(), a -> new JsonObject()); }
    static <A> Codec<A> lazyInitialized(Supplier<Codec<A>> s) { return of(e -> s.get().read(e), a -> s.get().write(a)); }

    Codec<Integer> INT = of(JsonElement::getAsInt, JsonPrimitive::new);
    Codec<Long> LONG = of(JsonElement::getAsLong, JsonPrimitive::new);
    Codec<Float> FLOAT = of(JsonElement::getAsFloat, JsonPrimitive::new);
    Codec<Double> DOUBLE = of(JsonElement::getAsDouble, JsonPrimitive::new);
    Codec<Short> SHORT = of(JsonElement::getAsShort, JsonPrimitive::new);
    Codec<Byte> BYTE = of(JsonElement::getAsByte, JsonPrimitive::new);
    Codec<Boolean> BOOL = of(e -> e.getAsJsonPrimitive().isBoolean() ? e.getAsBoolean() : e.getAsInt() != 0, JsonPrimitive::new);
    Codec<String> STRING = of(JsonElement::getAsString, JsonPrimitive::new);
    Codec<ByteBuffer> BYTE_BUFFER = of(e -> ByteBuffer.wrap(Base64.getDecoder().decode(e.getAsString())), b -> {
        ByteBuffer d = b.duplicate(); byte[] a = new byte[d.remaining()]; d.get(a); return new JsonPrimitive(Base64.getEncoder().encodeToString(a));
    });

    static Codec<String> string(int min, int max) {
        return STRING.xmap(s -> { if (s.length() < min || s.length() > max) throw new IllegalStateException("string length " + s.length()); return s; }, s -> s);
    }
    static Codec<Integer> intRange(int min, int max) {
        return INT.xmap(v -> { if (v < min || v > max) throw new IllegalStateException("value " + v + " outside of [" + min + "-" + max + "]"); return v; }, v -> v);
    }
    static Codec<Float> floatRange(float min, float max) {
        return FLOAT.xmap(v -> { if (v < min || v > max) throw new IllegalStateException("value " + v + " outside of [" + min + "-" + max + "]"); return v; }, v -> v);
    }
    static Codec<Double> doubleRange(double min, double max) {
        return DOUBLE.xmap(v -> { if (v < min || v > max) throw new IllegalStateException("value " + v + " outside of [" + min + "-" + max + "]"); return v; }, v -> v);
    }
    static <K, V> Codec<Map<K, V>> unboundedMap(Codec<K> key, Codec<V> value) {
        return of(e -> {
            Map<K, V> m = new LinkedHashMap<>();
            for (var en : e.getAsJsonObject().entrySet()) m.put(key.read(new JsonPrimitive(en.getKey())), value.read(en.getValue()));
            return m;
        }, m -> {
            JsonObject o = new JsonObject();
            for (var en : m.entrySet()) o.add(key.write(en.getKey()).getAsString(), value.write(en.getValue()));
            return o;
        });
    }
    static <F, S> Codec<Either<F, S>> either(Codec<F> first, Codec<S> second) {
        return of(e -> {
            try { return Either.left(first.read(e)); }
            catch (RuntimeException ex) { return Either.right(second.read(e)); }
        }, ei -> ei.map(first::write, second::write));
    }
}
