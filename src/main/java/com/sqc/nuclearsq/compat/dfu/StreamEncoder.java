package com.sqc.nuclearsq.compat.dfu;

@FunctionalInterface
public interface StreamEncoder<B, V> { void encode(B buf, V value); }
