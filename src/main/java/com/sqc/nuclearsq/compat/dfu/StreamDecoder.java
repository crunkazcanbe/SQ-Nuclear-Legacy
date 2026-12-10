package com.sqc.nuclearsq.compat.dfu;

@FunctionalInterface
public interface StreamDecoder<B, V> { V decode(B buf); }
