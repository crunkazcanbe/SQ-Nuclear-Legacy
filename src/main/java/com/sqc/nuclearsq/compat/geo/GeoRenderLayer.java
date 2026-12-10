package com.sqc.nuclearsq.compat.geo;

import com.sqc.nuclearsq.compat.render.MultiBufferSource;
import com.sqc.nuclearsq.compat.render.PoseStack;
import com.sqc.nuclearsq.compat.render.RenderType;
import com.sqc.nuclearsq.compat.render.VertexConsumer;
import software.bernie.geckolib3.geo.render.built.GeoModel;

/** GeckoLib 4 GeoRenderLayer */
public abstract class GeoRenderLayer<T> {
    private final GeoRenderer<T> renderer;
    protected GeoRenderLayer(GeoRenderer<T> renderer) { this.renderer = renderer; }
    public GeoRenderer<T> getRenderer() { return renderer; }
    public abstract void render(PoseStack pose, T animatable, GeoModel bakedModel, RenderType renderType, MultiBufferSource buffers,
                                VertexConsumer buffer, float partialTick, int light, int overlay);
}
