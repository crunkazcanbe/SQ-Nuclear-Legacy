package com.sqc.nuclearsq.compat.dfu;

@FunctionalInterface
public interface StreamMemberEncoder<B, V> { void encode(V value, B buf); }
