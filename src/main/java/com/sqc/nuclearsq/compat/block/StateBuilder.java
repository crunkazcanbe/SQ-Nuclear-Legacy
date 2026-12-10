package com.sqc.nuclearsq.compat.block;

import net.minecraft.block.properties.IProperty;

import java.util.ArrayList;
import java.util.List;

/** 1.21 StateDefinition.Builder: collects the properties a block declares in createBlockStateDefinition */
public final class StateBuilder<O, S> {
    final List<IProperty<?>> props = new ArrayList<>();
    final List<net.minecraftforge.common.property.IUnlistedProperty<?>> unlisted = new ArrayList<>();
    /** ModelPropertys (1.12 unlisted properties) the baked model reads */
    public StateBuilder<O, S> addUnlisted(net.minecraftforge.common.property.IUnlistedProperty<?>... p) { for (net.minecraftforge.common.property.IUnlistedProperty<?> x : p) if (!unlisted.contains(x)) unlisted.add(x); return this; }
    @SafeVarargs
    public final StateBuilder<O, S> add(IProperty<?>... p) { for (IProperty<?> x : p) if (!props.contains(x)) props.add(x); return this; }
}
