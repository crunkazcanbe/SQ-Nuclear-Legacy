package com.sqc.nuclearsq.compat.render;

import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** 1.21 VertexConsumer (builder style: addVertex then setColor/setUv/setLight/setNormal) */
public interface VertexConsumer {
    VertexConsumer addVertex(float x, float y, float z);
    VertexConsumer setColor(int r, int g, int b, int a);
    VertexConsumer setUv(float u, float v);
    VertexConsumer setUv1(int u, int v);
    VertexConsumer setUv2(int u, int v);
    VertexConsumer setNormal(float x, float y, float z);

    default VertexConsumer addVertex(Matrix4f m, float x, float y, float z) {
        float tx = m.m00() * x + m.m10() * y + m.m20() * z + m.m30();
        float ty = m.m01() * x + m.m11() * y + m.m21() * z + m.m31();
        float tz = m.m02() * x + m.m12() * y + m.m22() * z + m.m32();
        return addVertex(tx, ty, tz);
    }
    default VertexConsumer addVertex(PoseStack.Pose p, float x, float y, float z) { return addVertex(p.pose(), x, y, z); }
    default VertexConsumer addVertex(PoseStack.Pose p, org.joml.Vector3f v) { return addVertex(p.pose(), v.x, v.y, v.z); }
    default void putBulkData(PoseStack.Pose pose, net.minecraft.client.renderer.block.model.BakedQuad q, float r, float g, float b, float a, int light, int overlay) {
        BakedModels.putBulkData(pose, this, q, r, g, b, a, light, overlay);
    }
    default VertexConsumer setColor(float r, float g, float b, float a) { return setColor((int) (r * 255), (int) (g * 255), (int) (b * 255), (int) (a * 255)); }
    default VertexConsumer setColor(int argb) { return setColor(argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >>> 24); }
    default VertexConsumer setWhiteAlpha(int a) { return setColor(255, 255, 255, a); }
    default VertexConsumer setOverlay(int packed) { return setUv1(packed & 0xFFFF, packed >> 16 & 0xFFFF); }
    default VertexConsumer setLight(int packed) { return setUv2(packed & 0xFFFF, packed >> 16 & 0xFFFF); }
    default VertexConsumer setNormal(PoseStack.Pose p, float x, float y, float z) {
        Matrix3f n = p.normal();
        float nx = n.m00() * x + n.m10() * y + n.m20() * z, ny = n.m01() * x + n.m11() * y + n.m21() * z, nz = n.m02() * x + n.m12() * y + n.m22() * z;
        return setNormal(nx, ny, nz);
    }
    /** convenience used by model code: one full vertex */
    default void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
        addVertex(x, y, z).setColor(color).setUv(u, v).setOverlay(overlay).setLight(light).setNormal(nx, ny, nz);
    }
}
