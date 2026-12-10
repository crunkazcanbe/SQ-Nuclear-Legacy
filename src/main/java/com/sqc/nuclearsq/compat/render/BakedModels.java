package com.sqc.nuclearsq.compat.render;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.client.model.pipeline.LightUtil;

import java.util.ArrayList;
import java.util.List;

/** ModelBlockRenderer.renderModel(pose, consumer, state, model, ...) on 1.12: block model quads into a 1.21-style VertexConsumer */
public final class BakedModels {
    private BakedModels() {}
    private static final EnumFacing[] SIDES = {null, EnumFacing.DOWN, EnumFacing.UP, EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.WEST, EnumFacing.EAST};

    public static void renderModel(PoseStack.Pose pose, VertexConsumer vc, IBlockState st, IBakedModel model, float r, float g, float b, int light, int overlay) {
        renderClipped(pose, vc, st, model, Float.NEGATIVE_INFINITY, r, g, b, light, overlay);
    }

    /** only the part of the model at or above minY (block units), like the original rack ClippedModel */
    public static void renderClipped(PoseStack.Pose pose, VertexConsumer vc, IBlockState st, IBakedModel model, float minY, int light, int overlay) {
        renderClipped(pose, vc, st, model, minY, 1f, 1f, 1f, light, overlay);
    }

    private static void renderClipped(PoseStack.Pose pose, VertexConsumer vc, IBlockState st, IBakedModel model, float minY,
                                      float r, float g, float b, int light, int overlay) {
        for (EnumFacing side : SIDES) {
            for (BakedQuad q : model.getQuads(st, side, 42L)) {
                float shade = q.shouldApplyDiffuseLighting() ? LightUtil.diffuseLight(q.getFace()) : 1f;
                quad(pose, vc, q, minY, r * shade, g * shade, b * shade, light, overlay);
            }
        }
    }

    /** 1.21 VertexConsumer.putBulkData(pose, quad, r, g, b, a, light, overlay) */
    public static void putBulkData(PoseStack.Pose pose, VertexConsumer vc, BakedQuad q, float r, float g, float b, float a, int light, int overlay) {
        quad(pose, vc, q, Float.NEGATIVE_INFINITY, r, g, b, light, overlay);
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer vc, BakedQuad q, float minY, float r, float g, float b, int light, int overlay) {
        int[] d = q.getVertexData();
        VertexFormat f = q.getFormat();
        int stride = f.getIntegerSize(), uv = f.getUvOffsetById(0) / 4;
        List<float[]> poly = new ArrayList<>(5);
        for (int i = 0; i < 4; i++) {
            int o = i * stride;
            poly.add(new float[]{Float.intBitsToFloat(d[o]), Float.intBitsToFloat(d[o + 1]), Float.intBitsToFloat(d[o + 2]),
                    Float.intBitsToFloat(d[o + uv]), Float.intBitsToFloat(d[o + uv + 1])});
        }
        poly = clip(poly, minY);
        if (poly.size() < 3) return;
        EnumFacing dir = q.getFace();
        emit(pose, vc, poly.get(0), poly.get(1), poly.get(2), poly.get(Math.min(3, poly.size() - 1)), dir, r, g, b, light, overlay);
        if (poly.size() == 5) emit(pose, vc, poly.get(0), poly.get(3), poly.get(4), poly.get(4), dir, r, g, b, light, overlay);
    }

    private static List<float[]> clip(List<float[]> in, float minY) {
        boolean all = true;
        for (float[] p : in) all &= p[1] >= minY;
        if (all) return in;
        List<float[]> out = new ArrayList<>(5);
        for (int i = 0; i < in.size(); i++) {
            float[] a = in.get(i), c = in.get((i + 1) % in.size());
            boolean ina = a[1] >= minY, inc = c[1] >= minY;
            if (ina) out.add(a);
            if (ina != inc) {
                float t = (minY - a[1]) / (c[1] - a[1]);
                float[] p = new float[5];
                for (int k = 0; k < 5; k++) p[k] = a[k] + (c[k] - a[k]) * t;
                p[1] = minY;
                out.add(p);
            }
        }
        return out;
    }

    private static void emit(PoseStack.Pose pose, VertexConsumer vc, float[] a, float[] b2, float[] c, float[] e, EnumFacing dir,
                             float r, float g, float b, int light, int overlay) {
        for (float[] p : new float[][]{a, b2, c, e}) {
            vc.addVertex(pose, p[0], p[1], p[2]).setColor(r, g, b, 1f).setUv(p[3], p[4]).setOverlay(overlay)
                    .setLight(light).setNormal(pose, dir.getXOffset(), dir.getYOffset(), dir.getZOffset());
        }
    }
}
