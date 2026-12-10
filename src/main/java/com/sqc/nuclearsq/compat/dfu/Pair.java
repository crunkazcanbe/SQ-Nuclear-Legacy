package com.sqc.nuclearsq.compat.dfu;

public record Pair<F, S>(F first, S second) {
    public static <F, S> Pair<F, S> of(F f, S s) { return new Pair<>(f, s); }
    public F getFirst() { return first; }
    public S getSecond() { return second; }
}
