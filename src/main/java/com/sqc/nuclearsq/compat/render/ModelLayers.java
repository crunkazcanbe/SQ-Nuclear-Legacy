package com.sqc.nuclearsq.compat.render;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** layer location -> model factory (EntityRenderersEvent.RegisterLayerDefinitions on 1.21) */
public final class ModelLayers {
    private ModelLayers() {}
    private static final Map<Object, Supplier<?>> LAYERS = new HashMap<>();
    public static void register(Object layer, Supplier<?> def) { LAYERS.put(layer, def); }
    @SuppressWarnings("unchecked")
    public static <M> M bake(Object layer) { Supplier<?> s = LAYERS.get(layer); return s == null ? null : (M) s.get(); }
}
