package com.sqc.nuclearsq.compat.dfu;

import java.util.Optional;
import java.util.function.Function;

public final class Either<L, R> {
    private final L l; private final R r;
    private Either(L l, R r) { this.l = l; this.r = r; }
    public static <L, R> Either<L, R> left(L l) { return new Either<>(l, null); }
    public static <L, R> Either<L, R> right(R r) { return new Either<>(null, r); }
    public Optional<L> left() { return Optional.ofNullable(l); }
    public Optional<R> right() { return Optional.ofNullable(r); }
    public <T> T map(Function<? super L, ? extends T> a, Function<? super R, ? extends T> b) { return l != null ? a.apply(l) : b.apply(r); }
}
