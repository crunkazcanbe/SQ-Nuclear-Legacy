package com.sqc.nuclearsq.compat;

import com.sqc.nuclearsq.compat.dfu.Codec;

/** net.minecraft.util.Unit: a flag value */
public enum Unit {
    INSTANCE;
    public static final Codec<Unit> CODEC = Codec.unit(INSTANCE);
}
