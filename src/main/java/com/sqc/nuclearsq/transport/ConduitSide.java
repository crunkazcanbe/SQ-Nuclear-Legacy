package com.sqc.nuclearsq.transport;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.IStringSerializable;

public enum ConduitSide implements IStringSerializable {
    NONE("none"), ON("on"), PULL("pull"), PORT("port");

    private static final ConduitSide[] VALUES = values();

    private final String name;

    ConduitSide(String name) {
        this.name = name;
    }

    public static ConduitSide of(int conn, EnumFacing d) {
        return VALUES[(conn >> (2 * d.ordinal())) & 3];
    }

    public static int with(int conn, EnumFacing d, ConduitSide s) {
        return (conn & ~(3 << (2 * d.ordinal()))) | (s.ordinal() << (2 * d.ordinal()));
    }

    @Override
    public String getName() { return name; }

    public String getSerializedName() {
        return name;
    }
}
