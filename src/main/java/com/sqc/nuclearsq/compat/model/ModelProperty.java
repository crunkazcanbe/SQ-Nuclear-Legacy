package com.sqc.nuclearsq.compat.model;

import net.minecraftforge.common.property.IUnlistedProperty;

/** NeoForge ModelProperty = a 1.12 unlisted (extended block state) property */
public final class ModelProperty<T> implements IUnlistedProperty<T> {
    private static int next;
    private final String name = "sqc_model_" + (next++);
    @Override public String getName() { return name; }
    @Override public boolean isValid(T value) { return true; }
    @SuppressWarnings("unchecked") @Override public Class<T> getType() { return (Class<T>) Object.class; }
    @Override public String valueToString(T value) { return String.valueOf(value); }
}
