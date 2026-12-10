package com.sqc.nuclearsq.module;

import net.minecraft.util.IStringSerializable;

public enum ModuleState implements IStringSerializable {
    IDLE("idle"), ACTIVE("active"), WARN("warn");

    private final String name;

    ModuleState(String name) {
        this.name = name;
    }

    @Override
    public String getName() {
        return name;
    }
}
