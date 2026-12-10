package com.sqc.nuclearsq.compat.model;

import net.minecraft.block.state.IBlockState;
import net.minecraftforge.common.property.IExtendedBlockState;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * NeoForge ModelData on 1.12: a property map that travels to the baked model inside an IExtendedBlockState
 * (blocks declare the ModelPropertys via StateBuilder.addUnlisted; SqBlock.getExtendedState fills them from
 * a tile implementing {@link Provider}). Baked models read it back with {@link #of(IBlockState)}.
 */
public final class ModelData {
    public static final ModelData EMPTY = new ModelData(new IdentityHashMap<>());
    private final Map<ModelProperty<?>, Object> values;
    private ModelData(Map<ModelProperty<?>, Object> v) { values = v; }

    public interface Provider { ModelData getModelData(); }

    @SuppressWarnings("unchecked")
    public <T> T get(ModelProperty<T> p) { return (T) values.get(p); }
    public boolean has(ModelProperty<?> p) { return values.containsKey(p); }
    public static Builder builder() { return new Builder(); }
    public Builder derive() { Builder b = new Builder(); b.m.putAll(values); return b; }

    public static final class Builder {
        final Map<ModelProperty<?>, Object> m = new IdentityHashMap<>();
        public <T> Builder with(ModelProperty<T> p, T v) { m.put(p, v); return this; }
        public ModelData build() { return new ModelData(m); }
    }

    /** write into an extended state (properties the state does not declare are skipped) */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public IBlockState applyTo(IBlockState state) {
        if (!(state instanceof IExtendedBlockState)) return state;
        IExtendedBlockState e = (IExtendedBlockState) state;
        for (Map.Entry<ModelProperty<?>, Object> en : values.entrySet())
            if (e.getUnlistedNames().contains(en.getKey())) e = e.withProperty((ModelProperty) en.getKey(), en.getValue());
        return e;
    }

    /** read back inside IBakedModel.getQuads */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static ModelData of(IBlockState state) {
        if (!(state instanceof IExtendedBlockState)) return EMPTY;
        Builder b = new Builder();
        for (Map.Entry<net.minecraftforge.common.property.IUnlistedProperty<?>, java.util.Optional<?>> en : ((IExtendedBlockState) state).getUnlistedProperties().entrySet())
            if (en.getKey() instanceof ModelProperty && en.getValue().isPresent()) b.m.put((ModelProperty<?>) en.getKey(), en.getValue().get());
        return b.build();
    }
}
