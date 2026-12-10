package com.sqc.nuclearsq.compat.recipe;

import com.sqc.nuclearsq.compat.dfu.MapCodec;
import com.sqc.nuclearsq.compat.reg.DeferredHolder;
import com.sqc.nuclearsq.compat.reg.DeferredRegister;
import com.sqc.nuclearsq.compat.reg.Named;
import net.minecraft.util.ResourceLocation;

/** NeoForge IngredientType: the codec of a custom ingredient, found by its registry id ("type" in recipe JSON) */
public final class IngredientType<T extends ICustomIngredient> implements Named {
    private final MapCodec<T> codec;
    private ResourceLocation id;
    public IngredientType(MapCodec<T> codec) { this.codec = codec; }
    public IngredientType(MapCodec<T> codec, Object streamCodec) { this(codec); }
    public MapCodec<T> codec() { return codec; }
    public ResourceLocation id() { return id; }
    @Override public void setId(ResourceLocation id) { if (this.id == null) this.id = id; }

    /** the registered type with this id (resolves its lazy holder) */
    public static IngredientType<?> byId(ResourceLocation id) {
        for (DeferredRegister<?> r : DeferredRegister.ALL)
            for (DeferredHolder<?, ?> h : r.getEntries())
                if (h.getId().equals(id) && h.get() instanceof IngredientType<?> t) return t;
        return null;
    }
}
