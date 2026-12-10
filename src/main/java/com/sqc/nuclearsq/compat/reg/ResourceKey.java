package com.sqc.nuclearsq.compat.reg;

import net.minecraft.util.ResourceLocation;

/** 1.21 ResourceKey: registry + id */
public final class ResourceKey<T> {
    private final Object registry; private final ResourceLocation id;
    private ResourceKey(Object registry, ResourceLocation id) { this.registry = registry; this.id = id; }
    public static <T> ResourceKey<T> create(Object registry, ResourceLocation id) { return new ResourceKey<>(registry, id); }
    public ResourceLocation location() { return id; }
    public Object registry() { return registry; }
    @Override public boolean equals(Object o) { return o instanceof ResourceKey && ((ResourceKey<?>) o).id.equals(id) && ((ResourceKey<?>) o).registry == registry; }
    @Override public int hashCode() { return id.hashCode(); }
    @Override public String toString() { return "ResourceKey[" + id + "]"; }
}
