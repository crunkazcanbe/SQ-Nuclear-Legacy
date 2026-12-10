package com.sqc.nuclearsq.compat.cap;

import net.minecraftforge.common.capabilities.Capability;

import java.util.function.Supplier;

/** NeoForge BlockCapability over a 1.12 Forge Capability (resolved lazily: Forge injects them after preInit). */
public final class BlockCapability<T> {
    private final Supplier<Capability<T>> forge;
    BlockCapability(Supplier<Capability<T>> forge) { this.forge = forge; }
    public Capability<T> forge() { return forge.get(); }
}
