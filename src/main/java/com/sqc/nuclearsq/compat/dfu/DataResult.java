package com.sqc.nuclearsq.compat.dfu;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

/** DFU DataResult subset */
public final class DataResult<A> {
    public record Error(String message) {}
    private final A value; private final String err;
    private DataResult(A v, String e) { value = v; err = e; }
    public static <A> DataResult<A> success(A v) { return new DataResult<>(v, null); }
    public static <A> DataResult<A> error(java.util.function.Supplier<String> msg) { return new DataResult<>(null, msg.get()); }
    public Optional<A> result() { return err == null ? Optional.ofNullable(value) : Optional.empty(); }
    public Optional<Error> error() { return err == null ? Optional.empty() : Optional.of(new Error(err)); }
    public boolean isSuccess() { return err == null; }
    public DataResult<A> ifSuccess(Consumer<? super A> c) { if (err == null) c.accept(value); return this; }
    public DataResult<A> ifError(Consumer<? super Error> c) { if (err != null) c.accept(new Error(err)); return this; }
    public boolean isError() { return err != null; }
    public A getOrThrow() { if (err != null) throw new IllegalStateException(err); return value; }
    public <E extends Throwable> A getOrThrow(Function<String, E> f) throws E { if (err != null) throw f.apply(err); return value; }
    public Optional<A> resultOrPartial(Consumer<String> onError) { if (err != null) { onError.accept(err); return Optional.empty(); } return Optional.ofNullable(value); }
    public Optional<A> resultOrPartial() { return result(); }
    public <B> DataResult<B> map(Function<? super A, ? extends B> f) { return err == null ? success(f.apply(value)) : new DataResult<>(null, err); }
    public <B> DataResult<B> flatMap(Function<? super A, DataResult<B>> f) { return err == null ? f.apply(value) : new DataResult<>(null, err); }
}
