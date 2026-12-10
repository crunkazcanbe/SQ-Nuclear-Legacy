package com.sqc.nuclearsq.compat.reg;

import net.minecraft.util.ResourceLocation;

import java.util.function.Supplier;

/** NeoForge DeferredHolder: a named, lazily built registry object */
public class DeferredHolder<R, T extends R> implements Supplier<T> {
    private final ResourceLocation id;
    private final Supplier<? extends T> factory;
    private T value;

    public DeferredHolder(ResourceLocation id, Supplier<? extends T> factory) { this.id = id; this.factory = factory; }

    public T get() {
        if (value == null) {
            value = factory.get();
            if (value instanceof Named n) n.setId(id);
        }
        return value;
    }
    public T value() { return get(); }
    public boolean isBound() { return value != null; }
    public ResourceLocation getId() { return id; }
    public String getRegisteredName() { return id.toString(); }
}
