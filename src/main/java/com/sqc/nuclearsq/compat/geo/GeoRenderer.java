package com.sqc.nuclearsq.compat.geo;

import com.sqc.nuclearsq.compat.render.MultiBufferSource;
import com.sqc.nuclearsq.compat.render.PoseStack;
import com.sqc.nuclearsq.compat.render.RenderType;
import com.sqc.nuclearsq.compat.render.VertexConsumer;
import software.bernie.geckolib3.geo.render.built.GeoModel;

/** GeckoLib 4 GeoRenderer: what render layers may call back */
public interface GeoRenderer<T> {
    void reRender(GeoModel model, PoseStack pose, MultiBufferSource buffers, T animatable, RenderType type, VertexConsumer buffer,
                  float partialTick, int light, int overlay, int colour);
    com.sqc.nuclearsq.compat.geo.GeoModel<?> getGeoModel();
}
